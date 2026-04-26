package ua.cv.westward.blocker.ui.smsdetail;

import androidx.annotation.NonNull;

import org.apache.commons.lang3.StringUtils;

import ua.cv.westward.blocker.model.data.PhoneNumberInfo;
import ua.cv.westward.blocker.model.ui.PopupMessage;
import ua.cv.westward.blocker.ui.base.MessageTrigger;
import ua.cv.westward.blocker.ui.base.ViewModelState;

/**
 * UI state for the SMS detail screen (flat list of messages from a single sender).
 */
public class SmsDetailState extends ViewModelState {

    @NonNull public final MessageTrigger messageTrigger;
    @NonNull public final String rawNumber;
    @NonNull public final PhoneNumberInfo numberInfo;

    private SmsDetailState( @NonNull Builder builder ) {
        messageTrigger = builder.messageTrigger;
        rawNumber = builder.rawNumber;
        numberInfo = builder.numberInfo;
    }

    @Override
    public Builder newBuilder() {
        return new Builder( this );
    }

    /* Builder */

    @SuppressWarnings("UnusedReturnValue")
    public static class Builder extends ViewModelState.Builder {

        private final MessageTrigger messageTrigger;
        private String rawNumber;
        private PhoneNumberInfo numberInfo;

        public Builder() {
            messageTrigger = new MessageTrigger();
            rawNumber = StringUtils.EMPTY;
            numberInfo = PhoneNumberInfo.unknown();
        }

        private Builder( @NonNull SmsDetailState state ) {
            messageTrigger = new MessageTrigger( state.messageTrigger );
            rawNumber = state.rawNumber;
            numberInfo = state.numberInfo;
        }

        @NonNull
        @Override
        protected SmsDetailState build() {
            return new SmsDetailState( this );
        }

        @NonNull
        public Builder popupMessage( @NonNull PopupMessage message ) {
            messageTrigger.setMessage( message );
            return this;
        }

        @NonNull
        public Builder numberInfo( @NonNull PhoneNumberInfo numberInfo ) {
            this.numberInfo = numberInfo;
            return this;
        }

        @NonNull
        public Builder rawNumber( @NonNull String rawNumber ) {
            this.rawNumber = rawNumber;
            return this;
        }
    }
}

