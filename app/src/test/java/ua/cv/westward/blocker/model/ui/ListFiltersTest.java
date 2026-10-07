package ua.cv.westward.blocker.model.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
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
    public void whitelistedSender_isAllowedEvenWithBlockedHistory() {
        // The bug this replaced: UNIQA had 1 blocked message from before it was whitelisted,
        // and the purely historical predicate hid it from ALLOWED forever.
        assertTrue( ListFilters.matchesSender( true, false, 1, ListFilter.ALLOWED ));
        assertFalse( ListFilters.matchesSender( true, false, 1, ListFilter.BLOCKED ));
        assertTrue( ListFilters.matchesSender( true, false, 1, ListFilter.ALL ));
    }

    @Test
    public void blacklistedSender_isBlockedEvenWithNoBlockedMessagesYet() {
        // Just blacklisted, nothing blocked yet: the rule decides, not the history.
        assertTrue( ListFilters.matchesSender( false, true, 0, ListFilter.BLOCKED ));
        assertFalse( ListFilters.matchesSender( false, true, 0, ListFilter.ALLOWED ));
    }

    @Test
    public void whitelistBeatsBlacklist() {
        // Mirrors CallScreening.makeDecision, where a whitelist entry always allows.
        assertTrue( ListFilters.matchesSender( true, true, 5, ListFilter.ALLOWED ));
        assertFalse( ListFilters.matchesSender( true, true, 5, ListFilter.BLOCKED ));
    }

    @Test
    public void unruledSender_fallsBackToMessageHistory() {
        // No rule either way: one blocked message is enough to call the sender blocked.
        assertTrue( ListFilters.matchesSender( false, false, 1, ListFilter.BLOCKED ));
        assertFalse( ListFilters.matchesSender( false, false, 1, ListFilter.ALLOWED ));

        assertTrue( ListFilters.matchesSender( false, false, 0, ListFilter.ALLOWED ));
        assertFalse( ListFilters.matchesSender( false, false, 0, ListFilter.BLOCKED ));
    }

    @Test
    public void everySenderMatchesExactlyOneOfAllowedOrBlocked() {
        // whitelisted, blacklisted, blockedCount
        final Object[][] senders = {
            { true,  false, 0 }, { true,  false, 3 }, { true,  true,  3 },
            { false, true,  0 }, { false, true,  3 },
            { false, false, 0 }, { false, false, 1 }, { false, false, 28 },
        };
        for( Object[] sender : senders ) {
            final boolean wl = (Boolean) sender[0];
            final boolean bl = (Boolean) sender[1];
            final int blocked = (Integer) sender[2];
            final boolean allowed = ListFilters.matchesSender( wl, bl, blocked, ListFilter.ALLOWED );
            final boolean isBlocked = ListFilters.matchesSender( wl, bl, blocked, ListFilter.BLOCKED );
            assertNotEquals( "wl=" + wl + " bl=" + bl + " blocked=" + blocked, allowed, isBlocked );
            assertTrue( ListFilters.matchesSender( wl, bl, blocked, ListFilter.ALL ));
        }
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
