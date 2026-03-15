package ua.cv.westward.smscallblocker;

import android.app.Application;

import dagger.hilt.android.HiltAndroidApp;

/**
 * Application class annotated with @HiltAndroidApp so Hilt can generate
 * its component hierarchy and inject dependencies throughout the app.
 */
@HiltAndroidApp
public class BlockerApplication extends Application {
}
