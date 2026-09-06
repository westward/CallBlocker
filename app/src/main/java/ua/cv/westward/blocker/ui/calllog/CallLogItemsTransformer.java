package ua.cv.westward.blocker.ui.calllog;

import android.content.Context;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.utils.ContactInfo;
import ua.cv.westward.blocker.utils.ContactsUtils;
import ua.cv.westward.blocker.utils.TimeRanges;
import ua.cv.westward.blocker.utils.TimeSection;

/**
 * Helper class to transform a flat list of {@link CallLogEntity} items into a list
 * of {@link CallDisplayItem} with section headers.
 * <p>
 * Calls are bucketed into 6 fixed time sections (Today, Yesterday, This Month,
 * Last Month, This Year, Older), mirroring the approach used by {@code SmsItemsTransformer}.
 * The input list is expected to be sorted by timestamp descending (most recent first).
 */
public class CallLogItemsTransformer {

    private final Context context;
    // Section header titles, indexed by TimeSection.ordinal()
    private final String[] sectionTitles;

    public CallLogItemsTransformer( @NonNull Context context ) {
        this.context = context;
        // Indexed by TimeSection.ordinal() — keep in the enum's declaration order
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

        final TimeRanges.Boundaries bounds = new TimeRanges.Boundaries( System.currentTimeMillis() );

        final List<CallDisplayItem> result = new ArrayList<>();
        final List<CallGroup> accumulator = new ArrayList<>();
        TimeSection section = null;

        for( CallLogEntity item : calls ) {
            final TimeSection itemSection = TimeRanges.sectionOf( bounds, item.timestamp );
            if( section == null )
                section = itemSection;                              // First item, just start accumulating
            if( itemSection != section ) {                          // New section
                appendGroupSection( result, section, accumulator );
                accumulator.clear();
                section = itemSection;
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
        appendGroupSection( result, section, accumulator );          // Append the last accumulated section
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
                                     @NonNull TimeSection section,
                                     @NonNull List<CallGroup> items ) {
        final int size = items.size();
        result.add( new CallDisplayItem.Header( sectionTitles[section.ordinal()] ));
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

}

