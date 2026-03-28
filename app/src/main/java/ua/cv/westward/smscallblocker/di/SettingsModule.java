package ua.cv.westward.smscallblocker.di;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;
import ua.cv.westward.smscallblocker.AppConstants;

@Module
@InstallIn(SingletonComponent.class)
public class SettingsModule {

    @Provides
    @Singleton
    public SharedPreferences provideSharedPreferences( @NonNull @ApplicationContext Context context ) {
        return context.getSharedPreferences( AppConstants.SHARED_PREFS_NAME, Context.MODE_PRIVATE );
    }
}

