package ua.cv.westward.blocker.persistence.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.reactivex.Observable
import io.reactivex.Single
import kotlinx.coroutines.flow.Flow
import ua.cv.westward.blocker.model.entity.CallLogEntity
import ua.cv.westward.blocker.model.entity.CallLogRecord

@Dao
interface CallLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(entry: CallLogRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(entries: List<CallLogRecord>)

    @Delete
    fun delete(entries: List<CallLogRecord>)

    @Query( "SELECT *, " +
            "(SELECT COUNT(*) FROM rules WHERE rules.phoneNumber = call_logs.phoneNumber AND rules.type = 0) > 0 AS isBlacklisted, " +
            "(SELECT COUNT(*) FROM rules WHERE rules.phoneNumber = call_logs.phoneNumber AND rules.type = 1) > 0 AS isWhitelisted " +
            "FROM call_logs ORDER BY timestamp DESC" )
    fun getAllCalls(): Observable<List<CallLogEntity>>

    @Query( "SELECT *, " +
            "(SELECT COUNT(*) FROM rules WHERE rules.phoneNumber = call_logs.phoneNumber AND rules.type = 0) > 0 AS isBlacklisted, " +
            "(SELECT COUNT(*) FROM rules WHERE rules.phoneNumber = call_logs.phoneNumber AND rules.type = 1) > 0 AS isWhitelisted " +
            "FROM call_logs ORDER BY timestamp DESC" )
    fun allCalls(): Flow<List<CallLogEntity>>

    @Query("SELECT COUNT(*) FROM call_logs WHERE timestamp < :cutoff")
    fun countOlderThan(cutoff: Long): Single<Int>

    @Query("DELETE FROM call_logs WHERE timestamp < :cutoff")
    fun deleteOlderThan(cutoff: Long)
}
