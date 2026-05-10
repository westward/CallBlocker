package ua.cv.westward.blocker.model.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "call_logs")
public class CallLogEntity {

    public static final int TYPE_INCOMING = 0;
    public static final int TYPE_OUTGOING = 1;
    public static final int TYPE_MISSED   = 2;
    public static final int TYPE_BLOCKED  = 3;

    @PrimaryKey(autoGenerate = true)
    public final long    id;
    public final String  phoneNumber;
    public final long    timestamp;
    public final int     callType;
    public final boolean isBlocked;
    public final int     duration;        // in seconds

    // Position of this item within its day-section (0-based). Not stored in DB.
    @Ignore public int   indexInSection;
    // Total number of items in this day-section. Not stored in DB.
    @Ignore public int   sectionCount;

    public CallLogEntity( long id, String phoneNumber, long timestamp, int callType, boolean isBlocked, int duration ) {
        this.id = id;
        this.phoneNumber = phoneNumber;
        this.timestamp = timestamp;
        this.callType = callType;
        this.isBlocked = isBlocked;
        this.duration = duration;
    }

    public Builder newBuilder() {
        return new Builder()
            .phoneNumber( phoneNumber )
            .timestamp( timestamp )
            .callType( callType )
            .isBlocked( isBlocked )
            .duration( duration );
    }

    @NonNull
    @Override
    public String toString() {
        return String.format( "CallLogEntity {%s}", phoneNumber );
    }

    /* Builder */

    public static class Builder {
        private String phoneNumber;
        private long timestamp = System.currentTimeMillis();
        private int callType = TYPE_INCOMING;
        private boolean isBlocked = false;
        private int duration = 0;

        public Builder() {}

        public CallLogEntity build() {
            return new CallLogEntity( 0, phoneNumber, timestamp, callType, isBlocked, duration );
        }

        public Builder phoneNumber( String phoneNumber ) {
            this.phoneNumber = phoneNumber;
            return this;
        }

        public Builder timestamp( long timestamp ) {
            this.timestamp = timestamp;
            return this;
        }

        public Builder callType( int callType ) {
            this.callType = callType;
            return this;
        }

        public Builder isBlocked( boolean isBlocked ) {
            this.isBlocked = isBlocked;
            return this;
        }

        public Builder duration( int duration ) {
            this.duration = duration;
            return this;
        }
    }
}
