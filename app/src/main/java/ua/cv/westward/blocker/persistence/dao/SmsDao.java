package ua.cv.westward.blocker.persistence.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

import io.reactivex.Observable;
import ua.cv.westward.blocker.model.entity.BlockedSender;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.model.entity.SmsRecord;

@Dao
public interface SmsDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert( SmsRecord message );

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert( List<SmsRecord> messages );

    @Delete
    void delete( SmsRecord message );

    /** Deletes all messages from any of the given senders. */
    @Query( "DELETE FROM sms WHERE sender IN (:senders)" )
    void deleteAllBySenders( List<String> senders );

    @Query( "SELECT *, (SELECT COUNT(*) FROM rules WHERE rules.phoneNumber = sms.sender AND rules.type = 0) > 0 AS isBlacklisted, " +
            "(SELECT COUNT(*) FROM rules WHERE rules.phoneNumber = sms.sender AND rules.type = 1) > 0 AS isWhitelisted, " +
            "0 AS totalCount, 0 AS unreadCount, 0 AS blockedCount " +
            "FROM sms ORDER BY timestamp DESC" )
    LiveData<List<SmsEntity>> getAll();

    /**
     * Returns one row per sender: the most-recent message fields plus aggregate counts.
     * Results are ordered by the most-recent message timestamp descending.
     */
    @Query(
        "SELECT s1.id AS id, s1.sender AS sender, s1.body AS body, s1.timestamp AS timestamp, " +
            "s1.isUnread AS isUnread, s1.isBlocked AS isBlocked, " +
            "(SELECT COUNT(*) FROM rules WHERE rules.phoneNumber = s1.sender AND rules.type = 0) > 0 AS isBlacklisted, " +
            "(SELECT COUNT(*) FROM rules WHERE rules.phoneNumber = s1.sender AND rules.type = 1) > 0 AS isWhitelisted, " +
            "COUNT(*) AS totalCount, " +
            "SUM(CASE WHEN s2.isUnread = 1 THEN 1 ELSE 0 END) AS unreadCount, " +
            "SUM(CASE WHEN s2.isBlocked = 1 THEN 1 ELSE 0 END) AS blockedCount " +
            "FROM sms s1 " +
            "JOIN sms s2 ON s1.sender = s2.sender " +
            "WHERE s1.timestamp = (SELECT MAX(timestamp) FROM sms WHERE sender = s1.sender) " +
            "GROUP BY s1.sender " +
            "ORDER BY s1.timestamp DESC"
    )
    Observable<List<SmsEntity>> getAllAggregated();

    @Query( "SELECT *, (SELECT COUNT(*) FROM rules WHERE rules.phoneNumber = :sender AND rules.type = 0) > 0 AS isBlacklisted, " +
            "(SELECT COUNT(*) FROM rules WHERE rules.phoneNumber = :sender AND rules.type = 1) > 0 AS isWhitelisted, " +
            "0 AS totalCount, 0 AS unreadCount, 0 AS blockedCount " +
            "FROM sms WHERE sender = :sender ORDER BY timestamp DESC" )
    Observable<List<SmsEntity>> getBySender( String sender );

    @Query( "SELECT *, (SELECT COUNT(*) FROM rules WHERE rules.phoneNumber = sms.sender AND rules.type = 0) > 0 AS isBlacklisted, " +
            "(SELECT COUNT(*) FROM rules WHERE rules.phoneNumber = sms.sender AND rules.type = 1) > 0 AS isWhitelisted, " +
            "0 AS totalCount, 0 AS unreadCount, 0 AS blockedCount " +
            "FROM sms WHERE sender IN (:senders) ORDER BY timestamp DESC" )
    List<SmsEntity> getBySenders( List<String> senders );

    @Query( "SELECT COUNT(*) FROM sms WHERE isUnread = 1" )
    Observable<Integer> getUnreadCount();

    /**
     * Returns one row per sender that has unread, blocked messages, newest sender first.
     * Drives the "Blocked SMS" notification.
     */
    @Query( "SELECT sender AS sender, COUNT(*) AS count, MAX(timestamp) AS lastTimestamp " +
            "FROM sms WHERE isUnread = 1 AND isBlocked = 1 " +
            "GROUP BY sender ORDER BY lastTimestamp DESC" )
    Observable<List<BlockedSender>> getUnreadBlockedSenders();

    @Query( "UPDATE sms SET isBlocked = :isBlocked WHERE sender = :sender" )
    int markAllBySenderAsBlocked( String sender, boolean isBlocked );

    @Query( "UPDATE sms SET isUnread = :isUnread" )
    int markAllAsUnread( boolean isUnread );

    /** Marks all messages from the given sender as read/unread. */
    @Query( "UPDATE sms SET isUnread = :isUnread WHERE sender = :sender" )
    int markAllBySenderAsUnread( String sender, boolean isUnread );
}
