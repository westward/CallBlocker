package ua.cv.westward.smscallblocker;

import android.app.Application;

import dagger.hilt.android.HiltAndroidApp;
import timber.log.Timber;

/**
 * Application class annotated with @HiltAndroidApp so Hilt can generate
 * its component hierarchy and inject dependencies throughout the app.
 */
@HiltAndroidApp
public class BlockerApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // Initialize logging
        if( BuildConfig.DEBUG ) {
            Timber.plant( new Timber.DebugTree() );
        }
    }
}
