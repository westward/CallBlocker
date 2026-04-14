package ua.cv.westward.smscallblocker.di;

import android.content.Context;

import androidx.room.Room;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;
import ua.cv.westward.smscallblocker.persistence.AppDatabase;
import ua.cv.westward.smscallblocker.persistence.dao.BlacklistDao;
import ua.cv.westward.smscallblocker.persistence.dao.CallLogDao;
import ua.cv.westward.smscallblocker.persistence.dao.LogDao;
import ua.cv.westward.smscallblocker.persistence.dao.SmsDao;

/**
 * Hilt module installed in SingletonComponent.
 * Provides the Room database and its DAOs as singletons.
 */
@Module
@InstallIn(SingletonComponent.class)
public final class DatabaseModule {

    @Provides
    @Singleton
    public static AppDatabase provideDatabase(@ApplicationContext Context context) {
        return Room.databaseBuilder(context, AppDatabase.class, "blocker_db")
                   .build();
    }

    @Provides
    @Singleton
    public static SmsDao provideSmsMessageDao( AppDatabase db) {
        return db.smsMessageDao();
    }

    @Provides
    @Singleton
    public static CallLogDao provideCallLogDao(AppDatabase db) {
        return db.callLogDao();
    }

    @Provides
    @Singleton
    public static BlacklistDao provideBlacklistDao(AppDatabase db) {
        return db.blacklistDao();
    }

    @Provides
    @Singleton
    public static LogDao provideLogDao( AppDatabase db ) {
        return db.logDao();
    }
}
