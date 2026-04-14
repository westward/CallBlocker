package ua.cv.westward.smscallblocker;

import android.app.Application;

import java.util.Objects;

import dagger.hilt.android.HiltAndroidApp;
import io.reactivex.exceptions.UndeliverableException;
import io.reactivex.plugins.RxJavaPlugins;
import timber.log.Timber;

/**
 * Application class annotated with @HiltAndroidApp so Hilt can generate
 * its component hierarchy and inject dependencies throughout the app.
 */
@HiltAndroidApp
public class BlockerApplication extends Application {

    private static final String ERROR_TAG = "RxErrorHandler";

    @Override
    public void onCreate() {
        super.onCreate();
        // Initialize logging
        if( BuildConfig.DEBUG ) {
            Timber.plant( new Timber.DebugTree() );
        }
        // DI already instantiated core dependencies.
        // Now it's OK to adjust logging.
//        appLogTree.setLogLevel( LogLevel.fromString( settings.getString( LOG_LEVEL )));

        // A global RxJava error handler which catches some exceptions
        RxJavaPlugins.setErrorHandler( BlockerApplication::globalRxErrorHandler );
    }


    private static void globalRxErrorHandler( Throwable e ) {
        if( e instanceof UndeliverableException ) {
            e = e.getCause();
            Timber.tag( ERROR_TAG ).w( e, "Undeliverable exception received" );
            return;
        }
        if( e instanceof InterruptedException ) {
            // Fine, some blocking code was interrupted by a dispose call
            return;
        }
        // That's likely a bug in the application
        Timber.tag( ERROR_TAG ).e( e );
        Objects.requireNonNull( Thread.currentThread().getUncaughtExceptionHandler() )
            .uncaughtException( Thread.currentThread(), e );
    }
}
