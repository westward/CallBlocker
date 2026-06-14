package ua.cv.westward.blocker.persistence;

import androidx.room.AutoMigration;
import androidx.room.Database;
import androidx.room.DeleteColumn;
import androidx.room.RenameTable;
import androidx.room.RoomDatabase;
import androidx.room.migration.AutoMigrationSpec;

import ua.cv.westward.blocker.model.entity.BlockEventEntity;
import ua.cv.westward.blocker.model.entity.CallLogRecord;
import ua.cv.westward.blocker.model.entity.LogEntity;
import ua.cv.westward.blocker.model.entity.RuleEntity;
import ua.cv.westward.blocker.model.entity.SmsRecord;
import ua.cv.westward.blocker.persistence.dao.BlockEventDao;
import ua.cv.westward.blocker.persistence.dao.CallLogDao;
import ua.cv.westward.blocker.persistence.dao.LogDao;
import ua.cv.westward.blocker.persistence.dao.RuleDao;
import ua.cv.westward.blocker.persistence.dao.SmsDao;

@Database(
    entities = {SmsRecord.class, CallLogRecord.class, RuleEntity.class,
                LogEntity.class, BlockEventEntity.class},
    version  = 5,
    autoMigrations = {
        @AutoMigration(from = 1, to = 2),
        @AutoMigration(from = 2, to = 3, spec = AppDatabase.SmsMigrationSpec.class),
        @AutoMigration(from = 3, to = 4),
        @AutoMigration(from = 4, to = 5, spec = AppDatabase.RuleMigrationSpec.class)
    }
)
public abstract class AppDatabase extends RoomDatabase {
    public abstract CallLogDao callLogDao();
    public abstract RuleDao ruleDao();
    public abstract SmsDao smsMessageDao();
    public abstract LogDao logDao();
    public abstract BlockEventDao blockEventDao();

    @DeleteColumn(tableName = "sms", columnName = "totalCount")
    @DeleteColumn(tableName = "sms", columnName = "unreadCount")
    public static class SmsMigrationSpec implements AutoMigrationSpec {}

    @RenameTable(fromTableName = "blacklist", toTableName = "rules")
    public static class RuleMigrationSpec implements AutoMigrationSpec {}
}
