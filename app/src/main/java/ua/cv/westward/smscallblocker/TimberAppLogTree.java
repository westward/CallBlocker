package ua.cv.westward.smscallblocker;

import android.util.Log;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.inject.Singleton;

import timber.log.Timber;

/**
 * A {@link Timber} facade to write log messages into app's persistent log database.
 * Posting event bus messages is needed to dynamically refresh the log screen.
 * <p>
 * Created by Vladimir Kuts on 17.02.2021.
 */
@Singleton
public class TimberAppLogTree extends Timber.Tree {

//    static final String DEFAULT_TAG = "Unspecified";
//
//    private final PersistentLog persistentLog;
//    private LogLevel logLevel;
//
//    @Inject
//    public TimberAppLogTree( PersistentLog logger ) {
//        this.persistentLog = logger;
//        this.logLevel = LogLevel.BASIC;
//        // Initialize logging
//        if( BuildConfig.DEBUG ) {
//            Timber.plant( new Timber.DebugTree() );
//        }
//        Timber.plant( this );
//    }
//
//    public void setLogLevel( @NonNull LogLevel level ) {
//        logLevel = level;
//    }

    @Override
    protected void log( int priority, @Nullable String tag, @NotNull String message, @Nullable Throwable throwable ) {
        if( priority == Log.DEBUG ) {
//            if( logLevel == LogLevel.DETAILS ) {
//                if( tag == null ) tag = DEFAULT_TAG;
//                final LogEntry entry = new LogEntry( -1, System.currentTimeMillis(), DEBUG, tag, message );
//                persistentLog.write( entry );
//            }
        } else {
            // A business logic rule "No tag - no log entry".
//            if( tag != null && logLevel != LogLevel.NONE ) {
//                final LogEntry entry = new LogEntry( -1, System.currentTimeMillis(), toLevel( priority ), tag, message );
//                persistentLog.write( entry );
//            }
//            // In release builds Timber by default excludes all app logs which is unwanted for the support.
//            if( !BuildConfig.DEBUG ) {
//                Log.println( priority, tag, message );
//            }
        }
    }
}
