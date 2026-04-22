package ua.cv.westward.blocker.model.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "sms")
public class SmsEntity {

    @PrimaryKey(autoGenerate = true)
    public final long id;
    public final String sender;
    public final String body;
    public final long timestamp;
    public final boolean isBlocked;
    public final boolean isUnread;

    public SmsEntity( long id, String sender, String body, long timestamp, boolean isBlocked, boolean isUnread ) {
        this.id = id;
        this.sender    = sender;
        this.body      = body;
        this.timestamp = timestamp;
        this.isBlocked = isBlocked;
        this.isUnread = isUnread;
    }

    public Builder newBuilder() {
        return new Builder()
            .sender( sender )
            .body( body )
            .timestamp( timestamp )
            .isBlocked( isBlocked )
            .isUnread( isUnread );
    }

    @Override
    public boolean equals( Object obj ) {
        if( this == obj ) return true;
        if( obj == null || getClass() != obj.getClass() ) return false;
        SmsEntity other = (SmsEntity) obj;
        return id == other.id;
    }

    @Override
    public int hashCode() {
        return Long.hashCode( id );
    }

    @NonNull
    @Override
    public String toString() {
        return String.format( "SmsEntity {sender=%s}", sender );
    }

    /* Builder */

    public static class Builder {
        private String sender;
        private String body;
        private long timestamp = System.currentTimeMillis();
        private boolean isBlocked = false;
        private boolean isUnread = true;

        public Builder() {}

        public SmsEntity build() {
            return new SmsEntity( 0, sender, body, timestamp, isBlocked, isUnread );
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

        public Builder isUnread( boolean isUnread ) {
            this.isUnread = isUnread;
            return this;
        }
    }
}
