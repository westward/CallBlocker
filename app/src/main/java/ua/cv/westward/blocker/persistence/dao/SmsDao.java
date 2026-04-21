package ua.cv.westward.blocker.persistence.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;
import java.util.Set;

import io.reactivex.Flowable;
import ua.cv.westward.blocker.model.entity.SmsEntity;

@Dao
public interface SmsDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert( SmsEntity message );

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert( List<SmsEntity> messages );

    @Delete
    void delete( SmsEntity message );

    @Query( "DELETE FROM sms WHERE id IN (:ids)" )
    void deleteSelectedSms( Set<Long> ids );

    @Query( "SELECT * FROM sms ORDER BY timestamp DESC" )
    LiveData<List<SmsEntity>> getAllSms();

    @Query( "SELECT * FROM sms WHERE isBlocked = 0 ORDER BY timestamp DESC" )
    LiveData<List<SmsEntity>> getReceivedSms();

    @Query( "SELECT * FROM sms WHERE id IN (:ids)" )
    List<SmsEntity> getSmsByIds( Set<Long> ids );

    @Query( "SELECT COUNT(*) FROM sms WHERE isUnread = 1" )
    Flowable<Integer> getUnreadSmsCount();

    @Query( "UPDATE sms SET isBlocked = :isBlocked WHERE sender = :sender" )
    void markAllAsBlocked( String sender, boolean isBlocked );

    @Query( "UPDATE sms SET isUnread = :isUnread WHERE id IN (:ids)" )
    void markSelectedSmsAsUnread( Set<Long> ids, boolean isUnread );
}
