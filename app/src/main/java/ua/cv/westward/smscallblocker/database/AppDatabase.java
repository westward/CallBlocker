package ua.cv.westward.smscallblocker.database;

import androidx.room.Database;
import androidx.room.RoomDatabase;

import ua.cv.westward.smscallblocker.model.BlacklistEntry;
import ua.cv.westward.smscallblocker.model.CallLogEntry;
import ua.cv.westward.smscallblocker.model.SmsMessage;

@Database(
    entities = {SmsMessage.class, CallLogEntry.class, BlacklistEntry.class},
    version  = 1,
    exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {
    public abstract SmsMessageDao smsMessageDao();
    public abstract CallLogDao    callLogDao();
    public abstract BlacklistDao  blacklistDao();
}
