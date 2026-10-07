package ua.cv.westward.blocker.ui.calllog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Tests for {@link DeleteRange} cutoffs.
 * <p>
 * The interesting property is that the three ranges are NOT always nested. From March
 * to December "older than previous month" reaches back less far than "older than this
 * year"; in January the two swap, and in February they coincide. The dialog copes by
 * sorting on cutoff and dropping duplicates — see {@code CallLogViewModel}.
 */
public class DeleteRangeTest {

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

    private static long at( int year, int month, int day, int hour, int minute ) {
        final Calendar c = Calendar.getInstance();
        c.clear();
        c.set( year, month, day, hour, minute, 0 );
        return c.getTimeInMillis();
    }

    private static void assertIsMidnightOf( int year, int month, int day, long actual ) {
        final Calendar c = Calendar.getInstance();
        c.setTimeInMillis( actual );
        assertEquals( "year",  year,  c.get( Calendar.YEAR ));
        assertEquals( "month", month, c.get( Calendar.MONTH ));
        assertEquals( "day",   day,   c.get( Calendar.DAY_OF_MONTH ));
        assertEquals( "hour",  0,     c.get( Calendar.HOUR_OF_DAY ));
    }

    @Test
    public void allCoversEverythingRegardlessOfNow() {
        assertEquals( Long.MAX_VALUE, DeleteRange.ALL.cutoff( at( 2026, Calendar.SEPTEMBER, 6, 12, 0 )));
        assertEquals( Long.MAX_VALUE, DeleteRange.ALL.cutoff( 0L ));
    }

    @Test
    public void beforePrevMonthCutsAtTheFirstOfThePreviousMonth() {
        assertIsMidnightOf( 2026, Calendar.AUGUST, 1,
            DeleteRange.BEFORE_PREV_MONTH.cutoff( at( 2026, Calendar.SEPTEMBER, 6, 12, 0 )));
    }

    @Test
    public void beforeThisYearCutsAtJanuaryFirst() {
        assertIsMidnightOf( 2026, Calendar.JANUARY, 1,
            DeleteRange.BEFORE_THIS_YEAR.cutoff( at( 2026, Calendar.SEPTEMBER, 6, 12, 0 )));
    }

    @Test
    public void rangesAreNestedInAnOrdinaryMonth() {
        final long now = at( 2026, Calendar.SEPTEMBER, 6, 12, 0 );
        assertTrue( DeleteRange.BEFORE_THIS_YEAR.cutoff( now ) < DeleteRange.BEFORE_PREV_MONTH.cutoff( now ));
        assertTrue( DeleteRange.BEFORE_PREV_MONTH.cutoff( now ) < DeleteRange.ALL.cutoff( now ));
    }

    @Test
    public void rangesInvertInJanuary() {
        final long now = at( 2026, Calendar.JANUARY, 15, 12, 0 );
        assertIsMidnightOf( 2025, Calendar.DECEMBER, 1, DeleteRange.BEFORE_PREV_MONTH.cutoff( now ));
        assertIsMidnightOf( 2026, Calendar.JANUARY, 1,  DeleteRange.BEFORE_THIS_YEAR.cutoff( now ));
        assertTrue( DeleteRange.BEFORE_PREV_MONTH.cutoff( now ) < DeleteRange.BEFORE_THIS_YEAR.cutoff( now ));
    }

    @Test
    public void rangesCoincideInFebruary() {
        final long now = at( 2026, Calendar.FEBRUARY, 10, 12, 0 );
        assertEquals( DeleteRange.BEFORE_THIS_YEAR.cutoff( now ), DeleteRange.BEFORE_PREV_MONTH.cutoff( now ));
    }
}
