package ua.cv.westward.smscallblocker.ui.log;

import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.ParcelFileDescriptor;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import dagger.hilt.android.qualifiers.ApplicationContext;
import io.reactivex.Completable;
import io.reactivex.Single;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;
import timber.log.Timber;
import ua.cv.westward.smscallblocker.BuildConfig;
import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.model.entity.LogEntity;
import ua.cv.westward.smscallblocker.model.entity.LogLevel;
import ua.cv.westward.smscallblocker.model.ui.UIEvent;
import ua.cv.westward.smscallblocker.persistence.repository.LogRepository;
import ua.cv.westward.smscallblocker.persistence.settings.Metadata;
import ua.cv.westward.smscallblocker.persistence.settings.Settings;
import ua.cv.westward.smscallblocker.ui.base.BaseViewModel;
import ua.cv.westward.smscallblocker.ui.base.ContextHelper;
import ua.cv.westward.smscallblocker.utils.RxUtils;
import ua.cv.westward.smscallblocker.utils.Utils;

@HiltViewModel
public class LogViewModel extends BaseViewModel<LogState, LogState.Builder> {

    private static final String TAG = LogFragment.TAG;
    private static final int CHUNK_SIZE = 1024;

    // 1. There is a system 1 megabyte limit for Android Binder transaction data. Unfortunately, limiting
    // the log size to 1 megabyte is not enough. The TransactionTooLargeException appears in logcat
    // far earlier, at 300-500k Bundle size. I found in the Android sources a constant LOG_TRANSACTIONS_OVER_SIZE
    // of 300 k. Because we don't have a way to ask the system "how much is enough", let's use that value.
    // 2. The value is divided by 2, because the log is written in UTF encoding (2 bytes per character).
    private static final int MAX_SHARED_LOG_SIZE = (300 * 1024) / 2;

    // region ViewModel

    private final ContextHelper contextHelper;
    private final LogRepository repository;
    private final Settings settings;
    private final MutableLiveData<LogLevel> logLevelTrigger = new MutableLiveData<>();

    @Inject
    public LogViewModel( @ApplicationContext Context context, @NonNull LogRepository repository, @NonNull Settings settings ) {
        this.contextHelper = new ContextHelper( context );
        this.repository = repository;
        this.settings   = settings;

//        // Switch to a new LiveData whenever logLevelTrigger changes
//        logLiveData = Transformations.switchMap( logLevelTrigger, level ->
//            repository.getFilteredLog( LogLevel.toPriority( level ))
//        );

        // Subscribe to UI events
        addSubscription( getUIEvents()
            .distinctUntilChanged()
            .concatMapCompletable( uiEvent -> {
                logEvent( uiEvent );
                return handleUIEvent( uiEvent )
                    .onErrorComplete( this::handleUIError );
            })
            .subscribe() );

        // Trigger initial log load with the current log level filter
        final LogLevel logLevel = LogLevel.fromString( settings.getString( Metadata.LOG_LEVEL ));
        applyLogLevel( logLevel, false );
    }

    private void logEvent( @NonNull UIEvent event ) {                           //todo rewrite?
        final String action = contextHelper.getResourceName( event.getId() );
        event.getPayloadUnchecked().ifPresentOrElse(
            o -> Timber.tag( TAG ).d("UIEvent %s %s", action, o.toString() ),
            () -> Timber.tag( TAG ).d("UIEvent %s", action ));
    }

    @Override
    protected LogState.Builder makeInitialState() {
        return new LogState.Builder()
            .autoScroll( settings.getBoolean( Metadata.LOG_AUTOSCROLL ))
            .cleanupHours( settings.getLong( Metadata.LOG_CLEANUP_HOURS ))
            .logLevel( LogLevel.fromString( settings.getString( Metadata.LOG_LEVEL )));
    }

    @NonNull
    public LiveData<List<LogEntity>> getLog() {
        // Switch to a new LiveData whenever logLevelTrigger changes
        return Transformations.switchMap( logLevelTrigger, level ->
            repository.getFilteredLog( LogLevel.toPriority( level ))
        );
    }

    // endregion

