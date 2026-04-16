package ua.cv.westward.smscallblocker;

import android.annotation.SuppressLint;
import android.util.Log;

import androidx.annotation.NonNull;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.inject.Inject;

import io.reactivex.Completable;
import timber.log.Timber;
import ua.cv.westward.smscallblocker.model.entity.LogEntity;
import ua.cv.westward.smscallblocker.model.entity.LogLevel;
import ua.cv.westward.smscallblocker.persistence.repository.LogRepository;
import ua.cv.westward.smscallblocker.utils.RxUtils;

/**
 * A {@link Timber} facade to write log messages into app's persistent log database.
 * Posting event bus messages is needed to dynamically refresh the log screen.
 * <p>
 * Created by Vladimir Kuts on 17.02.2021.
 */
public class TimberAppLogTree extends Timber.Tree {

    static final String TAG = "AppLogTree";
    static final String DEFAULT_TAG = "Unspecified";

    private final LogRepository repository;
    private LogLevel logLevel;

    @Inject
    public TimberAppLogTree( @NonNull LogRepository repo ) {
        this.repository = repo;
        this.logLevel = LogLevel.INFO;
        // Initialize logging
        if( BuildConfig.DEBUG ) {
            Timber.plant( new Timber.DebugTree() );
        }
        Timber.plant( this );
    }

    public void setLogLevel( @NonNull LogLevel level ) {
        logLevel = level;
    }

    @Override
    protected void log( int priority, @Nullable String tag, @NotNull String message, @Nullable Throwable throwable ) {
        if( priority == Log.DEBUG ) {
            if( logLevel == LogLevel.DEBUG ) {
                if( tag == null ) tag = DEFAULT_TAG;
                write( new LogEntity( -1, System.currentTimeMillis(), priority, tag, message ));
            }
        } else if( priority >= Log.INFO ) {
            // Business logic rule "No tag - no log entry"
            if( tag != null ) {
                write( new LogEntity( -1, System.currentTimeMillis(), priority, tag, message ));
            }
            // In release builds Timber by default excludes all app logs which is unwanted for the support.
            if( !BuildConfig.DEBUG ) {
                Log.println( priority, tag, message );
            }
        }
    }

    @SuppressLint("LogNotTimber")
    private void write( @NonNull LogEntity entity ) {
        Completable.fromAction( () -> repository.insertLogSync( entity ))
            .onErrorComplete( ex -> {
                // Write an error directly to Android log because it happens in the Timber log
                Log.e( TAG, String.format( "Failed to write a log entity: %s", ex.getMessage() ));
                return true;
            })
            .compose( RxUtils.applyCompletableSchedulers() )
            .subscribe();
    }
}
