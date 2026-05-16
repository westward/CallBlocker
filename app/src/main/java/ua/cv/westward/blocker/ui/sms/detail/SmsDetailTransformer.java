package ua.cv.westward.blocker.ui.sms.detail;

import static com.google.android.material.listitem.ListItemLayout.POSITION_SINGLE;

import android.content.Context;

import androidx.annotation.NonNull;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.ui.sms.SmsDisplayItem;
import ua.cv.westward.blocker.utils.ContactInfo;
import ua.cv.westward.blocker.utils.ContactsUtils;
import ua.cv.westward.blocker.utils.DateUtils;

/**
 * Groups SMS items by same day and within one minute, inserting headers for each group.
 * If group is today, header is "Today * HH:mm" (localized). Otherwise, header is localized date-time.
 */
public class SmsDetailTransformer {

    /* EntityWrapper */

    private static class EntityWrapper {
        final SmsEntity entity;
        final int dayOfYear;
        final int year;
        final int hourMinute;

        public EntityWrapper( @NonNull SmsEntity entity ) {
            this.entity = entity;
            Instant instant = Instant.ofEpochMilli( entity.timestamp );
            ZonedDateTime zdt = instant.atZone( ZoneId.systemDefault() );
            dayOfYear = zdt.getDayOfYear();
            year = zdt.getYear();
            // Combine hour and minute into a single int for easy comparison (e.g. 14:35 -> 1435)
            hourMinute = zdt.getHour() * 100 + zdt.getMinute();
        }
    }

    /* ResultBuilder */

    /**
     * ResultBuilder helps to build the list of SmsDisplayItem while keeping track
     * of the current group (day and hour-minute).
     */
    private class ResultBuilder {
        private final List<SmsDisplayItem> list;
        private final int todayDayOfYear;
        private final int todayYear;

        int groupDayOfYear = -1;
        int groupYear = -1;
        int groupHourMinute = -1;

        public ResultBuilder( int capacity ) {
            // Add extra 20% space for headers
            list = new ArrayList<>( (int) (capacity * 1.2 ));
            ZonedDateTime now = ZonedDateTime.now();
            // Get today's date info for header formatting
            todayYear = now.getYear();
            todayDayOfYear = now.getDayOfYear();
        }

        public void append( @NonNull SmsEntity item ) {
            final EntityWrapper wrapper = new EntityWrapper( item );
            if( groupDayOfYear != wrapper.dayOfYear || groupYear != wrapper.year || groupHourMinute != wrapper.hourMinute ) {
                // New group, add header
                list.add( new SmsDisplayItem.Header( getHeaderText( wrapper )));
                groupDayOfYear = wrapper.dayOfYear;
                groupYear = wrapper.year;
                groupHourMinute = wrapper.hourMinute;
            }
            final ContactInfo contactInfo = ContactsUtils.getContactInfo( context, item.sender );
            list.add( new SmsDisplayItem.Sms( wrapper.entity, contactInfo, POSITION_SINGLE ));
        }

        @NonNull
        public List<SmsDisplayItem> getList() {
            return list;
        }

        @NonNull
        private String getHeaderText( @NonNull EntityWrapper wrapper ) {
            if( wrapper.year == todayYear && wrapper.dayOfYear == todayDayOfYear ) {
                // Today: "Today * HH:mm" (localized)
                return String.format( todayHeader, "•", DateUtils.formatTime( wrapper.entity.timestamp ));
            } else {
                // Localized date * time
                return DateUtils.formatDateAndTime( wrapper.entity.timestamp );
            }
        }
    }

    /* SmsDetailTransformer */

    private final Context context;
    private final String todayHeader;

    public SmsDetailTransformer( @NonNull Context context ) {
        this.context = context;;
        todayHeader = context.getString( R.string.sms_detail_header_today );
    }

    /**
     * Transforms a flat list of SmsEntity items into a list of SmsDisplayItem with headers for each group.
     * Groups are by same day and timestamps within one minute.
     * The input list is expected to be sorted by timestamp descending (most recent first).
     */
    @NonNull
    public List<SmsDisplayItem> fromSmsList( @NonNull List<SmsEntity> messages ) {
        if( messages.isEmpty() ) return Collections.emptyList();

        final ResultBuilder builder = new ResultBuilder( messages.size() );
        for( SmsEntity item : messages ) {
            builder.append( item );
        }
        return builder.getList();
    }
}
