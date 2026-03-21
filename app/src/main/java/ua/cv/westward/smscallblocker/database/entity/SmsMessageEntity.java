package ua.cv.westward.smscallblocker.database.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "sms_messages")
public class SmsMessageEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;
    public String sender;
    public String body;
    public long timestamp;
    public boolean isBlocked;

    public SmsMessageEntity() {}

    public SmsMessageEntity( String sender, String body, long timestamp, boolean isBlocked ) {
        this.sender    = sender;
        this.body      = body;
        this.timestamp = timestamp;
        this.isBlocked = isBlocked;
    }

    public long getId()        { return id; }
    public String getSender()  { return sender; }
    public String getBody()    { return body; }
    public long getTimestamp() { return timestamp; }
    public boolean isBlocked() { return isBlocked; }
}
