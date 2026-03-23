package ua.cv.westward.smscallblocker.ui.calllog;

import androidx.annotation.NonNull;

import org.apache.commons.lang3.StringUtils;

import ua.cv.westward.smscallblocker.model.entity.CallLogEntity;

/**
 * Sealed-like base class for items displayed in the sectioned call-log list.
 * Two concrete subtypes: {@link DateHeader} and {@link CallItem}.
 */
public abstract class CallLogListItem {

    public static final int TYPE_HEADER = 0;
    public static final int TYPE_CALL   = 1;

    public abstract int getItemType();

    @NonNull
    public String getLabel() {
        return StringUtils.EMPTY;
    }

    /* ---- Date section header ------------------------------------------- */

    public static final class DateHeader extends CallLogListItem {

        public final String dateLabel;

        public DateHeader( @NonNull String dateLabel ) {
            this.dateLabel = dateLabel;
        }

        @Override
        public int getItemType() { return TYPE_HEADER; }

        @NonNull
        @Override
        public String getLabel() {
            return dateLabel;
        }
    }

    /* ---- Single call log row ------------------------------------------- */

    public static final class CallItem extends CallLogListItem {

        public final CallLogEntity entity;

        public CallItem( CallLogEntity entity ) {
            this.entity = entity;
        }

        @Override
        public int getItemType() { return TYPE_CALL; }
    }
}

