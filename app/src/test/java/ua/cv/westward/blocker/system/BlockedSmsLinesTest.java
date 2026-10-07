package ua.cv.westward.blocker.system;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import ua.cv.westward.blocker.model.entity.BlockedSender;

/**
 * Tests for {@link BlockedSmsLines}. Pure JUnit — the class under test has no Android imports,
 * so the contact lookup is stubbed with a plain map.
 */
public class BlockedSmsLinesTest {

    private static final int MAX = 5;

    /** Stands in for ContactsUtils.getDisplayName: known numbers map to a name, others pass through. */
    private static Function<String, String> resolver( Map<String, String> contacts ) {
        return number -> contacts.getOrDefault( number, number );
    }

    private static Function<String, String> noContacts() {
        return resolver( Collections.emptyMap() );
    }

    private static BlockedSender sender( String number, int count, long timestamp ) {
        return new BlockedSender( number, count, timestamp );
    }

    /* ---- Empty ---- */

    @Test
    public void emptyInput_hasNoLinesAndNoTotal() {
        final BlockedSmsLines result = BlockedSmsLines.build( Collections.emptyList(), noContacts(), MAX );
        assertTrue( result.lines.isEmpty() );
        assertEquals( 0, result.totalCount );
        assertEquals( "", result.collapsedText() );
    }

    /* ---- Ordering and resolution ---- */

    @Test
    public void queryOrderIsPreserved() {
        final List<BlockedSender> senders = Arrays.asList(
            sender( "+380501111111", 1, 300L ),
            sender( "+380502222222", 1, 200L ),
            sender( "+380503333333", 1, 100L ));

        final BlockedSmsLines result = BlockedSmsLines.build( senders, noContacts(), MAX );

        assertEquals( Arrays.asList( "+380501111111", "+380502222222", "+380503333333" ), result.lines );
        assertEquals( 3, result.totalCount );
    }

    @Test
    public void knownContactShowsName_unknownFallsBackToNumber() {
        final Map<String, String> contacts = new HashMap<>();
        contacts.put( "+380501111111", "Ivan Petrenko" );

        final List<BlockedSender> senders = Arrays.asList(
            sender( "+380501111111", 2, 300L ),
            sender( "+380509999999", 1, 200L ));

        final BlockedSmsLines result = BlockedSmsLines.build( senders, resolver( contacts ), MAX );

        assertEquals( Arrays.asList( "Ivan Petrenko", "+380509999999" ), result.lines );
        assertEquals( 3, result.totalCount );
        assertEquals( "Ivan Petrenko, +380509999999", result.collapsedText() );
    }

    /* ---- Null/empty resolved name ---- */

    @Test
    public void nullResolvedName_isSkippedButStillCounted() {
        final List<BlockedSender> senders = Arrays.asList(
            sender( "+380501111111", 2, 300L ),
            sender( "+380509999999", 3, 200L ));

        // The first sender resolves to null (e.g. a malformed contact row); the second is normal.
        final Function<String, String> resolver = number ->
            "+380501111111".equals( number ) ? null : number;

        final BlockedSmsLines result = BlockedSmsLines.build( senders, resolver, MAX );

        assertEquals( Collections.singletonList( "+380509999999" ), result.lines );
        assertEquals( 5, result.totalCount );   // both senders' messages are still counted
    }

    /* ---- Cap ---- */

    @Test
    public void moreSendersThanCap_yieldsExactlyMaxLines() {
        final List<BlockedSender> senders = new ArrayList<>();
        for( int i = 0; i < 7; i++ ) {
            senders.add( sender( "+38050000000" + i, 1, 100L - i ));
        }

        final BlockedSmsLines result = BlockedSmsLines.build( senders, noContacts(), MAX );

        assertEquals( MAX, result.lines.size() );
        assertEquals( "+380500000000", result.lines.get( 0 ));
        assertEquals( "+380500000004", result.lines.get( 4 ));
    }

    @Test
    public void totalCountsMessagesFromSendersBeyondTheCap() {
        final List<BlockedSender> senders = new ArrayList<>();
        for( int i = 0; i < 7; i++ ) {
            senders.add( sender( "+38050000000" + i, 2, 100L - i ));
        }

        final BlockedSmsLines result = BlockedSmsLines.build( senders, noContacts(), MAX );

        assertEquals( MAX, result.lines.size() );
        assertEquals( 14, result.totalCount );   // 7 senders x 2, not 5 x 2
    }

    /* ---- De-duplication ---- */

    @Test
    public void twoNumbersOfOneContact_collapseToOneLineButBothAreCounted() {
        final Map<String, String> contacts = new HashMap<>();
        contacts.put( "+380501111111", "Ivan Petrenko" );
        contacts.put( "+380671111111", "Ivan Petrenko" );   // same contact, second number

        final List<BlockedSender> senders = Arrays.asList(
            sender( "+380501111111", 2, 300L ),
            sender( "+380671111111", 3, 200L ));

        final BlockedSmsLines result = BlockedSmsLines.build( senders, resolver( contacts ), MAX );

        assertEquals( Collections.singletonList( "Ivan Petrenko" ), result.lines );
        assertEquals( 5, result.totalCount );
    }

    @Test
    public void deduplicationDoesNotWasteCapSlots() {
        final Map<String, String> contacts = new HashMap<>();
        contacts.put( "+380501111111", "Ivan Petrenko" );
        contacts.put( "+380671111111", "Ivan Petrenko" );

        final List<BlockedSender> senders = new ArrayList<>();
        senders.add( sender( "+380501111111", 1, 900L ));
        senders.add( sender( "+380671111111", 1, 800L ));
        for( int i = 0; i < 5; i++ ) {
            senders.add( sender( "+38050000000" + i, 1, 100L - i ));
        }

        final BlockedSmsLines result = BlockedSmsLines.build( senders, resolver( contacts ), MAX );

        // "Ivan Petrenko" occupies one slot, leaving four for the distinct numbers.
        assertEquals( MAX, result.lines.size() );
        assertEquals( "Ivan Petrenko", result.lines.get( 0 ));
        assertEquals( "+380500000003", result.lines.get( 4 ));
        assertEquals( 7, result.totalCount );
    }
}
