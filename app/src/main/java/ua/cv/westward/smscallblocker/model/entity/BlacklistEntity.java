package ua.cv.westward.smscallblocker.model.entity;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "blacklist")
public class BlacklistEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;
    public String phoneNumber;
    public long addedAt;
    public boolean blockCalls;
    public boolean blockSms;
    public String note;

    public BlacklistEntity() {}

    @Ignore
    public BlacklistEntity( String phoneNumber, boolean blockCalls, boolean blockSms, String note ) {
        this.phoneNumber = phoneNumber;
        this.addedAt     = System.currentTimeMillis();
        this.blockCalls  = blockCalls;
        this.blockSms    = blockSms;
        this.note        = note;
    }

    public long getId()             { return id; }
    public String getPhoneNumber()  { return phoneNumber; }
    public long getAddedAt()        { return addedAt; }
    public boolean isBlockCalls()   { return blockCalls; }
    public boolean isBlockSms()     { return blockSms; }
    public String getNote()         { return note; }
}
