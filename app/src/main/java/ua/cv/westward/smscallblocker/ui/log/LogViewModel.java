package ua.cv.westward.smscallblocker.ui.log;

import android.content.Context;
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
import ua.cv.westward.smscallblocker.model.ui.PopupMessage;
import ua.cv.westward.smscallblocker.model.ui.UIEvent;
import ua.cv.westward.smscallblocker.persistence.repository.LogRepository;
import ua.cv.westward.smscallblocker.persistence.settings.Metadata;
import ua.cv.westward.smscallblocker.persistence.settings.Settings;
import ua.cv.westward.smscallblocker.ui.base.BaseViewModel;
import ua.cv.westward.smscallblocker.ui.base.ContextHelper;
import ua.cv.westward.smscallblocker.utils.Utils;

@HiltViewModel
public class LogViewModel extends BaseViewModel<LogState, LogState.Builder> {

    private static final String TAG = LogFragment.TAG;

    /**
     * Android Binder transaction has a ~300 KB practical limit for text sharing.
     * Divided by 2 because Java strings are UTF-16 (2 bytes per char).
     */
    private static final int MAX_SHARED_LOG_SIZE = (300 * 1024) / 2;

    // region ViewModel

    private final ContextHelper contextHelper;
    private final LogRepository repository;
    private final Settings settings;
    private final MutableLiveData<LogLevel> logLevelTrigger = new MutableLiveData<>();
    private final LiveData<List<LogEntity>> logLiveData;

    @Inject
    public LogViewModel( @ApplicationContext Context context, @NonNull LogRepository repository, @NonNull Settings settings ) {
        this.contextHelper = new ContextHelper( context );
        this.repository = repository;
        this.settings   = settings;

        // Switch to a new LiveData whenever logLevelTrigger changes
        logLiveData = Transformations.switchMap( logLevelTrigger, level ->
            repository.getFilteredLog( LogLevel.toPriority( level ))
        );
        applyLogLevel( getCurrentState().logLevel, false );

        addSubscription( getUIEvents()
            .distinctUntilChanged()
            .concatMapCompletable( uiEvent -> {
                logUiEvent( uiEvent );
                return handleUIEvent( uiEvent )
                    .onErrorComplete( this::handleUIEventError );
            })
            .subscribe() );
    }

    private void logUiEvent( @NonNull UIEvent event ) {
        final String action = contextHelper.getResourceName( event.getId() );
        event.getPayloadUnchecked().ifPresentOrElse(
            o -> Timber.tag( TAG ).d("UIEvent %s %s", action, o.toString() ),
            () -> Timber.tag( TAG ).d("UIEvent %s", action ));
    }

    @NonNull
    @Override
    protected LogState.Builder getInitialStateBuilder() {
        return new LogState.Builder()
            .autoScroll( settings.getBoolean( Metadata.LOG_AUTOSCROLL ))
            .cleanupHours( settings.getLong( Metadata.LOG_CLEANUP_HOURS ))
            .logLevel( LogLevel.fromString( settings.getString( Metadata.LOG_LEVEL )));
    }

    @NonNull
    public LiveData<List<LogEntity>> getLog() {
        return logLiveData;
    }

    // endregion

    // ================================================================
    // region Export

    /**
     * Writes all log entries to the file at the given URI (from Storage Access Framework).
     * Runs on an IO thread; completion/error delivered on the main thread.
     */
    @NonNull
    public Completable saveLogToUri( @NonNull Context context, @NonNull android.net.Uri uri ) {
        return Completable.fromAction( () -> {
                final List<LogEntity> entries = repository.getAllLogSync();
                final SimpleDateFormat df = new SimpleDateFormat( "yyyy-MM-dd HH:mm:ss.SSS", Locale.US );
                try( ParcelFileDescriptor pfd = context.getContentResolver().openFileDescriptor( uri, "w" )) {
                    if( pfd == null ) throw new IOException( "Cannot open file descriptor for " + uri );
                    try( BufferedWriter writer = new BufferedWriter( new FileWriter( pfd.getFileDescriptor() ))) {
                        final StringBuilder sb = new StringBuilder( 512 );
                        makeExportHeader( sb );
                        writer.write( sb.toString() );
                        for( LogEntity entry : entries ) {
                            sb.setLength( 0 );
                            appendLogLine( entry, df, sb );
                            writer.write( sb.toString() );
                        }
                        writer.flush();
                    }
                }
            })
            .subscribeOn( Schedulers.io() )
            .observeOn( AndroidSchedulers.mainThread() );
    }

    // endregion

    // ================================================================
    // region Internal

