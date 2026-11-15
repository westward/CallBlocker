package ua.cv.westward.blocker.model.entity;

import androidx.compose.runtime.Immutable;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

import java.util.Objects;

@Entity(tableName = "log")
@Immutable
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

    @Override
    public boolean equals( Object o ) {
        if( o == null || getClass() != o.getClass() ) return false;
        LogEntity logEntity = (LogEntity) o;
        return id == logEntity.id &&
            timestamp == logEntity.timestamp &&
            priority == logEntity.priority &&
            Objects.equals( tag, logEntity.tag ) &&
            Objects.equals( message, logEntity.message );
    }

    @Override
    public int hashCode() {
        return Objects.hash( id, timestamp, priority, tag, message );
    }
}
