package ua.cv.westward.blocker.model.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Tests for {@link ListFilter} and {@link ListFilters}. Pure JUnit — neither class has
 * Android imports, which is what makes them testable in this project.
 */
public class ListFiltersTest {

    private static final boolean BLOCKED_CALL = true;
    private static final boolean ALLOWED_CALL = false;

    /* ---- Calls ---- */

    @Test
    public void blockedFilter_keepsOnlyBlockedCalls() {
        assertTrue( ListFilters.matchesCall( BLOCKED_CALL, ListFilter.BLOCKED ));
        assertFalse( ListFilters.matchesCall( ALLOWED_CALL, ListFilter.BLOCKED ));
    }

    @Test
    public void allowedFilter_keepsOnlyAllowedCalls() {
        assertTrue( ListFilters.matchesCall( ALLOWED_CALL, ListFilter.ALLOWED ));
        assertFalse( ListFilters.matchesCall( BLOCKED_CALL, ListFilter.ALLOWED ));
    }

    @Test
    public void allFilter_keepsEveryCall() {
        assertTrue( ListFilters.matchesCall( BLOCKED_CALL, ListFilter.ALL ));
        assertTrue( ListFilters.matchesCall( ALLOWED_CALL, ListFilter.ALL ));
    }

    /* ---- Senders ---- */

    @Test
    public void senderWithOnlyBlockedMessages_matchesBlockedNotAllowed() {
        // 4 messages, all 4 blocked
        assertTrue( ListFilters.matchesSender( 4, 4, ListFilter.BLOCKED ));
        assertFalse( ListFilters.matchesSender( 4, 4, ListFilter.ALLOWED ));
        assertTrue( ListFilters.matchesSender( 4, 4, ListFilter.ALL ));
    }

    @Test
    public void senderWithOnlyAllowedMessages_matchesAllowedNotBlocked() {
        // 4 messages, none blocked
        assertTrue( ListFilters.matchesSender( 4, 0, ListFilter.ALLOWED ));
        assertFalse( ListFilters.matchesSender( 4, 0, ListFilter.BLOCKED ));
        assertTrue( ListFilters.matchesSender( 4, 0, ListFilter.ALL ));
    }

    @Test
    public void mixedSender_matchesBothAllowedAndBlocked() {
        // The defining case: 7 messages, 2 blocked and 5 allowed.
        // Such a sender appears under BOTH tabs, by design.
        assertTrue( ListFilters.matchesSender( 7, 2, ListFilter.BLOCKED ));
        assertTrue( ListFilters.matchesSender( 7, 2, ListFilter.ALLOWED ));
        assertTrue( ListFilters.matchesSender( 7, 2, ListFilter.ALL ));
    }

    /* ---- Parsing a stored setting ---- */

    @Test
    public void storedNameRoundTrips() {
        for( ListFilter filter : ListFilter.values() ) {
            assertEquals( filter, ListFilter.fromName( filter.name() ));
        }
    }

    @Test
    public void unparseableStoredName_fallsBackToAll() {
        assertEquals( ListFilter.ALL, ListFilter.fromName( null ));
        assertEquals( ListFilter.ALL, ListFilter.fromName( "" ));
        assertEquals( ListFilter.ALL, ListFilter.fromName( "SOMETHING_ELSE" ));
        assertEquals( ListFilter.ALL, ListFilter.fromName( "blocked" ));   // case-sensitive
    }
}
