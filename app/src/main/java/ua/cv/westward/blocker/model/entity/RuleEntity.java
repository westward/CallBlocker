package ua.cv.westward.blocker.model.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.util.Locale;

@Entity(tableName = "rules", indices = {@Index(value = {"phoneNumber"}, unique = true)})
public class RuleEntity {

    public static final int TYPE_BLACKLIST = 0;
    public static final int TYPE_WHITELIST = 1;

    @PrimaryKey(autoGenerate = true)
    public final long id;
    @ColumnInfo(defaultValue = "0")
    public final int type;
    public final String phoneNumber;
    public final long addedAt;
    public final boolean blockCalls;
    public final boolean blockSms;
    @ColumnInfo(defaultValue = "0")
    public final boolean autoDelete;
    public final String note;

    public RuleEntity( long id, int type, String phoneNumber, long addedAt,
                       boolean blockCalls, boolean blockSms, boolean autoDelete, String note ) {
        this.id = id;
        this.type = type;
        this.phoneNumber = phoneNumber;
        this.addedAt = addedAt;
        this.blockCalls = blockCalls;
        this.blockSms = blockSms;
        this.autoDelete = autoDelete;
        this.note = note;
    }

    public Builder newBuilder() {
        return new Builder()
            .id( id )
            .type( type )
            .phoneNumber( phoneNumber )
            .addedAt( addedAt )
            .blockCalls( blockCalls )
            .blockSms( blockSms )
            .autoDelete( autoDelete )
            .note( note );
    }

    @NonNull
    @Override
    public String toString() {
        return String.format( Locale.US, "RuleEntity {%s, type=%d}", phoneNumber, type );
    }

    /* Builder */

    public static class Builder {
        private long id = 0;
        private int type = TYPE_BLACKLIST;
        private String phoneNumber;
        private long addedAt = System.currentTimeMillis();
        private boolean blockCalls = false;
        private boolean blockSms = false;
        private boolean autoDelete = false;
        private String note = null;

        public Builder() {}

        public RuleEntity build() {
            return new RuleEntity( id, type, phoneNumber, addedAt, blockCalls, blockSms, autoDelete, note );
        }

        public Builder id( long id ) {
            this.id = id;
            return this;
        }

        public Builder type( int type ) {
            this.type = type;
            return this;
        }

        public Builder phoneNumber( String phoneNumber ) {
            this.phoneNumber = phoneNumber;
            return this;
        }

        public Builder addedAt( long addedAt ) {
            this.addedAt = addedAt;
            return this;
        }

        public Builder blockCalls( boolean blockCalls ) {
            this.blockCalls = blockCalls;
            return this;
        }

        public Builder blockSms( boolean blockSms ) {
            this.blockSms = blockSms;
            return this;
        }

        public Builder autoDelete( boolean autoDelete ) {
            this.autoDelete = autoDelete;
            return this;
        }

        public Builder note( String note ) {
            this.note = note;
            return this;
        }
    }
}
