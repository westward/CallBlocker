package ua.cv.westward.blocker.ui.sms.list;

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
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.ui.sms.SmsDisplayItem;
import ua.cv.westward.blocker.utils.ContactInfo;
import ua.cv.westward.blocker.utils.ContactsUtils;

/**
 * Helper class to transform a flat list of Sms items into a list
 * of SmsDisplayItem with section headers.
 */
public class SmsItemsTransformer {

    private class ResultList {
        private final List<SmsDisplayItem> list;

        public ResultList( int capacity ) {
            this.list = new ArrayList<>( capacity + 6 ); // Extra space for headers
        }

        /**
         * Appends a section header and its items to the result list.
         * The items are annotated with their segmented position (first/middle/last/single) for proper Material 3 styling.
         */
        public void appendGroupSection( int index, @NonNull List<SmsEntity> items ) {
            final int size = items.size();
            list.add( new SmsDisplayItem.Header( sectionTitles[index] ) );
            for( int i = 0; i < size; i++ ) {
                final SmsEntity entity = items.get( i );
                final ContactInfo info = ContactsUtils.getContactInfo( context, entity.sender );
                list.add( new SmsDisplayItem.Sms( entity, info, getSegmentedPosition( i, size )));
            }
        }

        @NonNull
        public List<SmsDisplayItem> getList() {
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
    private static final int SECTION_LAST_MONTH = 3;
    private static final int SECTION_THIS_YEAR  = 4;
    private static final int SECTION_OLDER      = 5;

    private final Context context;
    // Section header titles, in the index order of the sections defined above
    private final String[] sectionTitles;

    public SmsItemsTransformer( @NonNull Context context ) {
        this.context = context;
        sectionTitles = new String[] {
            context.getString( R.string.list_section_today ),
            context.getString( R.string.list_section_yesterday ),
            context.getString( R.string.list_section_this_month ),
            context.getString( R.string.list_section_last_month ),
            context.getString( R.string.list_section_this_year ),
            context.getString( R.string.list_section_older ),
        };
    }

    /**
     * Transforms a flat list of SmsEntity items into a list of SmsDisplayItem with section headers.
     * The input list is expected to be sorted by timestamp descending (most recent first).
     */
    @NonNull
    public List<SmsDisplayItem> fromSmsList( @NonNull List<SmsEntity> messages ) {
        if( messages.isEmpty() ) return Collections.emptyList();

        final Calendar now = Calendar.getInstance();
        final Calendar yesterday = (Calendar) now.clone();
        yesterday.add( Calendar.DAY_OF_YEAR, -1 );

        final ResultList result = new ResultList( messages.size() );
        final List<SmsEntity> accumulator = new ArrayList<>();
        int sectionIndex = -1;

        for( SmsEntity item : messages ) {
            final int section = getSectionIndex( now, yesterday, item.timestamp );
            if( sectionIndex == -1 )
                sectionIndex = section;                             // First item, just start accumulating
            if( section != sectionIndex ) {                         // New section
                result.appendGroupSection( sectionIndex, accumulator );  // Append the previous section to the result
                accumulator.clear();
                sectionIndex = section;
            }
            accumulator.add( item );
        }
        result.appendGroupSection( sectionIndex, accumulator );          // Append the last accumulated section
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
        // Optimized: Calculate last month and year without allocating a new Calendar
        int lastMonth = now.get( Calendar.MONTH ) - 1;
        int lastMonthYear = nowYear;
        // If current month is January (0), lastMonth becomes DECEMBER (11) and year decreases
        if( lastMonth < 0 ) {
            lastMonth = Calendar.DECEMBER;
            lastMonthYear--;
        }
        //noinspection MagicConstant
        if( tsYear == lastMonthYear && ts.get( Calendar.MONTH ) == lastMonth ) {
            return SECTION_LAST_MONTH;
        }
        if( tsYear == nowYear ) {
            return SECTION_THIS_YEAR;
        }
        return SECTION_OLDER;
    }
}
