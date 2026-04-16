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

    @Query( "SELECT * FROM log WHERE priority >= :priority ORDER BY timestamp ASC" )
    LiveData<List<LogEntity>> getFilteredLog( int priority );

    @Query( "SELECT * FROM log ORDER BY timestamp ASC" )
    List<LogEntity> getAllLogSync();

    @Query( "DELETE FROM log" )
    void deleteAllLog();

    @Query( "DELETE FROM log WHERE timestamp < :cutoffTimestamp" )
    void deleteOldLog( long cutoffTimestamp );
}
