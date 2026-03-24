package ua.cv.westward.smscallblocker.model.entity;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

import java.util.Objects;

@Entity(tableName = "call_logs")
public class CallLogEntity {

    public static final int TYPE_INCOMING = 0;
    public static final int TYPE_OUTGOING = 1;
    public static final int TYPE_MISSED   = 2;
    public static final int TYPE_BLOCKED  = 3;

    @PrimaryKey(autoGenerate = true)
    public long    id;
    public String  phoneNumber;
    public long    timestamp;
    public int     callType;
    public boolean isBlocked;
    public int     duration;        // seconds
    @Ignore
    public int     indexInSection;  // Position of this item within its day-section (0-based). Not stored in DB.
    @Ignore
    public int     sectionCount;    // Total number of items in this day-section. Not stored in DB.

    public CallLogEntity() {}

    public CallLogEntity( String phoneNumber, int callType, boolean isBlocked, int duration ) {
        this.phoneNumber = phoneNumber;
        this.timestamp   = System.currentTimeMillis();
        this.callType    = callType;
        this.isBlocked   = isBlocked;
        this.duration    = duration;
    }

    public long getId()             { return id; }
    public String getPhoneNumber()  { return phoneNumber; }
    public long getTimestamp()      { return timestamp; }
    public int getCallType()        { return callType; }
    public boolean isBlocked()      { return isBlocked; }
    public int getDuration()        { return duration; }

    @Override
    public boolean equals( Object o ) {
        if( o == null || getClass() != o.getClass() ) return false;
        CallLogEntity that = (CallLogEntity) o;
        return id == that.id
            && timestamp == that.timestamp
            && callType == that.callType
            && isBlocked == that.isBlocked
            && duration == that.duration
            && Objects.equals( phoneNumber, that.phoneNumber );
    }

    @Override
    public int hashCode() {
        return Objects.hash( id, phoneNumber, timestamp, callType, isBlocked, duration );
    }
}
