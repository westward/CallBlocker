package ua.cv.westward.blocker.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Tests for {@link TimeRanges}. The default time zone is pinned so the boundaries
 * are reproducible regardless of where the build runs.
 */
public class TimeRangesTest {

    private TimeZone originalZone;

    @Before
    public void setUp() {
        originalZone = TimeZone.getDefault();
        TimeZone.setDefault( TimeZone.getTimeZone( "Europe/Kyiv" ));
    }

    @After
    public void tearDown() {
        TimeZone.setDefault( originalZone );
    }

    /* ---- Helpers ---- */

    private static long at( int year, int month, int day, int hour, int minute ) {
        final Calendar c = Calendar.getInstance();
        c.clear();
        c.set( year, month, day, hour, minute, 0 );
        return c.getTimeInMillis();
    }

    private static void assertIsMidnightOf( int year, int month, int day, long actual ) {
        final Calendar c = Calendar.getInstance();
        c.setTimeInMillis( actual );
        assertEquals( "year",   year,  c.get( Calendar.YEAR ));
        assertEquals( "month",  month, c.get( Calendar.MONTH ));
        assertEquals( "day",    day,   c.get( Calendar.DAY_OF_MONTH ));
        assertEquals( "hour",   0,     c.get( Calendar.HOUR_OF_DAY ));
        assertEquals( "minute", 0,     c.get( Calendar.MINUTE ));
        assertEquals( "second", 0,     c.get( Calendar.SECOND ));
        assertEquals( "millis", 0,     c.get( Calendar.MILLISECOND ));
    }

    /* ---- Boundaries ---- */

    @Test
    public void startOfDayZeroesTheClock() {
        assertIsMidnightOf( 2026, Calendar.SEPTEMBER, 6,
            TimeRanges.startOfDay( at( 2026, Calendar.SEPTEMBER, 6, 18, 20 )));
    }

    @Test
    public void startOfMonthGoesToTheFirstDay() {
        assertIsMidnightOf( 2026, Calendar.SEPTEMBER, 1,
            TimeRanges.startOfMonth( at( 2026, Calendar.SEPTEMBER, 6, 18, 20 )));
    }

    @Test
    public void startOfYearGoesToJanuaryFirst() {
        assertIsMidnightOf( 2026, Calendar.JANUARY, 1,
            TimeRanges.startOfYear( at( 2026, Calendar.SEPTEMBER, 6, 18, 20 )));
    }

    @Test
    public void startOfYesterdayCrossesAMonthBoundary() {
        assertIsMidnightOf( 2026, Calendar.FEBRUARY, 28,
            TimeRanges.startOfYesterday( at( 2026, Calendar.MARCH, 1, 0, 30 )));
    }

    @Test
    public void startOfYesterdayCrossesAYearBoundary() {
        assertIsMidnightOf( 2025, Calendar.DECEMBER, 31,
            TimeRanges.startOfYesterday( at( 2026, Calendar.JANUARY, 1, 5, 0 )));
    }

    /* ---- Previous month: the rollover cases ---- */

    @Test
    public void startOfPrevMonthFromJanuaryIsDecemberOfThePreviousYear() {
        assertIsMidnightOf( 2025, Calendar.DECEMBER, 1,
            TimeRanges.startOfPrevMonth( at( 2026, Calendar.JANUARY, 15, 13, 45 )));
    }

    @Test
    public void startOfPrevMonthFromA31DayMonthDoesNotOverflow() {
        assertIsMidnightOf( 2026, Calendar.APRIL, 1,
            TimeRanges.startOfPrevMonth( at( 2026, Calendar.MAY, 31, 23, 59 )));
    }

    @Test
    public void startOfPrevMonthFromMarchLandsOnFebruaryFirst() {
        assertIsMidnightOf( 2026, Calendar.FEBRUARY, 1,
            TimeRanges.startOfPrevMonth( at( 2026, Calendar.MARCH, 31, 9, 0 )));
        assertIsMidnightOf( 2028, Calendar.FEBRUARY, 1,
            TimeRanges.startOfPrevMonth( at( 2028, Calendar.MARCH, 31, 9, 0 )));
    }

    /* ---- Section bucketing ---- */

    @Test
    public void bucketsEachSectionInAnOrdinaryMonth() {
        final long now = at( 2026, Calendar.SEPTEMBER, 6, 12, 0 );
        final TimeRanges.Boundaries b = new TimeRanges.Boundaries( now );

        assertEquals( TimeSection.TODAY,      TimeRanges.sectionOf( b, at( 2026, Calendar.SEPTEMBER, 6, 0, 1 )));
        assertEquals( TimeSection.YESTERDAY,  TimeRanges.sectionOf( b, at( 2026, Calendar.SEPTEMBER, 5, 23, 59 )));
        assertEquals( TimeSection.THIS_MONTH, TimeRanges.sectionOf( b, at( 2026, Calendar.SEPTEMBER, 1, 0, 0 )));
        assertEquals( TimeSection.PREV_MONTH, TimeRanges.sectionOf( b, at( 2026, Calendar.AUGUST, 15, 0, 0 )));
        assertEquals( TimeSection.THIS_YEAR,  TimeRanges.sectionOf( b, at( 2026, Calendar.JANUARY, 1, 0, 0 )));
        assertEquals( TimeSection.OLDER,      TimeRanges.sectionOf( b, at( 2025, Calendar.DECEMBER, 31, 23, 59 )));
    }

    @Test
    public void bucketsCorrectlyOnJanuaryFirst() {
        final long now = at( 2026, Calendar.JANUARY, 1, 10, 0 );
        final TimeRanges.Boundaries b = new TimeRanges.Boundaries( now );

        assertEquals( TimeSection.TODAY,      TimeRanges.sectionOf( b, at( 2026, Calendar.JANUARY, 1, 0, 0 )));
        assertEquals( TimeSection.YESTERDAY,  TimeRanges.sectionOf( b, at( 2025, Calendar.DECEMBER, 31, 22, 0 )));
        assertEquals( TimeSection.PREV_MONTH, TimeRanges.sectionOf( b, at( 2025, Calendar.DECEMBER, 15, 0, 0 )));
        assertEquals( TimeSection.OLDER,      TimeRanges.sectionOf( b, at( 2025, Calendar.NOVEMBER, 20, 0, 0 )));
    }

    @Test
    public void treatsFutureTimestampsAsToday() {
        final long now = at( 2026, Calendar.SEPTEMBER, 6, 12, 0 );
        final TimeRanges.Boundaries b = new TimeRanges.Boundaries( now );
        assertEquals( TimeSection.TODAY, TimeRanges.sectionOf( b, at( 2026, Calendar.SEPTEMBER, 7, 0, 0 )));
    }

    @Test
    public void boundariesDescendInCascadeOrderWithinAMonth() {
        final TimeRanges.Boundaries b = new TimeRanges.Boundaries( at( 2026, Calendar.SEPTEMBER, 6, 12, 0 ));
        assertTrue( b.startOfToday > b.startOfYesterday );
        assertTrue( b.startOfYesterday > b.startOfThisMonth );
        assertTrue( b.startOfThisMonth > b.startOfPrevMonth );
        assertTrue( b.startOfPrevMonth > b.startOfThisYear );
    }
}
