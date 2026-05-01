package ua.cv.westward.blocker.ui.sms;

import static com.google.android.material.listitem.ListItemLayout.POSITION_FIRST;
import static com.google.android.material.listitem.ListItemLayout.POSITION_LAST;
import static com.google.android.material.listitem.ListItemLayout.POSITION_MIDDLE;
import static com.google.android.material.listitem.ListItemLayout.POSITION_SINGLE;

import android.content.Context;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.entity.SmsGroupSummary;

/**
 * Helper class to transform a flat list of SmsGroupSummary items
 * into a list of DisplayItem with section headers.
 */
public class DisplayItemsBuilder {

    private class ResultList {
        private final List<DisplayItem> list;

        public ResultList( int capacity ) {
            this.list = new ArrayList<>( capacity + 6 ); // Extra space for headers
        }

        /**
         * Appends a section header and its items to the result list.
         * The items are annotated with their segmented position (first/middle/last/single) for proper Material 3 styling.
         */
        public void appendSection( int index, @NonNull List<SmsGroupSummary> items ) {
            final int size = items.size();
            list.add( new DisplayItem.Header( sectionTitles[index] ) );
            for( int i = 0; i < size; i++ ) {
                list.add( new DisplayItem.Sms( items.get( i ), getSegmentedPosition( i, size )));
            }
        }

        @NonNull
        public List<DisplayItem> getList() {
            return list;
        }

        /**
         * Returns the Material 3 segmented position (first/middle/last/single)
         * for an item at the given index within a section of the given total count.
         */
        private int getSegmentedPosition( int itemIndex, int totalCount ) {
            if( totalCount == 1 ) {
                return POSITION_SINGLE;
            } else if( itemIndex == 0 ) {
                return POSITION_FIRST;
            } else if( itemIndex == totalCount - 1 ) {
                return POSITION_LAST;
            } else {
                return POSITION_MIDDLE;
            }
        }
    }

    // ----------------------------------------------------------------
    //  Section indices — must match sectionTitles order below
    private static final int SECTION_TODAY      = 0;
    private static final int SECTION_YESTERDAY  = 1;
    private static final int SECTION_THIS_MONTH = 2;
    private static final int SECTION_THIS_YEAR  = 3;
    private static final int SECTION_OLDER      = 4;

    // Section header titles, in the index order of the sections defined above
    private final String[] sectionTitles;

    public DisplayItemsBuilder( @NonNull Context context ) {
        sectionTitles = new String[] {
            context.getString( R.string.sms_section_today ),
            context.getString( R.string.sms_section_yesterday ),
            context.getString( R.string.sms_section_this_month ),
            context.getString( R.string.sms_section_this_year ),
            context.getString( R.string.sms_section_older ),
        };
    }

    /**
     * Transforms a flat list of SmsGroupSummary items into a list of DisplayItem with section headers.
     * The input list is expected to be sorted by timestamp descending (most recent first).
     */
    @NonNull
    public List<DisplayItem> build( @NonNull List<SmsGroupSummary> messages ) {
        if( messages.isEmpty() ) return Collections.emptyList();

        // Snapshot of "now" used consistently across the whole transformation
        final Calendar now = Calendar.getInstance();
        final Calendar yesterday = (Calendar) now.clone();
        yesterday.add( Calendar.DAY_OF_YEAR, -1 );

        final ResultList result = new ResultList( messages.size() );
        final List<SmsGroupSummary> accumulator = new ArrayList<>();
        int sectionIndex = -1;

        for( SmsGroupSummary item : messages ) {
            final int section = getSectionIndex( now, yesterday, item.timestamp );
            if( sectionIndex == -1 )
                sectionIndex = section;                             // First item, just start accumulating
            if( section != sectionIndex ) {                         // New section
                result.appendSection( sectionIndex, accumulator );  // Append the previous section to the result
                accumulator.clear();
                sectionIndex = section;
            }
            accumulator.add( item );
        }
        result.appendSection( sectionIndex, accumulator );          // Append the last accumulated section
        return result.getList();
    }

    /**
     * Returns the section index for the given timestamp relative to 'now' and 'yesterday'.
     */
    private int getSectionIndex( @NonNull Calendar now, @NonNull Calendar yesterday, long timestamp ) {
        final Calendar ts = Calendar.getInstance();
        ts.setTimeInMillis( timestamp );

        final int tsYear = ts.get( Calendar.YEAR );
        final int nowYear = now.get( Calendar.YEAR );

        if( tsYear == nowYear
            && ts.get( Calendar.DAY_OF_YEAR ) == now.get( Calendar.DAY_OF_YEAR )) {
            return SECTION_TODAY;
        }
        if( tsYear == yesterday.get( Calendar.YEAR )
            && ts.get( Calendar.DAY_OF_YEAR ) == yesterday.get( Calendar.DAY_OF_YEAR )) {
            return SECTION_YESTERDAY;
        }
        if( tsYear == nowYear && ts.get( Calendar.MONTH ) == now.get( Calendar.MONTH )) {
            return SECTION_THIS_MONTH;
        }
        if( tsYear == nowYear ) {
            return SECTION_THIS_YEAR;
        }
        return SECTION_OLDER;
    }
}
