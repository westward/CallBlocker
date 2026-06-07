package ua.cv.westward.blocker.persistence;

import androidx.room.AutoMigration;
import androidx.room.Database;
import androidx.room.DeleteColumn;
import androidx.room.RoomDatabase;
import androidx.room.migration.AutoMigrationSpec;

import ua.cv.westward.blocker.model.entity.BlacklistEntity;
import ua.cv.westward.blocker.model.entity.BlockEventEntity;
import ua.cv.westward.blocker.model.entity.CallLogRecord;
import ua.cv.westward.blocker.model.entity.LogEntity;
import ua.cv.westward.blocker.model.entity.SmsRecord;
import ua.cv.westward.blocker.persistence.dao.BlacklistDao;
import ua.cv.westward.blocker.persistence.dao.BlockEventDao;
import ua.cv.westward.blocker.persistence.dao.CallLogDao;
import ua.cv.westward.blocker.persistence.dao.LogDao;
import ua.cv.westward.blocker.persistence.dao.SmsDao;

@Database(
    entities = {SmsRecord.class, CallLogRecord.class, BlacklistEntity.class,
                LogEntity.class, BlockEventEntity.class},
    version  = 4,
    autoMigrations = {
        @AutoMigration(from = 1, to = 2),
        @AutoMigration(from = 2, to = 3, spec = AppDatabase.SmsMigrationSpec.class),
        @AutoMigration(from = 3, to = 4)
    }
)
public abstract class AppDatabase extends RoomDatabase {
    public abstract CallLogDao callLogDao();
    public abstract BlacklistDao blacklistDao();
    public abstract SmsDao smsMessageDao();
    public abstract LogDao logDao();
    public abstract BlockEventDao blockEventDao();

    @DeleteColumn(tableName = "sms", columnName = "totalCount")
    @DeleteColumn(tableName = "sms", columnName = "unreadCount")
    public static class SmsMigrationSpec implements AutoMigrationSpec {}
}
