package ua.cv.westward.smscallblocker.ui.log;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;

import ua.cv.westward.smscallblocker.AppConstants;
import ua.cv.westward.smscallblocker.model.entity.LogLevel;
import ua.cv.westward.smscallblocker.model.ui.PopupMessage;
import ua.cv.westward.smscallblocker.ui.base.MessageTrigger;
import ua.cv.westward.smscallblocker.ui.base.NavTrigger;
import ua.cv.westward.smscallblocker.ui.base.ScreenState;

public class LogState extends ScreenState<LogState.Builder> {

    /* Navigation */

    public enum Navigation {SHARE_LOG}

    /* LogState */

    @NonNull public final MessageTrigger messageTrigger;
    @NonNull public final NavTrigger<Navigation> navigation;
    public final boolean  autoScroll;
    public final long     cleanupHours;
    public final LogLevel logLevel;

    private LogState( @NonNull Builder b ) {
        messageTrigger = b.messageTrigger;
        navigation = b.navigation;
        autoScroll   = b.autoScroll;
        cleanupHours = b.cleanupHours;
        logLevel = b.logLevel;
    }

    @Override
    public Builder newBuilder() {
        return new Builder( this );
    }

    /* Builder */

    @SuppressWarnings("UnusedReturnValue")
    public static class Builder extends ScreenState.Builder<Builder> {

        private final   MessageTrigger messageTrigger;
        private final   NavTrigger<Navigation> navigation;
        private boolean autoScroll   = true;
        private long    cleanupHours = AppConstants.LOG_DEFAULT_CLEANUP_HOURS;
        private LogLevel logLevel    = LogLevel.INFO;

        public Builder() {
            messageTrigger = new MessageTrigger();
            navigation = new NavTrigger<>();
        }

        private Builder( @NonNull LogState state ) {
            messageTrigger = new MessageTrigger( state.messageTrigger );
            navigation = new NavTrigger<>( state.navigation );
            autoScroll = state.autoScroll;
            cleanupHours = state.cleanupHours;
            logLevel = state.logLevel;
        }

        @NonNull
        @Override
        protected LogState build() {
            return new LogState( this );
        }

        @NonNull
        public Builder autoScroll( boolean value ) {
            this.autoScroll = value;
            return this;
        }

        @NonNull
        public Builder cleanupHours( long value ) {
            this.cleanupHours = value;
            return this;
        }

        @NonNull
        public Builder logLevel( @NonNull LogLevel value ) {
            this.logLevel = value;
            return this;
        }

        @NonNull
        Builder navigateTo( @NonNull Navigation where, @NonNull Object payload ) {
            navigation.setTarget( where, payload );
            return this;
        }

        @NonNull
        public Builder popupMessage( @NonNull PopupMessage message ) {
            messageTrigger.setMessage( message );
            return this;
        }

        @NonNull
        public Builder popupMessage( @NonNull String text ) {
            messageTrigger.setMessage( PopupMessage.create( text ));
            return this;
        }

        @NonNull
        public Builder popupMessage( @NonNull String text, @ColorRes int color ) {
            messageTrigger.setMessage( PopupMessage.create( text, color ));
            return this;
        }
    }
}