    private Completable handleUIEvent( @NonNull UIEvent uiEvent ) {
        final int id = uiEvent.getId();
        // Toggle autoscroll and persist the preference.
        if( id == R.id.action_log_autoscroll ) {
            final Boolean value = uiEvent.getPayload( Boolean.class );
            if( value != null ) {
                settings.setBoolean( Metadata.LOG_AUTOSCROLL, value );
                updateState( b -> b.autoScroll( value ) );
            }
            return Completable.complete();
        }
        // Save cleanup-horizon preference and delete entries older than that.
        else if( id == R.id.action_log_set_cleanup_hours ) {
            final Long hours = uiEvent.getPayload( Long.class );
            if( hours != null ) {
                settings.setLong( Metadata.LOG_CLEANUP_HOURS, hours );
                updateState( b -> b.cleanupHours( hours ) );
                final long cutoff = System.currentTimeMillis() - hours * 3_600_000L;
                return repository.deleteOldLog( cutoff );
            }
            return Completable.complete();
        }
        // Delete the entire log.
        else if( id == R.id.action_log_delete ) {
            return repository.deleteLog();
        }
        // Share log
        else if( id == R.id.action_log_share ) {
            return shareLog();
        }
        // Set log level filter
        else if( id == R.id.action_set_log_level ) {
            return setLogLevelFilter( uiEvent.getPayload( LogLevel.class ));
        }
        return Completable.complete();
    }

    private boolean handleUIEventError( @NonNull Throwable e ) {
        Utils.logError( TAG, "Failed to handle UIEvent", e );
        updateState( builder -> builder.popupMessage( new PopupMessage.Builder()
            .text( contextHelper.getString( R.string.ui_event_failed ))
            .backgroundColor( R.color.snackbar_error )
            .build() ));
        return true;
    }

    /**
     * Assembles all log entries as a plain-text String, capped at the Binder limit.
     * Runs on an IO thread; result is delivered on the main thread.
     */
    @NonNull
    public Single<String> getLogAsText() {
        return Single.fromCallable( () -> {
                final List<LogEntity> entries = repository.getAllLogSync();
                final SimpleDateFormat df = new SimpleDateFormat( "yyyy-MM-dd HH:mm:ss.SSS", Locale.US );
                final StringBuilder sb = new StringBuilder( 64 * 1024 );
                makeExportHeader( sb );
                for( LogEntity entry : entries ) appendLogLine( entry, df, sb );
                // Trim to max shareable size at line boundary.
                final int size = sb.length();
                if( size > MAX_SHARED_LOG_SIZE ) {
                    int start = size - MAX_SHARED_LOG_SIZE;
                    while( start < size && sb.charAt( start ) != '\n' ) start++;
                    return sb.substring( start + 1 );
                }
                return sb.toString();
            })
            .subscribeOn( Schedulers.io() )
            .observeOn( AndroidSchedulers.mainThread() );
    }


    private void applyLogLevel( @NonNull LogLevel level, boolean savePreference ) {
        if( logLevelTrigger.getValue() == null || logLevelTrigger.getValue() != level ) {
            if( savePreference ) {
                settings.setString( Metadata.LOG_LEVEL, level.name() );
            }
            logLevelTrigger.setValue( level );
        }
    }

    private Completable setLogLevelFilter( @NonNull LogLevel level ) {
        return Completable.fromAction( () -> {
                applyLogLevel( level, true );
                updateState( builder -> builder
                    .logLevel( level )
                    .popupMessage( new PopupMessage.Builder()
                        .text( contextHelper.getString( R.string.log_level_changed ))
                        .build() ));
            });
    }

    private Completable shareLog() {
        return getLogAsText()
            .doOnSuccess( text -> updateState( builder ->
                builder.navigateTo( LogState.Navigation.SHARE_LOG, text )))
            .ignoreElement();
    }


    private static void makeExportHeader( @NonNull StringBuilder sb ) {
        sb.append( String.format( "App version : %s (%s)%n", BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE ) );
        sb.append( String.format( Locale.US, "Android API : %d%n", Build.VERSION.SDK_INT ) );
        sb.append( "----------------\n" );
    }

    private static void appendLogLine( @NonNull LogEntity e, @NonNull SimpleDateFormat df, @NonNull StringBuilder sb ) {
        sb.append( String.format( "%s [%-5s] [%-24.24s] %s%n",
            df.format( new Date( e.timestamp ) ),
            LogLevel.toString( e.priority ),
            e.tag    != null ? e.tag           : "",
            e.message != null ? e.message      : "" ) );
    }

    // endregion
}
