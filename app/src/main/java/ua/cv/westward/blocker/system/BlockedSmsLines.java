package ua.cv.westward.blocker.system;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import ua.cv.westward.blocker.model.entity.BlockedSender;

/**
 * Turns the senders of unread, blocked messages into the text of the "Blocked SMS"
 * notification: resolved display names, de-duplicated, capped, plus the total message count.
 * <p>
 * Deliberately free of Android imports — this project runs plain JVM unit tests with no
 * Robolectric and no {@code returnDefaultValues}, so anything touching an Android class here
 * would make the logic untestable.
 */
public final class BlockedSmsLines {

    /** Display names to show, in query order, at most {@code maxLines} of them. */
    public final List<String> lines;

    /** Messages from <em>every</em> sender, including those cut by the cap. */
    public final int totalCount;

    private BlockedSmsLines( List<String> lines, int totalCount ) {
        this.lines = Collections.unmodifiableList( lines );
        this.totalCount = totalCount;
    }

    /**
     * @param senders      Senders with unread, blocked messages, newest first. Order is kept.
     * @param nameResolver Maps a raw sender to its display name; returns the input when there
     *                     is no matching contact.
     * @param maxLines     Hard cap on the number of lines.
     */
    public static BlockedSmsLines build( List<BlockedSender> senders,
                                         Function<String, String> nameResolver,
                                         int maxLines ) {
        // LinkedHashSet: two numbers of one contact resolve to one name and must not take
        // two slots, but the first occurrence keeps its position.
        final Set<String> names = new LinkedHashSet<>();
        int total = 0;

        for( BlockedSender sender : senders ) {
            total += sender.count;
            final String name = nameResolver.apply( sender.sender );
            if( name == null || name.isEmpty() ) continue;
            if( names.size() < maxLines ) {
                names.add( name );
            }
        }
        return new BlockedSmsLines( new ArrayList<>( names ), total );
    }

    /** The lines joined for the collapsed notification, e.g. {@code "Ivan Petrenko, Sales-Bot"}. */
    public String collapsedText() {
        return String.join( ", ", lines );
    }
}
