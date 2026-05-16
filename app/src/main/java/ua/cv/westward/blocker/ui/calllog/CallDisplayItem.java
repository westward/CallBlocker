package ua.cv.westward.blocker.ui.calllog;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.apache.commons.lang3.StringUtils;

import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.utils.ContactInfo;

/**
 * Sealed-like base class for items displayed in the sectioned call-log list.
 * Two concrete subtypes: {@link Date} and {@link Call}.
 */
public abstract class CallDisplayItem {

    public static final int TYPE_HEADER = 0;
    public static final int TYPE_CALL   = 1;

    public abstract int getItemType();

    @NonNull
    public String getLabel() {
        return StringUtils.EMPTY;
    }

    /* ---- Date section header ------------------------------------------- */

    public static final class Date extends CallDisplayItem {
        public final String dateLabel;

        public Date( @NonNull String dateLabel ) {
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

    public static final class Call extends CallDisplayItem {
        @NonNull  public final CallLogEntity entity;
        @Nullable public final ContactInfo contactInfo;

        public Call( @NonNull CallLogEntity entity, @Nullable ContactInfo contactInfo ) {
            this.entity = entity;
            this.contactInfo = contactInfo;
        }

        @Override
        public int getItemType() { return TYPE_CALL; }
    }
}

