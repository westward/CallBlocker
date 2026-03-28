package ua.cv.westward.smscallblocker.persistence.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

import ua.cv.westward.smscallblocker.model.entity.CallLogEntity;

@Dao
public interface CallLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert( CallLogEntity entry );

    @Delete
    void delete( CallLogEntity entry );

    @Query("SELECT * FROM call_logs ORDER BY timestamp DESC")
    LiveData<List<CallLogEntity>> getAllCalls();

    @Query("DELETE FROM call_logs WHERE id = :id")
    void deleteById( long id );

    @Query("DELETE FROM call_logs")
    void deleteAll();
}
