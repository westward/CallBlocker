package ua.cv.westward.smscallblocker.model.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "sms_messages")
public class SmsMessageEntity {

    @PrimaryKey(autoGenerate = true)
    public final long id;
    public final String sender;
    public final String body;
    public final long timestamp;
    public final boolean isBlocked;

    public SmsMessageEntity( long id, String sender, String body, long timestamp, boolean isBlocked ) {
        this.id = id;
        this.sender    = sender;
        this.body      = body;
        this.timestamp = timestamp;
        this.isBlocked = isBlocked;
    }

    public Builder newBuilder() {
        return new Builder()
            .sender( sender )
            .body( body )
            .timestamp( timestamp )
            .isBlocked( isBlocked );
    }

    /* Builder */

    public static class Builder {
        private String sender;
        private String body;
        private long timestamp = System.currentTimeMillis();
        private boolean isBlocked = false;

        public Builder() {}

        public SmsMessageEntity build() {
            return new SmsMessageEntity( 0, sender, body, timestamp, isBlocked );
        }

        public Builder sender( String sender ) {
            this.sender = sender;
            return this;
        }

        public Builder body( String body ) {
            this.body = body;
            return this;
        }

        public Builder timestamp( long timestamp ) {
            this.timestamp = timestamp;
            return this;
        }

        public Builder isBlocked( boolean isBlocked ) {
            this.isBlocked = isBlocked;
            return this;
        }
    }
}
