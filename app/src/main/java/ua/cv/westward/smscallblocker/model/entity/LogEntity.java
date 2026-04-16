package ua.cv.westward.smscallblocker.model.entity;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "log")
public class LogEntity {

    @PrimaryKey(autoGenerate = true)
    public final long id;
    public final long timestamp;
    public final int priority;
    public final String tag;
    public final String message;

    public LogEntity( long id, long timestamp, int priority, String tag, String message ) {
        this.id = id;
        this.timestamp = timestamp;
        this.priority = priority;
        this.tag = tag;
        this.message = message;
    }

    @Ignore
    public LogEntity( int priority, String tag, String message ) {
        this.id = 0;
        this.timestamp = System.currentTimeMillis();
        this.priority = priority;
        this.tag = tag;
        this.message = message;
    }
}
