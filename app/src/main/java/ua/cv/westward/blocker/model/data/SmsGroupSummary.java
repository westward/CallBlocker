package ua.cv.westward.blocker.model.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;

import ua.cv.westward.blocker.model.entity.SmsEntity;

/**
 * Projection returned by {@link ua.cv.westward.blocker.persistence.dao.SmsDao#getGroupedSummaries()}.
 * Represents the most-recent SMS from a sender together with aggregate counts
 * for the whole conversation thread.
 */
public class SmsGroupSummary {

    /** ID of the most-recent message from this sender. */
    public final long id;
    public final String sender;
    /** Body of the most-recent message. */
    public final String body;
    /** Timestamp of the most-recent message. */
    public final long timestamp;
    public final boolean isBlocked;
    public final boolean isUnread;
    /** Total number of messages from this sender in the database. */
    @ColumnInfo(name = "totalCount")
    public final int totalCount;
    /** Number of unread messages from this sender. */
    @ColumnInfo(name = "unreadCount")
    public final int unreadCount;

    public SmsGroupSummary( long id, String sender, String body, long timestamp,
                            boolean isBlocked, boolean isUnread, int totalCount, int unreadCount ) {
        this.id          = id;
        this.sender      = sender;
        this.body        = body;
        this.timestamp   = timestamp;
        this.isBlocked   = isBlocked;
        this.isUnread    = isUnread;
        this.totalCount  = totalCount;
        this.unreadCount = unreadCount;
    }

    /**
     * Reconstructs a plain {@link SmsEntity} from this summary (using the most-recent message data).
     */
    public SmsEntity toSmsEntity() {
        return new SmsEntity( id, sender, body, timestamp, isBlocked, isUnread );
    }

    @NonNull
    @Override
    public String toString() {
        return String.format( "SmsGroupSummary {%s}", sender );
    }
}

