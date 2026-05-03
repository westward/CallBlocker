package ua.cv.westward.blocker.ui.log;

import androidx.annotation.NonNull;

import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.model.entity.LogLevel;
import ua.cv.westward.blocker.ui.base.NavTrigger;
import ua.cv.westward.blocker.ui.base.ViewModelState;

public class LogState extends ViewModelState {

    /* Navigation */

    public enum Navigation {SHARE_LOG}

    /* LogState */

    @NonNull public final NavTrigger<Navigation> navigation;
    public final boolean  autoScroll;
    public final long     cleanupHours;
    public final LogLevel logLevel;

    protected LogState( @NonNull Builder b ) {
        super( b );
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

    public static class Builder extends ViewModelState.Builder<Builder, LogState> {

        private final    NavTrigger<Navigation> navigation;
        private boolean  autoScroll   = true;
        private long     cleanupHours = AppConstants.LOG_DEFAULT_CLEANUP_HOURS;
        private LogLevel logLevel    = LogLevel.INFO;

        public Builder() {
            navigation = new NavTrigger<>();
        }

        private Builder( @NonNull LogState state ) {
            super( state );
            navigation = new NavTrigger<>( state.navigation );
            autoScroll = state.autoScroll;
            cleanupHours = state.cleanupHours;
            logLevel = state.logLevel;
        }

        @NonNull
        @Override
        public LogState build() {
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
        public Builder navigateTo( @NonNull Navigation where, @NonNull Object payload ) {
            navigation.setTarget( where, payload );
            return this;
        }
    }
}
