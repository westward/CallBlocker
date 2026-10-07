package ua.cv.westward.blocker.model.entity;

import android.annotation.SuppressLint;

import androidx.annotation.NonNull;

import java.util.Objects;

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

    @Override
    public boolean equals( Object obj ) {
        if( this == obj ) return true;
        if( obj == null || getClass() != obj.getClass() ) return false;
        BlockedSender other = (BlockedSender) obj;
        return count == other.count
            && lastTimestamp == other.lastTimestamp
            && Objects.equals( sender, other.sender );
    }

    @Override
    public int hashCode() {
        return Objects.hash( sender, count, lastTimestamp );
    }

    @SuppressLint("DefaultLocale")
    @NonNull
    @Override
    public String toString() {
        return String.format( "BlockedSender {%s, %d}", sender, count );
    }
}
