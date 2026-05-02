package ua.cv.westward.blocker.ui.sms;

import static com.google.android.material.listitem.ListItemLayout.POSITION_SINGLE;

import android.content.Context;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.utils.DateUtils;

/**
 * Groups SMS items by same day and within one minute, inserting headers for each group.
 * If group is today, header is "Today *HH:mm" (localized). Otherwise, header is localized date-time.
 */
public class SmsMinuteGroupTransformer {

    private final Context context;

    public SmsMinuteGroupTransformer(@NonNull Context context) {
        this.context = context;
    }

    /**
     * Transforms a flat list of SmsEntity items into a list of SmsDisplayItem with headers for each group.
     * Groups are by same day and timestamps within one minute.
     * The input list is expected to be sorted by timestamp descending (most recent first).
     */
    @NonNull
    public List<SmsDisplayItem> fromSmsList(@NonNull List<SmsEntity> messages) {
        if (messages.isEmpty()) return Collections.emptyList();

        final List<SmsDisplayItem> result = new ArrayList<>(messages.size() + 6);
        final Calendar now = Calendar.getInstance();
        final int todayYear = now.get(Calendar.YEAR);
        final int todayDayOfYear = now.get(Calendar.DAY_OF_YEAR);

        List<SmsEntity> group = new ArrayList<>();
        long groupStartTime = -1;
        int groupYear = -1;
        int groupDayOfYear = -1;

        for (SmsEntity item : messages) {
            Calendar ts = Calendar.getInstance();
            ts.setTimeInMillis(item.timestamp);
            int itemYear = ts.get(Calendar.YEAR);
            int itemDayOfYear = ts.get(Calendar.DAY_OF_YEAR);
            long itemTime = item.timestamp;

            boolean newGroup = false;
            if (group.isEmpty()) {
                newGroup = true;
            } else {
                // New group if not same day or more than 1 minute apart from group start
                if (itemYear != groupYear || itemDayOfYear != groupDayOfYear || Math.abs(itemTime - groupStartTime) > 60000) {
                    newGroup = true;
                }
            }

            if (newGroup) {
                if (!group.isEmpty()) {
                    // Add header and group items
                    result.add(new SmsDisplayItem.Header(getHeaderText(groupStartTime, groupYear, groupDayOfYear, todayYear, todayDayOfYear)));
                    for (SmsEntity sms : group) {
                        // Segmented position is not used for grouping, so we pass POSITION_SINGLE as a default
                        result.add(new SmsDisplayItem.Sms(sms, POSITION_SINGLE));
                    }
                    group.clear();
                }
                groupStartTime = itemTime;
                groupYear = itemYear;
                groupDayOfYear = itemDayOfYear;
            }
            group.add(item);
        }
        // Add last group
        if (!group.isEmpty()) {
            result.add(new SmsDisplayItem.Header(getHeaderText(groupStartTime, groupYear, groupDayOfYear, todayYear, todayDayOfYear)));
            for (SmsEntity sms : group) {
                // Segmented position is not used for grouping, so we pass POSITION_SINGLE as a default
                result.add(new SmsDisplayItem.Sms(sms, POSITION_SINGLE));
            }
        }
        return result;
    }

    /**
     * Returns the header text for a group.
     */
    private String getHeaderText(long timestamp, int groupYear, int groupDayOfYear, int todayYear, int todayDayOfYear) {
        if (groupYear == todayYear && groupDayOfYear == todayDayOfYear) {
            // Today: "Today *HH:mm" (localized)
            return "Today * " + DateUtils.formatTime( timestamp );
        } else {
            // Localized date-time
            return DateUtils.formatDateTime(timestamp);
        }
    }
}

