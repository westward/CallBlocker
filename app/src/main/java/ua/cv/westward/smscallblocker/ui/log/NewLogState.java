package ua.cv.westward.smscallblocker.ui.log;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.lifecycle.MutableLiveData;

import ua.cv.westward.smscallblocker.AppConstants;
import ua.cv.westward.smscallblocker.model.entity.LogLevel;
import ua.cv.westward.smscallblocker.model.ui.PopupMessage;
import ua.cv.westward.smscallblocker.ui.base.MessageTrigger;
import ua.cv.westward.smscallblocker.ui.base.NavTrigger;
import ua.cv.westward.smscallblocker.ui.base.VMState;

/**
 * Created by Vladimir Kuts on 18.04.2026.
 */
public class NewLogState extends VMState {

    public enum Navigation {SHARE_LOG}

    @NonNull public final MessageTrigger messageTrigger;
    @NonNull public final NavTrigger<LogState.Navigation> navigation;
    public final boolean  autoScroll;
    public final long     cleanupHours;
    public final LogLevel logLevel;

    private NewLogState( Builder b ) {
        messageTrigger = b.messageTrigger;
        navigation = b.navigation;
        autoScroll   = b.autoScroll;
        cleanupHours = b.cleanupHours;
        logLevel = b.logLevel;
    }

    @Override
    public Builder newBuilder( MutableLiveData<VMState> liveData ) {
        return new Builder( liveData, this );
    }

    /* Builder */

    public static class Builder extends VMState.Builder {

        private final    MessageTrigger messageTrigger;
        private final    NavTrigger<LogState.Navigation> navigation;
        private boolean  autoScroll   = true;
        private long     cleanupHours = AppConstants.LOG_DEFAULT_CLEANUP_HOURS;
        private LogLevel logLevel    = LogLevel.INFO;

        public Builder( MutableLiveData<VMState> liveData ) {
            super( liveData );
            messageTrigger = new MessageTrigger();
            navigation = new NavTrigger<>();
        }

        private Builder( MutableLiveData<VMState> liveData, @NonNull NewLogState state ) {
            super( liveData );
            messageTrigger = new MessageTrigger( state.messageTrigger );
            navigation = new NavTrigger<>( state.navigation );
            autoScroll = state.autoScroll;
            cleanupHours = state.cleanupHours;
            logLevel = state.logLevel;
        }

        @Override
        public void apply() {
            super.apply( new NewLogState( this ));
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
        public Builder navigateTo( @NonNull LogState.Navigation where, @NonNull Object payload ) {
            navigation.setTarget( where, payload );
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
