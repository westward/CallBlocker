package ua.cv.westward.smscallblocker.persistence;

import androidx.room.Database;
import androidx.room.RoomDatabase;

import ua.cv.westward.smscallblocker.model.entity.BlacklistEntity;
import ua.cv.westward.smscallblocker.model.entity.CallLogEntity;
import ua.cv.westward.smscallblocker.model.entity.SmsEntity;
import ua.cv.westward.smscallblocker.persistence.dao.BlacklistDao;
import ua.cv.westward.smscallblocker.persistence.dao.CallLogDao;
import ua.cv.westward.smscallblocker.persistence.dao.SmsDao;

@Database(
    entities = {SmsEntity.class, CallLogEntity.class, BlacklistEntity.class},
    version  = 1,
    exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {
    public abstract SmsDao smsMessageDao();
    public abstract CallLogDao callLogDao();
    public abstract BlacklistDao blacklistDao();
}
