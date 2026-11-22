package ua.cv.westward.blocker.persistence.repository;

import android.content.Context;

import androidx.annotation.NonNull;

import org.apache.commons.lang3.StringUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;
import io.reactivex.Completable;
import io.reactivex.Single;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.entity.BlockEventEntity;
import ua.cv.westward.blocker.model.entity.RuleEntity;
import ua.cv.westward.blocker.model.stats.BarChartEntry;
import ua.cv.westward.blocker.model.stats.BucketRow;
import ua.cv.westward.blocker.model.stats.StatsData;
import ua.cv.westward.blocker.model.stats.StatsPeriod;
import ua.cv.westward.blocker.model.stats.TopOffender;
import ua.cv.westward.blocker.model.stats.TopOffenderRow;
import ua.cv.westward.blocker.persistence.dao.BlockEventDao;
import ua.cv.westward.blocker.persistence.dao.RuleDao;
import ua.cv.westward.blocker.utils.ContactsUtils;

/**
 * Repository for stats-related data.
 * Reads from block_events (which survives SMS/call deletions) and blacklist.
 * <p>
 * Created by Vladimir Kuts on 11.05.2026.
 */
@Singleton
public class StatsRepository {

    private static final int TOP_OFFENDERS_LIMIT = 5;

    private final Context context;
    private final BlockEventDao blockEventDao;
    private final RuleDao       ruleDao;

    @Inject
    public StatsRepository( @ApplicationContext Context context, BlockEventDao blockEventDao, RuleDao ruleDao ) {
        this.context = context;
        this.blockEventDao = blockEventDao;
        this.ruleDao       = ruleDao;
    }

    // ---- Recording events ----

    public Completable recordSmsEvent( String phoneNumber, boolean wasBlocked ) {
        return Completable.fromAction( () -> blockEventDao.insert(
            new BlockEventEntity.Builder()
                .phoneNumber( phoneNumber )
                .eventType( BlockEventEntity.TYPE_SMS )
                .wasBlocked( wasBlocked )
                .build() ));
    }

    public Completable recordCallEvent( String phoneNumber, boolean wasBlocked ) {
        return Completable.fromAction( () -> blockEventDao.insert(
            new BlockEventEntity.Builder()
                .phoneNumber( phoneNumber )
                .eventType( BlockEventEntity.TYPE_CALL )
                .wasBlocked( wasBlocked )
                .build() ));
    }

    // ---- Loading stats ----

    public Single<StatsData> loadStats( StatsPeriod period ) {
        return Single.fromCallable( () -> buildStatsData( period ) );
    }

    // ---- Internal ----

    @NonNull
    private List<TopOffender> buildTopOffenders( @NonNull List<TopOffenderRow> rows ) {
        final List<TopOffender> result = new ArrayList<>(rows.size());
        for( TopOffenderRow row: rows ) {
            final String number = row.getPhoneNumber();
            final int count = row.getBlockedCount();
            if( StringUtils.isBlank( number )) {
                result.add( new TopOffender( null, context.getString( R.string.stats_hidden_number), count ));
            } else {
                result.add( new TopOffender( number, ContactsUtils.getDisplayName( context, number), count ));
            }
        }
        return result;
    }

    @NonNull
    private StatsData buildStatsData( StatsPeriod period ) {
        final long[] range = periodRange( period );
        final long from = range[0];
        final long to   = range[1];

        final int blockedTotal  = blockEventDao.countBlocked( from, to );
        final int passedTotal   = blockEventDao.countPassed( from, to );
        final int blockedSms    = blockEventDao.countBlockedByType( from, to, BlockEventEntity.TYPE_SMS );
        final int blockedCalls  = blockEventDao.countBlockedByType( from, to, BlockEventEntity.TYPE_CALL );
        final int passedSms     = blockEventDao.countPassedByType( from, to, BlockEventEntity.TYPE_SMS );
        final int passedCalls   = blockEventDao.countPassedByType( from, to, BlockEventEntity.TYPE_CALL );
        final int blacklistSize = ruleDao.countByType( RuleEntity.TYPE_BLACKLIST );

        final List<BucketRow> buckets = fetchBuckets( period, from, to );
        final List<TopOffenderRow> offenders = blockEventDao.getTopOffenders( from, to, TOP_OFFENDERS_LIMIT );

        return new StatsData( period,
                              blockedTotal, passedTotal,
                              blockedSms, blockedCalls,
                              passedSms, passedCalls,
                              blacklistSize,
                              buildChartEntries( period, buckets ),
                              buildTopOffenders( offenders ));
    }

