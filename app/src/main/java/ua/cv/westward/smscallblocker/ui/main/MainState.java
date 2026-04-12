package ua.cv.westward.smscallblocker.ui.main;

import androidx.annotation.NonNull;

import ua.cv.westward.smscallblocker.ui.base.ScreenState;

/**
 * Created by Vladimir Kuts on 05.04.2026.
 */
public class MainState extends ScreenState<MainState.Builder> {

    public final int unreadSmsCount;
    public final boolean selectionModeActive;

    private MainState( @NonNull Builder builder ) {
        unreadSmsCount = builder.unreadSmsCount;
        selectionModeActive = builder.selectionModeActive;
    }

    @Override
    public Builder newBuilder() {
        return new Builder( this );
    }

    // ================================================================
    /* Builder */

    @SuppressWarnings("UnusedReturnValue")
    public static class Builder extends ScreenState.Builder<Builder> {

        private int unreadSmsCount;
        private boolean selectionModeActive;

        public Builder() {
            unreadSmsCount = 0;
        }

        private Builder( @NonNull MainState state ) {
            unreadSmsCount = state.unreadSmsCount;
            selectionModeActive = state.selectionModeActive;
        }

        @NonNull
        @Override
        protected MainState build() {
            return new MainState( this );
        }

        public Builder selectionModeActive( boolean active ) { // ← add this
            selectionModeActive = active;
            return this;
        }

        public Builder unreadSmsCount( int count ) {
            unreadSmsCount = count;
            return this;
        }
    }
}
