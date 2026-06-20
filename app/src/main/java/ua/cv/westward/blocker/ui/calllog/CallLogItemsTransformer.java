package ua.cv.westward.blocker.ui.calllog;

import android.content.Context;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.utils.ContactInfo;
import ua.cv.westward.blocker.utils.ContactsUtils;

/**
 * Helper class to transform a flat list of {@link CallLogEntity} items into a list
 * of {@link CallDisplayItem} with section headers.
 * <p>
 * Calls are bucketed into 6 fixed time sections (Today, Yesterday, This Month,
 * Last Month, This Year, Older), mirroring the approach used by {@code SmsItemsTransformer}.
 * The input list is expected to be sorted by timestamp descending (most recent first).
 */
public class CallLogItemsTransformer {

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

    public CallLogItemsTransformer( @NonNull Context context ) {
        this.context = context;
        sectionTitles = new String[] {
            context.getString( R.string.list_section_today ),
            context.getString( R.string.list_section_yesterday ),
            context.getString( R.string.list_section_this_month ),
            context.getString( R.string.list_section_prev_month ),
            context.getString( R.string.list_section_this_year ),
            context.getString( R.string.list_section_older ),
        };
    }

    /**
     * Transforms a flat list of {@link CallLogEntity} items into a list of
     * {@link CallDisplayItem} with section headers.
     * The input list is expected to be sorted by timestamp descending (most recent first).
     */
    @NonNull
    public List<CallDisplayItem> fromCallList( @NonNull List<CallLogEntity> calls ) {
        if( calls.isEmpty() ) return Collections.emptyList();

        final Calendar now = Calendar.getInstance();
        final Calendar yesterday = (Calendar) now.clone();
        yesterday.add( Calendar.DAY_OF_YEAR, -1 );

        final List<CallDisplayItem> result = new ArrayList<>();
        final List<CallGroup> accumulator = new ArrayList<>();
        int sectionIndex = -1;

        for( CallLogEntity item : calls ) {
            final int section = getSectionIndex( now, yesterday, item.timestamp );
            if( sectionIndex == -1 )
                sectionIndex = section;                             // First item, just start accumulating
            if( section != sectionIndex ) {                         // New section
                appendGroupSection( result, sectionIndex, accumulator );
                accumulator.clear();
                sectionIndex = section;
            }

            if( !accumulator.isEmpty() ) {
                final CallGroup lastGroup = accumulator.get( accumulator.size() - 1 );
                if( Objects.equals( item.phoneNumber, lastGroup.entity.phoneNumber )) {
                    lastGroup.count++;
                    continue;
                }
            }
            accumulator.add( new CallGroup( item ));
        }
        appendGroupSection( result, sectionIndex, accumulator );    // Append the last accumulated section
        return result;
    }

    // ----------------------------------------------------------------
    //  Private helpers

    /**
     * Appends a section header and its call items to the result list.
     * Each {@link CallDisplayItem.Call} is annotated with its index and total count
     * within the section (for proper Material 3 segmented-corner styling).
     */
    private void appendGroupSection( @NonNull List<CallDisplayItem> result,
                                     int sectionIndex,
                                     @NonNull List<CallGroup> items ) {
        final int size = items.size();
        result.add( new CallDisplayItem.Header( sectionTitles[sectionIndex] ));
        for( int i = 0; i < size; i++ ) {
            final CallGroup group = items.get( i );
            final ContactInfo info = ContactsUtils.getContactInfo( context, group.entity.phoneNumber );
            result.add( new CallDisplayItem.Call( group.entity, info, i, size, group.count ));
        }
    }

    private static class CallGroup {
        final CallLogEntity entity;
        int count = 1;
        CallGroup( @NonNull CallLogEntity entity ) { this.entity = entity; }
    }

    /**
     * Returns the section index for the given timestamp relative to {@code now} and {@code yesterday}.
     */
    private int getSectionIndex( @NonNull Calendar now, @NonNull Calendar yesterday, long timestamp ) {
        final Calendar ts = Calendar.getInstance();
        ts.setTimeInMillis( timestamp );

        final int tsYear  = ts.get( Calendar.YEAR );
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
        // Calculate last month and year without allocating a new Calendar
        int lastMonth     = now.get( Calendar.MONTH ) - 1;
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