    // ================================================================
    // region Internal

    private Completable handleUIEvent( @NonNull UIEvent uiEvent ) {
        final int id = uiEvent.getId();
        // Toggle autoscroll and persist the preference.
        if( id == R.id.action_log_autoscroll ) {
            return Single.fromCallable( () -> uiEvent.getPayload( Boolean.class ))
                .flatMapCompletable( this::setAutoscrollLog );
        }
        // Save cleanup-horizon preference and delete entries older than that.
        else if( id == R.id.action_log_set_cleanup_hours ) {
            return Single.fromCallable( () -> uiEvent.getPayload( Long.class ))
                .flatMapCompletable( this::setLogCleanupTime );
        }
        // Delete the entire log without confirmation
        else if( id == R.id.action_log_clear ) {
            return clearLog();
        }
        // Save log to file
        else if( id == R.id.action_log_save ) {
            return Single.fromCallable( () -> uiEvent.getPayload( Uri.class ))
                .flatMapCompletable( this::saveLogToUri );
        }
        // Share log
        else if( id == R.id.action_log_share ) {
            return shareLog();
        }
        // Set log level filter
        else if( id == R.id.action_set_log_level ) {
            return Single.fromCallable( () -> uiEvent.getPayload( LogLevel.class ))
                .flatMapCompletable( this::setLogLevelFilter );
        }
        return Completable.complete();
    }

    private boolean handleUIError( @NonNull Throwable e ) {
        Utils.logError( TAG, "Failed to handle UIEvent", e );
        setState( stateBuilder()
            .popupMessage( contextHelper.getString( R.string.ui_event_failed ), R.color.snackbar_error )
            .build() );
        return true;
    }

    private void applyLogLevel( @NonNull LogLevel level, boolean savePreference ) {
        if( logLevelTrigger.getValue() == null || logLevelTrigger.getValue() != level ) {
            if( savePreference ) {
                settings.setString( Metadata.LOG_LEVEL, level.name() );
            }
            logLevelTrigger.setValue( level );
        }
    }

    private Completable clearLog() {
        return repository.deleteLog()
            .doOnComplete( () -> setState( stateBuilder()
                .popupMessage( contextHelper.getString( R.string.log_cleanup_done ))
                .build() ));
    }

    /**
     * Assembles all log entries as a plain-text String, capped at the Binder limit.
     * Runs on an IO thread; result is delivered on the main thread.
     */
    @NonNull
    private Single<String> getLogAsText() {
        return Single.fromCallable( () -> {
            final List<LogEntity> entries = repository.getAllLogSync();
            final SimpleDateFormat df = new SimpleDateFormat( "yyyy-MM-dd HH:mm:ss.SSS", Locale.US );
            // Assemble Log lines in a builder
            final StringBuilder linesBuilder = new StringBuilder( 128 * 1024 );
            for( LogEntity entry: entries ) {
                appendLogLine( entry, df, linesBuilder );
            }
            // Assemble log header in a builder
            final int logSize = linesBuilder.length();
            final int totalSize = Math.min( logSize, MAX_SHARED_LOG_SIZE );
            final StringBuilder logBuilder = new StringBuilder( totalSize + 512 );
            appendExportHeader( logBuilder );
            // Append log lines below the header
            // Optionally cut off the beginning of log lines, if their size bigger than 1 megabyte
            if( logSize > MAX_SHARED_LOG_SIZE ) {
                for( int i = logSize - MAX_SHARED_LOG_SIZE; i < logSize; i++ ) {
                    if( linesBuilder.charAt( i ) == '\n' ) {
                        logBuilder.append( linesBuilder, i + 1, logSize );
                        break;
                    }
                }
            } else {
                logBuilder.append( linesBuilder );
            }
            return logBuilder.toString();
        })
        .subscribeOn( Schedulers.io() )
        .observeOn( AndroidSchedulers.mainThread() )
        .doOnError( ex -> Utils.logError( TAG, "Failed to make a text log", ex ));
    }

