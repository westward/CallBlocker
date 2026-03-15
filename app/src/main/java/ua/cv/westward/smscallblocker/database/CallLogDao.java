package ua.cv.westward.smscallblocker.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

import ua.cv.westward.smscallblocker.model.CallLogEntry;

@Dao
public interface CallLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(CallLogEntry entry);

    @Delete
    void delete(CallLogEntry entry);

    @Query("SELECT * FROM call_logs ORDER BY timestamp DESC")
    LiveData<List<CallLogEntry>> getAllCalls();

    @Query("DELETE FROM call_logs WHERE id = :id")
    void deleteById(long id);
}