    /** Returns [fromMillis, toMillis) for the given period. */
    @NonNull
    private static long[] periodRange( @NonNull StatsPeriod period ) {
        final Calendar cal = Calendar.getInstance();
        final long now = cal.getTimeInMillis();

        switch( period ) {
            case TODAY: {
                cal.set( Calendar.HOUR_OF_DAY, 0 );
                cal.set( Calendar.MINUTE, 0 );
                cal.set( Calendar.SECOND, 0 );
                cal.set( Calendar.MILLISECOND, 0 );
                return new long[]{ cal.getTimeInMillis(), now + 1 };
            }
            case WEEK: {
                cal.add( Calendar.DAY_OF_YEAR, -6 );
                cal.set( Calendar.HOUR_OF_DAY, 0 );
                cal.set( Calendar.MINUTE, 0 );
                cal.set( Calendar.SECOND, 0 );
                cal.set( Calendar.MILLISECOND, 0 );
                return new long[]{ cal.getTimeInMillis(), now + 1 };
            }
            case MONTH: {
                cal.add( Calendar.DAY_OF_YEAR, -29 );
                cal.set( Calendar.HOUR_OF_DAY, 0 );
                cal.set( Calendar.MINUTE, 0 );
                cal.set( Calendar.SECOND, 0 );
                cal.set( Calendar.MILLISECOND, 0 );
                return new long[]{ cal.getTimeInMillis(), now + 1 };
            }
            case ALL:
            default:
                return new long[]{ 0L, Long.MAX_VALUE };
        }
    }

    private List<BucketRow> fetchBuckets( @NonNull StatsPeriod period, long from, long to ) {
        switch( period ) {
            case TODAY:  return blockEventDao.getHourlyBuckets( from, to );
            case WEEK:
            case MONTH:  return blockEventDao.getDailyBuckets( from, to );
            case ALL:
            default:     return blockEventDao.getMonthlyBuckets( from, to );
        }
    }

    @NonNull
    private List<BarChartEntry> buildChartEntries( @NonNull StatsPeriod period, @NonNull List<BucketRow> buckets ) {
        final List<BarChartEntry> result = new ArrayList<>( buckets.size() );
        for( BucketRow row : buckets ) {
            result.add( new BarChartEntry( bucketLabel( period, row.bucket ), row.blocked, row.passed ));
        }
        return result;
    }

    /** Converts a raw bucket key to a human-readable chart label. */
    @NonNull
    private static String bucketLabel( @NonNull StatsPeriod period, long bucket ) {
        switch( period ) {
            case TODAY: {
                // bucket = hours since epoch
                final long ms = bucket * 3_600_000L;
                return new SimpleDateFormat( "HH:00", Locale.getDefault() )
                    .format( new Date( ms ) );
            }
            case WEEK: {
                // bucket = days since epoch
                final long ms = bucket * 86_400_000L;
                return new SimpleDateFormat( "EEE", Locale.getDefault() )
                    .format( new Date( ms ) );
            }
            case MONTH: {
                // bucket = days since epoch
                final long ms = bucket * 86_400_000L;
                return new SimpleDateFormat( "d", Locale.getDefault() )
                    .format( new Date( ms ) );
            }
            case ALL:
            default: {
                // bucket = year * 12 + (month - 1)
                final int year  = (int) (bucket / 12);
                final int month = (int) (bucket % 12);   // 0-based
                final Calendar cal = Calendar.getInstance();
                cal.set( Calendar.YEAR, year );
                cal.set( Calendar.MONTH, month );
                return new SimpleDateFormat( "MMM", Locale.getDefault() ).format( cal.getTime() );
            }
        }
    }
}

