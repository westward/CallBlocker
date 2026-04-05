package ua.cv.westward.smscallblocker.persistence.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

import io.reactivex.Flowable;
import ua.cv.westward.smscallblocker.model.entity.SmsMessageEntity;

@Dao
public interface SmsMessageDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert( SmsMessageEntity message );

    @Delete
    void delete( SmsMessageEntity message );

    @Query("SELECT * FROM sms_messages ORDER BY timestamp DESC")
    LiveData<List<SmsMessageEntity>> getAllSms();

    @Query("SELECT * FROM sms_messages WHERE isBlocked = 0 ORDER BY timestamp DESC")
    LiveData<List<SmsMessageEntity>> getReceivedSms();

    @Query("DELETE FROM sms_messages WHERE id = :id")
    void deleteById( long id );

    @Query("DELETE FROM sms_messages")
    void deleteAll();

    @Query("SELECT COUNT(*) FROM sms_messages WHERE isUnread = 1")
    Flowable<Integer> getUnreadSmsCount();
}
