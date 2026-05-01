package ua.cv.westward.blocker.ui.sms;

import androidx.annotation.NonNull;

import com.google.android.material.listitem.ListItemLayout;

import org.apache.commons.lang3.StringUtils;

import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.model.entity.SmsGroupSummary;

/**
 * Sealed-like base class for items displayed in the sectioned SMS list.
 * Two concrete subtypes: {@link Header} and {@link Sms}.
 */
public abstract class SmsDisplayItem {

    public static final int TYPE_HEADER = 0;
    public static final int TYPE_SMS    = 1;

    public abstract int getItemType();

    @NonNull
    public String getLabel() {
        return StringUtils.EMPTY;
    }

    /* ---- Section header ------------------------------------------- */

    public static final class Header extends SmsDisplayItem {
        public final String title;

        public Header( @NonNull String title ) {
            this.title = title;
        }

        @Override
        public int getItemType() { return TYPE_HEADER; }

        @NonNull
        @Override
        public String getLabel() { return title; }

        @NonNull
        @Override
        public String toString() {
            return String.format( "Header {%s}", title );
        }
    }

    /* ---- Single SMS row ------------------------------------------- */

    public static final class Sms extends SmsDisplayItem {

        @NonNull
        public final SmsEntity entity;

        @ListItemLayout.Position
        public final int position;          // Segmented list position of this item (FIRST, MIDDLE, LAST, or NONE).

        public final int totalCount;        // Total number of SMS messages from this sender.
        public final int unreadCount;       // Number of unread SMS messages from this sender.

        public Sms( @NonNull SmsEntity entity, @ListItemLayout.Position int position ) {
            this( entity, position, 1, 0 );
        }

        public Sms( @NonNull SmsGroupSummary summary, @ListItemLayout.Position int position ) {
            this( summary.toSmsEntity(), position, summary.totalCount, summary.unreadCount );
        }

        private Sms( @NonNull SmsEntity entity, @ListItemLayout.Position int position, int totalCount, int unreadCount ) {
            this.entity      = entity;
            this.position    = position;
            this.totalCount  = totalCount;
            this.unreadCount = unreadCount;
        }

        @Override
        public int getItemType() { return TYPE_SMS; }

        @NonNull
        @Override
        public String toString() {
            return String.format( "Sms {%s}", entity.sender );
        }
    }
}

