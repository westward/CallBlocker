package ua.cv.westward.smscallblocker.persistence.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

import ua.cv.westward.smscallblocker.model.entity.LogEntity;

@Dao
public interface LogDao {

    @Insert( onConflict = OnConflictStrategy.REPLACE )
    void insert( LogEntity entity );

    @Query( "SELECT * FROM log ORDER BY timestamp DESC" )
    LiveData<List<LogEntity>> getAllLog();


    @Query( "DELETE FROM log" )
    void deleteAllLog();
}