    /**
     * Writes all log entries to the file at the given URI (from Storage Access Framework).
     * Runs on an IO thread; completion/error delivered on the main thread.
     */
    private Completable saveLogToUri( @NonNull Uri uri ) {
        return Completable.fromAction( () -> {
            try( ParcelFileDescriptor pfd = contextHelper.openFileDescriptor( uri )) {
                try( BufferedWriter writer = new BufferedWriter( new FileWriter( pfd.getFileDescriptor() ))) {
                    final StringBuilder lineBuilder = new StringBuilder( 512 );
                    final char[] chunk = new char[CHUNK_SIZE];
                    final SimpleDateFormat df = new SimpleDateFormat( "yyyy-MM-dd HH:mm:ss.SSS", Locale.US );
                    // Header
                    appendExportHeader( lineBuilder );
                    writeLog( lineBuilder, chunk, writer );
                    // Log lines
                    final List<LogEntity> entries = repository.getAllLogSync();
                    for( LogEntity entry : entries ) {
                        lineBuilder.setLength( 0 );
                        appendLogLine( entry, df, lineBuilder );
                        writeLog( lineBuilder, chunk, writer );
                    }
                    // Finalize the task
                    writer.flush();
                }
            }
        })
        .compose( RxUtils.applyCompletableSchedulers() )
        .toSingle( () -> {
            Timber.tag( TAG ).i( "Log successfully saved to %s", uri );
            return contextHelper.getString( R.string.log_saved );
        })
        .onErrorReturn( ex -> {
            Utils.logError( TAG, "Failed to save log to URI: " + uri, ex );
            return contextHelper.getString( R.string.log_save_failed );
        })
        .doOnSuccess( msg -> setState( stateBuilder()
            .popupMessage( msg )
            .build() ))
        .ignoreElement();
    }

    private Completable setAutoscrollLog( boolean enabled ) {
        return Completable.fromAction( () -> settings.setBoolean( Metadata.LOG_AUTOSCROLL, enabled ));
    }

    private Completable setLogCleanupTime( long hours ) {
        return Completable.fromAction( () -> {
            settings.setLong( Metadata.LOG_CLEANUP_HOURS, hours );
            setState( stateBuilder()
                .cleanupHours( hours )
                .popupMessage( contextHelper.getString( R.string.log_cleanup_time_changed ))
                .build() );
        });
    }

    private Completable setLogLevelFilter( @NonNull LogLevel level ) {
        return Completable.fromAction( () -> {
            applyLogLevel( level, true );
            setState( stateBuilder()
                .logLevel( level )
                .popupMessage( contextHelper.getString( R.string.log_level_changed, level.name() ))
                .build() );
        });
    }

    private Completable shareLog() {
        return getLogAsText()
            .doOnSuccess( text -> setState( stateBuilder()
                .navigateTo( LogState.Navigation.SHARE_LOG, text )
                .build() ))
            .ignoreElement();
    }

    private static void appendExportHeader( @NonNull StringBuilder sb ) {
        sb.append( String.format( "Device name: %s%n", Utils.getDeviceName() ));
        sb.append( String.format( Locale.US, "Android %s, API level %d%n", Build.VERSION.RELEASE, Build.VERSION.SDK_INT ));
        sb.append( String.format("App version %s (%s)%n", BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE ));
        sb.append( "----------------\n" );
    }

    private static void appendLogLine( @NonNull LogEntity e, @NonNull SimpleDateFormat df, @NonNull StringBuilder sb ) {
        sb.append( String.format( "%s [%-5s] [%-20.20s] %s%n",
            df.format( new Date( e.timestamp )),
            LogLevel.toString( e.priority ),
            e.tag    != null ? e.tag           : "",
            e.message != null ? e.message      : "" ));
    }

    private static void writeLog( @NonNull StringBuilder sb, char[] chunk, BufferedWriter writer ) throws IOException {
        final int len = sb.length();
        for( int start = 0; start < len; start += CHUNK_SIZE ) {
            final int end = Math.min( start + CHUNK_SIZE, len );
            sb.getChars( start, end, chunk, 0 );        // Create no new buffer
            writer.write( chunk, 0, end - start );      // This is faster than just copying one byte at the time
        }
    }

    // endregion
}
