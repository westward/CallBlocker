package ua.cv.westward.blocker.ui.sms.detail;

import androidx.annotation.NonNull;

import ua.cv.westward.blocker.model.data.PhoneNumberInfo;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.model.ui.PopupMessage;
import ua.cv.westward.blocker.ui.base.MessageTrigger;
import ua.cv.westward.blocker.ui.base.ViewModelState;

/**
 * UI state for the SMS detail screen (flat list of messages from a single sender).
 */
public class SmsDetailState extends ViewModelState {

    @NonNull public final MessageTrigger messageTrigger;
    @NonNull public final PhoneNumberInfo numberInfo;
    @NonNull public final SmsEntity entity;

    private SmsDetailState( @NonNull Builder builder ) {
        messageTrigger = builder.messageTrigger;
        numberInfo = builder.numberInfo;
        entity = builder.entity;
    }

    @Override
    public Builder newBuilder() {
        return new Builder( this );
    }

    /* Builder */

    @SuppressWarnings("UnusedReturnValue")
    public static class Builder extends ViewModelState.Builder {

        private final MessageTrigger messageTrigger;
        private PhoneNumberInfo numberInfo;
        private SmsEntity entity;

        public Builder() {
            messageTrigger = new MessageTrigger();
            numberInfo = PhoneNumberInfo.unknown();
            entity = null;
        }

        private Builder( @NonNull SmsDetailState state ) {
            messageTrigger = new MessageTrigger( state.messageTrigger );
            numberInfo = state.numberInfo;
            entity = state.entity;
        }

        @NonNull
        @Override
        protected SmsDetailState build() {
            return new SmsDetailState( this );
        }

        @NonNull
        public Builder entity( @NonNull SmsEntity entity ) {
            this.entity = entity;
            return this;
        }

        @NonNull
        public Builder numberInfo( @NonNull PhoneNumberInfo numberInfo ) {
            this.numberInfo = numberInfo;
            return this;
        }

        @NonNull
        public Builder popupMessage( @NonNull PopupMessage message ) {
            messageTrigger.setMessage( message );
            return this;
        }
    }
}

