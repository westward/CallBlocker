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
import ua.cv.westward.blocker.model.entity.SmsGroupSummary;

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

    /**
     * Returns one row per sender: the most-recent message fields plus aggregate counts.
     * Results are ordered by the most-recent message timestamp descending.
     */
    @Query(
        "SELECT s1.id, s1.sender, s1.body, s1.timestamp, s1.isBlocked, s1.isUnread, " +
            "COUNT(*) AS totalCount, " +
            "SUM(CASE WHEN s2.isUnread = 1 THEN 1 ELSE 0 END) AS unreadCount " +
            "FROM sms s1 " +
            "JOIN sms s2 ON s1.sender = s2.sender " +
            "WHERE s1.timestamp = (SELECT MAX(timestamp) FROM sms WHERE sender = s1.sender) " +
            "GROUP BY s1.sender " +
            "ORDER BY s1.timestamp DESC"
    )
    LiveData<List<SmsGroupSummary>> getGroupedSmsSummaries();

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

    /** Returns all messages from the given sender. */
    @Query( "SELECT * FROM sms WHERE sender = :sender ORDER BY timestamp DESC" )
    List<SmsEntity> getSmsBySender( String sender );

    /** Returns a live, reactive list of all messages from the given sender. */
    @Query( "SELECT * FROM sms WHERE sender = :sender ORDER BY timestamp DESC" )
    LiveData<List<SmsEntity>> getSmsBySenderLive( String sender );

    /** Returns all messages from any of the given senders. */
    @Query( "SELECT * FROM sms WHERE sender IN (:senders) ORDER BY timestamp DESC" )
    List<SmsEntity> getSmsBySenders( Set<String> senders );

    /** Deletes all messages from the given sender. */
    @Query( "DELETE FROM sms WHERE sender = :sender" )
    void deleteAllBySender( String sender );

    /** Deletes all messages from any of the given senders. */
    @Query( "DELETE FROM sms WHERE sender IN (:senders)" )
    void deleteAllBySenders( Set<String> senders );

    /** Marks all messages from the given sender as read/unread. */
    @Query( "UPDATE sms SET isUnread = :isUnread WHERE sender = :sender" )
    void markAllBySenderAsUnread( String sender, boolean isUnread );
}
