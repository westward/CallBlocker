package ua.cv.westward.blocker.model.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "call_logs")
public class CallLogRecord {

    @PrimaryKey(autoGenerate = true)
    public final long    id;
    public final String  phoneNumber;
    public final long    timestamp;
    public final int     callType;
    public final boolean isBlocked;
    public final int     duration;

    public CallLogRecord( long id, String phoneNumber, long timestamp, int callType, boolean isBlocked, int duration ) {
        this.id = id;
        this.phoneNumber = phoneNumber;
        this.timestamp = timestamp;
        this.callType = callType;
        this.isBlocked = isBlocked;
        this.duration = duration;
    }

    @NonNull
    public static CallLogRecord fromEntity( @NonNull CallLogEntity entity ) {
        return new CallLogRecord( entity.id, entity.phoneNumber, entity.timestamp,
                                  entity.callType, entity.isBlocked, entity.duration );
    }
}
