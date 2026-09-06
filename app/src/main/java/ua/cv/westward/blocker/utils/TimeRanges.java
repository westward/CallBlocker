package ua.cv.westward.blocker.utils;

import androidx.annotation.NonNull;

import java.util.Calendar;

/**
 * Calendar boundary math shared by the call log's section headers and its
 * delete-by-range cutoffs. Keeping both on the same boundaries is the point of
 * this class: if they were computed separately they would eventually disagree,
 * and the delete dialog would misreport what it removes.
 * <p>
 * Every method takes {@code now} as a parameter and never reads the clock itself,
 * which is what makes the December-to-January rollover testable.
 * <p>
 * Boundaries are derived by zeroing {@link Calendar} time fields rather than by
 * arithmetic on raw milliseconds, so daylight-saving shifts and variable month
 * lengths are handled by the calendar implementation.
 */
public final class TimeRanges {

    private TimeRanges() {
        // no-op
    }

    /** Midnight at the start of the day containing {@code now}. */
    public static long startOfDay( long now ) {
        final Calendar c = calendarAtMidnight( now );
        return c.getTimeInMillis();
    }

    /** Midnight at the start of the day before the one containing {@code now}. */
    public static long startOfYesterday( long now ) {
        final Calendar c = calendarAtMidnight( now );
        c.add( Calendar.DAY_OF_YEAR, -1 );
        return c.getTimeInMillis();
    }

    /** Midnight on the first day of the month containing {@code now}. */
    public static long startOfMonth( long now ) {
        final Calendar c = calendarAtMidnight( now );
        c.set( Calendar.DAY_OF_MONTH, 1 );
        return c.getTimeInMillis();
    }

    /**
     * Midnight on the first day of the month before the one containing {@code now}.
     * The day is pinned to the 1st before the month is decremented, so a 31st never
     * overflows into the following month.
     */
    public static long startOfPrevMonth( long now ) {
        final Calendar c = calendarAtMidnight( now );
        c.set( Calendar.DAY_OF_MONTH, 1 );
        c.add( Calendar.MONTH, -1 );
        return c.getTimeInMillis();
    }

    /** Midnight on January 1st of the year containing {@code now}. */
    public static long startOfYear( long now ) {
        final Calendar c = calendarAtMidnight( now );
        c.set( Calendar.DAY_OF_YEAR, 1 );
        return c.getTimeInMillis();
    }

    /**
     * Returns the section a timestamp belongs to, relative to precomputed boundaries.
     * Timestamps in the future (clock skew, bad data) fall into {@link TimeSection#TODAY}.
     */
    @NonNull
    public static TimeSection sectionOf( @NonNull Boundaries b, long timestamp ) {
        if( timestamp >= b.startOfToday )     return TimeSection.TODAY;
        if( timestamp >= b.startOfYesterday ) return TimeSection.YESTERDAY;
        if( timestamp >= b.startOfThisMonth ) return TimeSection.THIS_MONTH;
        if( timestamp >= b.startOfPrevMonth ) return TimeSection.PREV_MONTH;
        if( timestamp >= b.startOfThisYear )  return TimeSection.THIS_YEAR;
        return TimeSection.OLDER;
    }

    /* Internal */

    @NonNull
    private static Calendar calendarAtMidnight( long millis ) {
        final Calendar c = Calendar.getInstance();
        c.setTimeInMillis( millis );
        c.set( Calendar.HOUR_OF_DAY, 0 );
        c.set( Calendar.MINUTE, 0 );
        c.set( Calendar.SECOND, 0 );
        c.set( Calendar.MILLISECOND, 0 );
        return c;
    }

    /**
     * All five boundaries for a single moment, computed once so a list pass does not
     * re-derive them per item.
     */
    public static final class Boundaries {

        public final long startOfToday;
        public final long startOfYesterday;
        public final long startOfThisMonth;
        public final long startOfPrevMonth;
        public final long startOfThisYear;

        public Boundaries( long now ) {
            startOfToday     = startOfDay( now );
            startOfYesterday = TimeRanges.startOfYesterday( now );
            startOfThisMonth = startOfMonth( now );
            startOfPrevMonth = TimeRanges.startOfPrevMonth( now );
            startOfThisYear  = startOfYear( now );
        }
    }
}
