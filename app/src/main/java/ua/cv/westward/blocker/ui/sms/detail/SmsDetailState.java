package ua.cv.westward.blocker.ui.sms.detail;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.apache.commons.lang3.StringUtils;

import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.ui.base.NavTrigger;
import ua.cv.westward.blocker.ui.base.ViewModelState;
import ua.cv.westward.blocker.utils.ContactInfo;
import ua.cv.westward.blocker.utils.PhoneNumberInfo;

/**
 * UI state for the SMS detail screen (flat list of messages from a single sender).
 */
public class SmsDetailState extends ViewModelState {

    /**
     * Navigation
     * Represents possible navigation actions from the SMS list screen.
     */
    public enum Navigation {FIND_WITH_BROWSER, COPY_SMS, SHARE_SMS, OPEN_LINK}

    /* SmsDetailState */

    @NonNull public final NavTrigger<Navigation> navigation;
    @NonNull public final PhoneNumberInfo numberInfo;
    @NonNull public final SmsEntity entity;
    @NonNull public final String displayName;
    @Nullable public final ContactInfo contactInfo;

    private SmsDetailState( @NonNull Builder builder ) {
        super( builder );
        navigation = builder.navigation;
        numberInfo = builder.numberInfo;
        entity = builder.entity;
        displayName = builder.displayName;
        contactInfo = builder.contactInfo;
    }

    @Override
    public Builder newBuilder() {
        return new Builder( this );
    }

    /* Builder */

    @SuppressWarnings("UnusedReturnValue")
    public static class Builder extends ViewModelState.Builder<Builder, SmsDetailState> {

        private final NavTrigger<Navigation> navigation;
        private PhoneNumberInfo numberInfo;
        private SmsEntity entity;
        private String displayName;
        private ContactInfo contactInfo;

        public Builder() {
            navigation = new NavTrigger<>();
            numberInfo = PhoneNumberInfo.UNKNOWN();
            entity = null;
            displayName = StringUtils.EMPTY;
            contactInfo = null;
        }

        protected Builder( @NonNull SmsDetailState state ) {
            super( state );
            navigation = new NavTrigger<>( state.navigation );
            numberInfo = state.numberInfo;
            entity = state.entity;
            displayName = state.displayName;
            contactInfo = state.contactInfo;
        }

        @NonNull
        @Override
        public SmsDetailState build() {
            return new SmsDetailState( this );
        }

        @NonNull
        public Builder entity( @NonNull SmsEntity entity ) {
            this.entity = entity;
            this.displayName = entity.sender;
            return this;
        }

        @NonNull
        public Builder contactInfo( @Nullable ContactInfo contactInfo ) {
            this.contactInfo = contactInfo;
            if( contactInfo != null && contactInfo.displayName != null ) {
                displayName = contactInfo.displayName;
            }
            return this;
        }

        @NonNull
        Builder navigateTo( @NonNull Navigation where, @NonNull Object payload ) {
            navigation.setTarget( where, payload );
            return this;
        }

        @NonNull
        public Builder numberInfo( @NonNull PhoneNumberInfo info ) {
            numberInfo = info;
            return this;
        }

        @NonNull
        public Builder blocked( boolean value ) {
            entity = entity.newBuilder()
                .isBlocked( value )
                .build();
            return this;
        }
    }
}

