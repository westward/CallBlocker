package ua.cv.westward.blocker.persistence;

import androidx.room.Database;
import androidx.room.RoomDatabase;

import ua.cv.westward.blocker.model.entity.BlacklistEntity;
import ua.cv.westward.blocker.model.entity.BlockEventEntity;
import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.model.entity.LogEntity;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.persistence.dao.BlacklistDao;
import ua.cv.westward.blocker.persistence.dao.BlockEventDao;
import ua.cv.westward.blocker.persistence.dao.CallLogDao;
import ua.cv.westward.blocker.persistence.dao.LogDao;
import ua.cv.westward.blocker.persistence.dao.SmsDao;

@Database(
    entities = {SmsEntity.class, CallLogEntity.class, BlacklistEntity.class,
                LogEntity.class, BlockEventEntity.class},
    version  = 2,
    exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {
    public abstract CallLogDao callLogDao();
    public abstract BlacklistDao blacklistDao();
    public abstract SmsDao smsMessageDao();
    public abstract LogDao logDao();
    public abstract BlockEventDao blockEventDao();
}
