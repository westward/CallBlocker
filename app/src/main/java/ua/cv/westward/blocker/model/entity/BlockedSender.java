package ua.cv.westward.blocker.model.entity;

import androidx.annotation.NonNull;

/**
 * One sender with unread, blocked messages, as produced by
 * {@code SmsDao.getUnreadBlockedSenders()}. Not a Room entity — a query projection.
 */
public class BlockedSender {

    public final String sender;
    /** Number of unread, blocked messages from this sender. */
    public final int count;
    /** Timestamp of this sender's most recent unread, blocked message. */
    public final long lastTimestamp;

    public BlockedSender( String sender, int count, long lastTimestamp ) {
        this.sender = sender;
        this.count = count;
        this.lastTimestamp = lastTimestamp;
    }

    @NonNull
    @Override
    public String toString() {
        return String.format( "BlockedSender {%s, %d}", sender, count );
    }
}
