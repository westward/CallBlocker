package ua.cv.westward.blocker.di;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;
import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.persistence.AppDatabase;
import ua.cv.westward.blocker.persistence.dao.BlacklistDao;
import ua.cv.westward.blocker.persistence.dao.BlockEventDao;
import ua.cv.westward.blocker.persistence.dao.CallLogDao;
import ua.cv.westward.blocker.persistence.dao.LogDao;
import ua.cv.westward.blocker.persistence.dao.SmsDao;
import ua.cv.westward.blocker.persistence.settings.Metadata;
import ua.cv.westward.blocker.persistence.settings.Settings;
import ua.cv.westward.blocker.utils.PhoneUtils;

/**
 * Hilt module installed in SingletonComponent.
 * Provides the Room database and its DAOs as singletons.
 */
@Module
@InstallIn(SingletonComponent.class)
public final class DatabaseModule {

    static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate( @NonNull SupportSQLiteDatabase database ) {
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS `block_events` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL," +
                "`phoneNumber` TEXT," +
                "`eventType` INTEGER NOT NULL," +
                "`timestamp` INTEGER NOT NULL," +
                "`wasBlocked` INTEGER NOT NULL)" );
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_block_events_timestamp` " +
                "ON `block_events` (`timestamp`)" );
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_block_events_phoneNumber` " +
                "ON `block_events` (`phoneNumber`)" );
        }
    };

    @Provides
    @Singleton
    public static AppDatabase provideDatabase( @ApplicationContext Context context, Settings settings ) {
        return Room.databaseBuilder( context, AppDatabase.class, AppConstants.DATABASE_NAME )
            .addMigrations( MIGRATION_1_2 )
            .addCallback( new RoomDatabase.Callback() {
                @Override
                public void onCreate( @NonNull SupportSQLiteDatabase db ) {
                    super.onCreate( db );
                    // Set default country code in settings on app first launch
                    final String countryCode = PhoneUtils.getSimCountryCode( context );
                    settings.setString( Metadata.COMMON_COUNTRY_CODE, countryCode );
                }
            })
            .build();
    }

    @Provides
    @Singleton
    public static SmsDao provideSmsMessageDao( AppDatabase db ) {
        return db.smsMessageDao();
    }

    @Provides
    @Singleton
    public static CallLogDao provideCallLogDao( AppDatabase db ) {
        return db.callLogDao();
    }

    @Provides
    @Singleton
    public static BlacklistDao provideBlacklistDao( AppDatabase db ) {
        return db.blacklistDao();
    }

    @Provides
    @Singleton
    public static LogDao provideLogDao( AppDatabase db ) {
        return db.logDao();
    }

    @Provides
    @Singleton
    public static BlockEventDao provideBlockEventDao( AppDatabase db ) {
        return db.blockEventDao();
    }
}
