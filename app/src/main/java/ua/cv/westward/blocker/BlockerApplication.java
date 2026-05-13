package ua.cv.westward.blocker;

import static ua.cv.westward.blocker.persistence.settings.Metadata.LOG_LEVEL;

import android.app.Application;

import androidx.annotation.NonNull;

import java.util.Objects;

import javax.inject.Inject;

import dagger.hilt.android.HiltAndroidApp;
import io.reactivex.exceptions.UndeliverableException;
import io.reactivex.plugins.RxJavaPlugins;
import timber.log.Timber;
import ua.cv.westward.blocker.model.entity.LogLevel;
import ua.cv.westward.blocker.persistence.settings.Settings;
import ua.cv.westward.blocker.system.AppNotificationManager;

/**
 * Application class annotated with @HiltAndroidApp so Hilt can generate
 * its component hierarchy and inject dependencies throughout the app.
 */
@HiltAndroidApp
public class BlockerApplication extends Application {

    private static final String ERROR_TAG = "RxErrorHandler";

    private static BlockerApplication instance;

    /** Returns the singleton Application instance for use by non-injectable classes (e.g. BaseViewModel). */
    @NonNull
    public static BlockerApplication getInstance() {
        return instance;
    }

    @Inject TimberAppLogTree appLogTree;
    @Inject Settings settings;
    @Inject AppNotificationManager appNotificationManager;

    @Override
    public void onCreate() {
        instance = this;
        super.onCreate();
        // DI already instantiated core dependencies.
        // Now it's OK to adjust logging.
        appLogTree.setLogLevel( LogLevel.fromString( settings.getString( LOG_LEVEL )));
        // Register notification channels (idempotent; must happen before any notification is posted)
        appNotificationManager.createChannels();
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
