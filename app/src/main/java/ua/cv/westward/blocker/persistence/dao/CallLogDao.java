package ua.cv.westward.blocker.persistence.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

import io.reactivex.Observable;
import io.reactivex.Single;
import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.model.entity.CallLogRecord;

@Dao
public interface CallLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert( CallLogRecord entry );

    @Delete
    void delete( CallLogRecord entry );

    @Query( "SELECT *, " +
            "(SELECT COUNT(*) FROM rules WHERE rules.phoneNumber = call_logs.phoneNumber AND rules.type = 0) > 0 AS isBlacklisted, " +
            "(SELECT COUNT(*) FROM rules WHERE rules.phoneNumber = call_logs.phoneNumber AND rules.type = 1) > 0 AS isWhitelisted " +
            "FROM call_logs ORDER BY timestamp DESC" )
    Observable<List<CallLogEntity>> getAllCalls();

    @Query("SELECT COUNT(*) FROM call_logs WHERE timestamp < :cutoff")
    Single<Integer> countOlderThan( long cutoff );

    @Query("DELETE FROM call_logs WHERE timestamp < :cutoff")
    void deleteOlderThan( long cutoff );
}
