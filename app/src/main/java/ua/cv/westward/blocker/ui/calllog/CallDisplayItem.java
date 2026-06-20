package ua.cv.westward.blocker.ui.calllog;

import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.apache.commons.lang3.StringUtils;

import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.utils.ContactInfo;

/**
 * Sealed-like base class for items displayed in the sectioned call-log list.
 * Two concrete subtypes: {@link Header} and {@link Call}.
 */
public abstract class CallDisplayItem {

    public static final int TYPE_HEADER = 0;
    public static final int TYPE_CALL   = 1;

    public abstract int getItemType();

    @NonNull
    public String getLabel() {
        return StringUtils.EMPTY;
    }

    /* ---- Header section header ------------------------------------------- */

    public static final class Header extends CallDisplayItem {
        public final String dateLabel;

        public Header( @NonNull String dateLabel ) {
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
        // Position of this item within its day-section (0-based). Not stored in DB.
        public final int   indexInSection;
        // Total number of items in this day-section. Not stored in DB.
        public final int   sectionCount;
        // Number of consecutive calls from the same caller. Not stored in DB.
        public final int   sequenceCount;


        public Call( @NonNull CallLogEntity entity, @Nullable ContactInfo contactInfo, int index, int count, int sequenceCount ) {
            this.entity = entity;
            this.contactInfo = contactInfo;
            this.indexInSection = index;
            this.sectionCount = count;
            this.sequenceCount = sequenceCount;
        }

        @Override
        public int getItemType() { return TYPE_CALL; }

        @NonNull
        public String getDisplayName() {
            if( contactInfo != null && contactInfo.displayName != null ) {
                return contactInfo.displayName;
            } else {
                return entity.phoneNumber;
            }
        }

        @Nullable
        public Uri getPhotoUriString() {
            if( contactInfo != null && contactInfo.photoUri != null ) {
                return contactInfo.photoUri;
            } else {
                return null;
            }
        }
    }
}

