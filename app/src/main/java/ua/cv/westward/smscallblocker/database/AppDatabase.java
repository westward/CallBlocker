package ua.cv.westward.smscallblocker.database;

import androidx.room.Database;
import androidx.room.RoomDatabase;

import ua.cv.westward.smscallblocker.database.dao.BlacklistDao;
import ua.cv.westward.smscallblocker.database.dao.CallLogDao;
import ua.cv.westward.smscallblocker.database.dao.SmsMessageDao;
import ua.cv.westward.smscallblocker.database.entity.BlacklistEntity;
import ua.cv.westward.smscallblocker.database.entity.CallLogEntity;
import ua.cv.westward.smscallblocker.database.entity.SmsMessageEntity;

@Database(
    entities = {SmsMessageEntity.class, CallLogEntity.class, BlacklistEntity.class},
    version  = 1,
    exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {
    public abstract SmsMessageDao smsMessageDao();
    public abstract CallLogDao callLogDao();
    public abstract BlacklistDao blacklistDao();
}
