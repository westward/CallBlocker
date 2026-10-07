package ua.cv.westward.blocker.model.entity;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;

/**
 * POJO representing an SMS message with calculated/aggregated fields.
 * This class is NOT a Room entity, allowing it to be used for complex query results.
 */
public class SmsEntity implements Parcelable {

    public final long id;
    public final String sender;
    public final String body;
    public final long timestamp;
    public final boolean isBlocked;
    public final boolean isUnread;

    // Aggregated fields, not stored in DB, but calculated when fetching summaries.
    public final boolean isBlacklisted;
    public final boolean isWhitelisted;
    public final int totalCount;
    public final int unreadCount;
    /** How many of this sender's messages were blocked. Aggregate; 0 outside summary queries. */
    public final int blockedCount;

    public SmsEntity( long id, String sender, String body, long timestamp,
                      boolean isBlocked, boolean isUnread, boolean isBlacklisted,
                      boolean isWhitelisted, int totalCount, int unreadCount, int blockedCount ) {
        this.id = id;
        this.sender    = sender;
        this.body      = body;
        this.timestamp = timestamp;
        this.isBlocked = isBlocked;
        this.isUnread = isUnread;
        this.isBlacklisted = isBlacklisted;
        this.isWhitelisted = isWhitelisted;
        this.totalCount = totalCount;
        this.unreadCount = unreadCount;
        this.blockedCount = blockedCount;
    }

    private SmsEntity( @NonNull Builder b ) {
        id = b.id;
        sender = b.sender;
        body = b.body;
        timestamp = b.timestamp;
        isBlocked = b.isBlocked;
        isUnread = b.isUnread;
        isBlacklisted = b.isBlacklisted;
        isWhitelisted = b.isWhitelisted;
        totalCount = b.totalCount;
        unreadCount = b.unreadCount;
        blockedCount = b.blockedCount;
    }

    public Builder newBuilder() {
        return new Builder( this );
    }

    /* Equals, hashCode, toString */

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
        return String.format( "SmsEntity {%s}", sender );
    }

    /* Parcelable implementation */

    protected SmsEntity( @NonNull Parcel in ) {
        id = in.readLong();
        sender = in.readString();
        body = in.readString();
        timestamp = in.readLong();
        isBlocked = in.readByte() != 0;
        isUnread = in.readByte() != 0;
        isBlacklisted = in.readByte() != 0;
        isWhitelisted = in.readByte() != 0;
        totalCount = in.readInt();
        unreadCount = in.readInt();
        blockedCount = in.readInt();
    }

    @Override
    public void writeToParcel( @NonNull Parcel dest, int flags ) {
        dest.writeLong( id );
        dest.writeString( sender );
        dest.writeString( body );
        dest.writeLong( timestamp );
        dest.writeByte( (byte) (isBlocked ? 1 : 0) );
        dest.writeByte( (byte) (isUnread ? 1 : 0) );
        dest.writeByte( (byte) (isBlacklisted ? 1 : 0) );
        dest.writeByte( (byte) (isWhitelisted ? 1 : 0) );
        dest.writeInt( totalCount );
        dest.writeInt( unreadCount );
        dest.writeInt( blockedCount );
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public static final Creator<SmsEntity> CREATOR = new Creator<>() {
        @NonNull
        @Override
        public SmsEntity createFromParcel( Parcel in ) {
            return new SmsEntity( in );
        }

        @NonNull
        @Override
        public SmsEntity[] newArray( int size ) {
            return new SmsEntity[size];
        }
    };

    // ================================================================
    /* Builder */

    public static class Builder {
        private long id = 0;
        private String sender;
        private String body;
        private long timestamp = System.currentTimeMillis();
        private boolean isBlocked = false;
        private boolean isUnread = true;
        private boolean isBlacklisted = false;
        private boolean isWhitelisted = false;
        private int totalCount = 0;
        private int unreadCount = 0;
        private int blockedCount = 0;

        public Builder() {}

        private Builder( @NonNull SmsEntity entity ) {
            this.id = entity.id;
            this.sender = entity.sender;
            this.body = entity.body;
            this.timestamp = entity.timestamp;
            this.isBlocked = entity.isBlocked;
            this.isUnread = entity.isUnread;
            this.isBlacklisted = entity.isBlacklisted;
            this.isWhitelisted = entity.isWhitelisted;
            this.totalCount = entity.totalCount;
            this.unreadCount = entity.unreadCount;
            this.blockedCount = entity.blockedCount;
        }

        public SmsEntity build() {
            return new SmsEntity( this );
        }

        public Builder id( long id ) {
            this.id = id;
            return this;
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

        public Builder isBlacklisted( boolean isBlacklisted ) {
            this.isBlacklisted = isBlacklisted;
            return this;
        }

        public Builder isWhitelisted( boolean isWhitelisted ) {
            this.isWhitelisted = isWhitelisted;
            return this;
        }

        public Builder blockedCount( int blockedCount ) {
            this.blockedCount = blockedCount;
            return this;
        }
    }
}
