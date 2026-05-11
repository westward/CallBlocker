package ua.cv.westward.blocker.model.stats;

import androidx.annotation.NonNull;

import java.util.Collections;
import java.util.List;

import ua.cv.westward.blocker.model.StatsPeriod;
import ua.cv.westward.blocker.model.TopOffender;

/**
 * Immutable snapshot of stats for a given period, handed to the Stats UI.
 */
public class StatsData {

    public final StatsPeriod period;
    public final int                blockedTotal;
    public final int                passedTotal;
    public final int                blockedSms;
    public final int                blockedCalls;
    public final int                passedSms;
    public final int                passedCalls;
    public final int                blacklistSize;
    public final List<BarChartEntry> chartEntries;
    public final List<TopOffender>  topOffenders;

    public StatsData( StatsPeriod period,
                      int blockedTotal, int passedTotal,
                      int blockedSms,   int blockedCalls,
                      int passedSms,    int passedCalls,
                      int blacklistSize,
                      List<BarChartEntry> chartEntries,
                      List<TopOffender>  topOffenders ) {
        this.period        = period;
        this.blockedTotal  = blockedTotal;
        this.passedTotal   = passedTotal;
        this.blockedSms    = blockedSms;
        this.blockedCalls  = blockedCalls;
        this.passedSms     = passedSms;
        this.passedCalls   = passedCalls;
        this.blacklistSize = blacklistSize;
        this.chartEntries  = Collections.unmodifiableList( chartEntries );
        this.topOffenders  = Collections.unmodifiableList( topOffenders );
    }

    /** Block rate as a percentage 0–100, or 0 when no events are recorded. */
    public int blockRatePercent() {
        int total = blockedTotal + passedTotal;
        return total == 0 ? 0 : Math.round( blockedTotal * 100f / total );
    }

    @NonNull
    public static StatsData empty( StatsPeriod period ) {
        return new StatsData( period, 0, 0, 0, 0, 0, 0, 0,
                              Collections.emptyList(), Collections.emptyList() );
    }
}

