package ua.cv.westward.blocker.ui.main;

import androidx.annotation.NonNull;

import ua.cv.westward.blocker.ui.base.ViewModelState;

/**
 * Created by Vladimir Kuts on 05.04.2026.
 */
public class MainState extends ViewModelState {

    public final int unreadSmsCount;
    public final boolean selectionModeActive;

    protected MainState( @NonNull Builder builder ) {
        super( builder );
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
    public static class Builder extends ViewModelState.Builder<Builder, MainState> {

        private int unreadSmsCount;
        private boolean selectionModeActive;

        public Builder() {
            unreadSmsCount = 0;
        }

        protected Builder( @NonNull MainState state ) {
            super( state );
            unreadSmsCount = state.unreadSmsCount;
            selectionModeActive = state.selectionModeActive;
        }

        @NonNull
        @Override
        public MainState build() {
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
