package ua.cv.westward.smscallblocker.database.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "call_logs")
public class CallLogEntity {

    public static final int TYPE_INCOMING = 0;
    public static final int TYPE_OUTGOING = 1;
    public static final int TYPE_MISSED   = 2;
    public static final int TYPE_BLOCKED  = 3;

    @PrimaryKey(autoGenerate = true)
    public long id;
    public String phoneNumber;
    public long timestamp;
    public int callType;
    public boolean isBlocked;
    public int duration;            // seconds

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
}
