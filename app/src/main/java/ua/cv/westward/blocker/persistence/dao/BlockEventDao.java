package ua.cv.westward.blocker.persistence.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

import ua.cv.westward.blocker.model.entity.BlockEventEntity;
import ua.cv.westward.blocker.model.stats.BucketRow;
import ua.cv.westward.blocker.model.stats.TopOffenderRow;

/**
 * DAO for the block_events table.
 * All queries return synchronous results — callers must run them on an IO thread.
 * <p>
 * Created by Vladimir Kuts on 11.05.2026.
 */
@Dao
public interface BlockEventDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert( BlockEventEntity event );

    // ---- Hero numbers ----

    @Query( "SELECT COUNT(*) FROM block_events " +
            "WHERE timestamp >= :from AND timestamp < :to AND wasBlocked = 1" )
    int countBlocked( long from, long to );

    @Query( "SELECT COUNT(*) FROM block_events " +
            "WHERE timestamp >= :from AND timestamp < :to AND wasBlocked = 0" )
    int countPassed( long from, long to );

    @Query( "SELECT COUNT(*) FROM block_events " +
            "WHERE timestamp >= :from AND timestamp < :to AND wasBlocked = 1 AND eventType = :type" )
    int countBlockedByType( long from, long to, int type );

    @Query( "SELECT COUNT(*) FROM block_events " +
            "WHERE timestamp >= :from AND timestamp < :to AND wasBlocked = 0 AND eventType = :type" )
    int countPassedByType( long from, long to, int type );

    // ---- Chart — hourly buckets (TODAY) ----

    @Query( "SELECT (timestamp / 3600000) AS bucket, " +
            "SUM(CASE WHEN wasBlocked=1 THEN 1 ELSE 0 END) AS blocked, " +
            "SUM(CASE WHEN wasBlocked=0 THEN 1 ELSE 0 END) AS passed " +
            "FROM block_events WHERE timestamp >= :from AND timestamp < :to " +
            "GROUP BY bucket ORDER BY bucket" )
    List<BucketRow> getHourlyBuckets( long from, long to );

    // ---- Chart — daily buckets (WEEK / MONTH) ----

    @Query( "SELECT (timestamp / 86400000) AS bucket, " +
            "SUM(CASE WHEN wasBlocked=1 THEN 1 ELSE 0 END) AS blocked, " +
            "SUM(CASE WHEN wasBlocked=0 THEN 1 ELSE 0 END) AS passed " +
            "FROM block_events WHERE timestamp >= :from AND timestamp < :to " +
            "GROUP BY bucket ORDER BY bucket" )
    List<BucketRow> getDailyBuckets( long from, long to );

    // ---- Chart — monthly buckets (ALL TIME) ----
    // bucket value = year * 12 + (month - 1), using 1-based month from strftime

    @Query( "SELECT " +
            "  (CAST(strftime('%Y', datetime(timestamp/1000,'unixepoch')) AS INTEGER) * 12 " +
            "   + CAST(strftime('%m', datetime(timestamp/1000,'unixepoch')) AS INTEGER) - 1) AS bucket, " +
            "SUM(CASE WHEN wasBlocked=1 THEN 1 ELSE 0 END) AS blocked, " +
            "SUM(CASE WHEN wasBlocked=0 THEN 1 ELSE 0 END) AS passed " +
            "FROM block_events WHERE timestamp >= :from AND timestamp < :to " +
            "GROUP BY bucket ORDER BY bucket" )
    List<BucketRow> getMonthlyBuckets( long from, long to );

    // ---- Top offenders ----

    @Query( "SELECT phoneNumber, COUNT(*) AS blockedCount " +
            "FROM block_events WHERE timestamp >= :from AND timestamp < :to AND wasBlocked = 1 " +
            "GROUP BY phoneNumber ORDER BY blockedCount DESC LIMIT :limit" )
    List<TopOffenderRow> getTopOffenders( long from, long to, int limit );
}

