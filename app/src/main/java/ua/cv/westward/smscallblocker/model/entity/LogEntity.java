package ua.cv.westward.smscallblocker.model.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "log")
public class LogEntity {

    @PrimaryKey(autoGenerate = true)
    public final long id;
    public final long timestamp;
    public final LogLevel level;
    public final String tag;
    public final String message;

    public LogEntity( long id, long timestamp, LogLevel level, String tag, String message ) {
        this.id = id;
        this.timestamp = timestamp;
        this.level = level;
        this.tag = tag;
        this.message = message;
    }
}
