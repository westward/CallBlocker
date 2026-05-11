package ua.cv.westward.blocker.model.entity;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Permanent record of every SMS / call blocking or passing event.
 * This table is NEVER cleared when the user deletes sms or call_logs rows,
 * so statistics survive historical clean-ups.
 * <p>
 * Created by Vladimir Kuts on 11.05.2026.
 */
@Entity(
    tableName = "block_events",
    indices   = { @Index("timestamp"), @Index("phoneNumber") }
)
public class BlockEventEntity {

    public static final int TYPE_SMS  = 0;
    public static final int TYPE_CALL = 1;

    @PrimaryKey(autoGenerate = true)
    public final long    id;
    public final String  phoneNumber;
    public final int     eventType;   // TYPE_SMS or TYPE_CALL
    public final long    timestamp;   // epoch millis
    public final boolean wasBlocked;

    public BlockEventEntity( long id, String phoneNumber, int eventType,
                             long timestamp, boolean wasBlocked ) {
        this.id          = id;
        this.phoneNumber = phoneNumber;
        this.eventType   = eventType;
        this.timestamp   = timestamp;
        this.wasBlocked  = wasBlocked;
    }

    /* Builder */

    public static class Builder {
        private String  phoneNumber;
        private int     eventType;
        private long    timestamp  = System.currentTimeMillis();
        private boolean wasBlocked = false;

        public BlockEventEntity build() {
            return new BlockEventEntity( 0, phoneNumber, eventType, timestamp, wasBlocked );
        }

        public Builder phoneNumber( String phoneNumber ) {
            this.phoneNumber = phoneNumber;
            return this;
        }

        public Builder eventType( int eventType ) {
            this.eventType = eventType;
            return this;
        }

        public Builder timestamp( long timestamp ) {
            this.timestamp = timestamp;
            return this;
        }

        public Builder wasBlocked( boolean wasBlocked ) {
            this.wasBlocked = wasBlocked;
            return this;
        }
    }
}

