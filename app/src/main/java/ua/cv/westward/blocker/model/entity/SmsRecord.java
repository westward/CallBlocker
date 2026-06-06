package ua.cv.westward.blocker.model.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "sms")
public class SmsRecord {

    @PrimaryKey(autoGenerate = true)
    public final long id;
    public final String sender;
    public final String body;
    public final long timestamp;
    public final boolean isBlocked;
    public final boolean isUnread;

    public SmsRecord( long id, String sender, String body, long timestamp,
                      boolean isBlocked, boolean isUnread ) {
        this.id = id;
        this.sender = sender;
        this.body = body;
        this.timestamp = timestamp;
        this.isBlocked = isBlocked;
        this.isUnread = isUnread;
    }

    @NonNull
    public static SmsRecord fromEntity( @NonNull SmsEntity entity ) {
        return new SmsRecord( entity.id, entity.sender, entity.body, entity.timestamp,
                              entity.isBlocked, entity.isUnread );
    }
}
