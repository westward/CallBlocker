package ua.cv.westward.smscallblocker.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

import ua.cv.westward.smscallblocker.model.SmsMessage;

@Dao
public interface SmsMessageDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(SmsMessage message);

    @Delete
    void delete(SmsMessage message);

    @Query("SELECT * FROM sms_messages ORDER BY timestamp DESC")
    LiveData<List<SmsMessage>> getAllSms();

    @Query("SELECT * FROM sms_messages WHERE isBlocked = 0 ORDER BY timestamp DESC")
    LiveData<List<SmsMessage>> getReceivedSms();

    @Query("DELETE FROM sms_messages WHERE id = :id")
    void deleteById(long id);
}
