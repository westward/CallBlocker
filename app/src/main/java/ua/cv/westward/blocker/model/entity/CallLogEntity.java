package ua.cv.westward.blocker.model.entity;

import androidx.annotation.NonNull;

/**
 * POJO representing a call log entry with calculated/aggregated fields.
 * This class is NOT a Room entity, allowing it to be used for complex query results.
 */
public class CallLogEntity {

    public static final int TYPE_INCOMING = 0;
    public static final int TYPE_OUTGOING = 1;
    public static final int TYPE_MISSED   = 2;
    public static final int TYPE_BLOCKED  = 3;

    public final long    id;
    public final String  phoneNumber;
    public final long    timestamp;
    public final int     callType;
    public final boolean isBlocked;
    public final int     duration;        // in seconds

    // Aggregated fields, not stored in DB, but calculated when fetching.
    public final boolean isBlacklisted;
    public final boolean isWhitelisted;

    public CallLogEntity( long id, String phoneNumber, long timestamp, int callType,
                          boolean isBlocked, int duration, boolean isBlacklisted, boolean isWhitelisted ) {
        this.id = id;
        this.phoneNumber = phoneNumber;
        this.timestamp = timestamp;
        this.callType = callType;
        this.isBlocked = isBlocked;
        this.duration = duration;
        this.isBlacklisted = isBlacklisted;
        this.isWhitelisted = isWhitelisted;
    }

    public Builder newBuilder() {
        return new Builder()
            .id( id )
            .phoneNumber( phoneNumber )
            .timestamp( timestamp )
            .callType( callType )
            .isBlocked( isBlocked )
            .duration( duration )
            .isBlacklisted( isBlacklisted )
            .isWhitelisted( isWhitelisted );
    }

    @NonNull
    @Override
    public String toString() {
        return String.format( "CallLogEntity {%s}", phoneNumber );
    }

    /* Builder */

    public static class Builder {
        private long id = 0;
        private String phoneNumber;
        private long timestamp = System.currentTimeMillis();
        private int callType = TYPE_INCOMING;
        private boolean isBlocked = false;
        private int duration = 0;
        private boolean isBlacklisted = false;
        private boolean isWhitelisted = false;

        public Builder() {}

        public CallLogEntity build() {
            return new CallLogEntity( id, phoneNumber, timestamp, callType, isBlocked, duration, isBlacklisted, isWhitelisted );
        }

        public Builder id( long id ) {
            this.id = id;
            return this;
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

        public Builder isBlacklisted( boolean isBlacklisted ) {
            this.isBlacklisted = isBlacklisted;
            return this;
        }

        public Builder isWhitelisted( boolean isWhitelisted ) {
            this.isWhitelisted = isWhitelisted;
            return this;
        }
    }
}
