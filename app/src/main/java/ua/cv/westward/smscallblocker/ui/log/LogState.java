package ua.cv.westward.smscallblocker.ui.log;

import androidx.annotation.NonNull;

import ua.cv.westward.smscallblocker.ui.base.ScreenState;

public class LogState extends ScreenState<LogState.Builder> {

    public final boolean autoScroll;
    public final long    cleanupHours;

    private LogState( @NonNull Builder b ) {
        this.autoScroll   = b.autoScroll;
        this.cleanupHours = b.cleanupHours;
    }

    @Override
    public Builder newBuilder() {
        return new Builder()
            .autoScroll( autoScroll )
            .cleanupHours( cleanupHours );
    }

    /* Builder */

    public static class Builder extends ScreenState.Builder<Builder> {

        boolean autoScroll   = true;
        long    cleanupHours = 24L;   // 1 day

        public Builder autoScroll( boolean value ) {
            this.autoScroll = value;
            return this;
        }

        public Builder cleanupHours( long value ) {
            this.cleanupHours = value;
            return this;
        }

        @NonNull
        @Override
        protected LogState build() {
            return new LogState( this );
        }
    }
}

