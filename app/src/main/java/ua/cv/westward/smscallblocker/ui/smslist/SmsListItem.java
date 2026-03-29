package ua.cv.westward.smscallblocker.ui.smslist;

import androidx.annotation.NonNull;

import org.apache.commons.lang3.StringUtils;

import ua.cv.westward.smscallblocker.model.entity.SmsMessageEntity;

public abstract class SmsListItem {

    public static final int TYPE_HEADER = 0;
    public static final int TYPE_SMS = 1;

    public abstract int getItemType();

    @NonNull
    public String getLabel() {
        return StringUtils.EMPTY;
    }

    /* ---- Date section header ------------------------------------------- */

    public static class DateHeader extends SmsListItem {
        public final String dateLabel;

        public DateHeader( String dateLabel ) {
            this.dateLabel = dateLabel;
        }

        @Override
        public int getItemType() {
            return TYPE_HEADER;
        }

        @NonNull
        @Override
        public String getLabel() {
            return dateLabel;
        }
    }

    /* ---- Single SMS row ------------------------------------------------ */

    public static class SmsItem extends SmsListItem {
        public final SmsMessageEntity entity;

        public SmsItem( SmsMessageEntity entity ) {
            this.entity = entity;
        }

        @Override
        public int getItemType() {
            return TYPE_SMS;
        }
    }
}

