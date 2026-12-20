package ua.cv.westward.blocker.persistence.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import io.reactivex.Observable
import io.reactivex.Single
import kotlinx.coroutines.flow.Flow
import ua.cv.westward.blocker.AppConstants
import ua.cv.westward.blocker.model.entity.CallLogEntity
import ua.cv.westward.blocker.model.entity.CallLogRecord

@Dao
abstract class CallLogDao {

    @Transaction
    open fun insertAndTrim(entries: List<CallLogRecord>) {
        insert(entries)
        deleteOldEntries()
    }

    @Transaction
    open fun insertAndTrim(entry: CallLogRecord) {
        insert(entry)
        deleteOldEntries()
    }

    @Delete
    abstract fun delete(entries: List<CallLogRecord>)

    @Query( "SELECT *, " +
            "(SELECT COUNT(*) FROM rules WHERE rules.phoneNumber = call_logs.phoneNumber AND rules.type = 0) > 0 AS isBlacklisted, " +
            "(SELECT COUNT(*) FROM rules WHERE rules.phoneNumber = call_logs.phoneNumber AND rules.type = 1) > 0 AS isWhitelisted " +
            "FROM call_logs ORDER BY timestamp DESC" )
    abstract fun getAllCalls(): Observable<List<CallLogEntity>>

    @Query( "SELECT *, " +
            "(SELECT COUNT(*) FROM rules WHERE rules.phoneNumber = call_logs.phoneNumber AND rules.type = 0) > 0 AS isBlacklisted, " +
            "(SELECT COUNT(*) FROM rules WHERE rules.phoneNumber = call_logs.phoneNumber AND rules.type = 1) > 0 AS isWhitelisted " +
            "FROM call_logs ORDER BY timestamp DESC" )
    abstract fun allCalls(): Flow<List<CallLogEntity>>

    @Query("SELECT COUNT(*) FROM call_logs WHERE timestamp < :cutoff")
    abstract fun countOlderThan(cutoff: Long): Single<Int>

    @Query("DELETE FROM call_logs WHERE timestamp < :cutoff")
    abstract fun deleteOlderThan(cutoff: Long)

    /* Internal */

    @Query("DELETE FROM call_logs WHERE id NOT IN " +
            "(SELECT id FROM call_logs ORDER BY timestamp DESC LIMIT ${AppConstants.CALL_LOG_MAX_ENTRIES})")
    protected abstract fun deleteOldEntries()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract fun insert(entry: CallLogRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract fun insert(entries: List<CallLogRecord>)
}
