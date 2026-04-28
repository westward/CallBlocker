package ua.cv.westward.blocker.model.entity;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "sms")
public class SmsEntity implements Parcelable {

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
    }

    @Override
    public void writeToParcel( @NonNull Parcel dest, int flags ) {
        dest.writeLong( id );
        dest.writeString( sender );
        dest.writeString( body );
        dest.writeLong( timestamp );
        dest.writeByte( (byte) (isBlocked ? 1 : 0) );
        dest.writeByte( (byte) (isUnread ? 1 : 0) );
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
