package ua.cv.westward.smscallblocker.ui.main;

import androidx.annotation.NonNull;

import ua.cv.westward.smscallblocker.ui.ScreenState;

/**
 * Created by Vladimir Kuts on 05.04.2026.
 */
public class MainState extends ScreenState<MainState.Builder> {

    public final int unreadSmsCount;

    private MainState( Builder builder ) {
        unreadSmsCount = builder.unreadSmsCount;
    }

    @Override
    public Builder newBuilder() {
        return new Builder( this );
    }


    /* Builder */

    public static class Builder extends ScreenState.Builder<Builder> {

        private int unreadSmsCount;

        public Builder() {
            unreadSmsCount = 0;
        }

        private Builder( MainState state ) {
            unreadSmsCount = state.unreadSmsCount;
        }

        @NonNull
        @Override
        protected MainState build() {
            return new MainState( this );
        }

        public Builder unreadSmsCount( int count ) {
            unreadSmsCount = count;
            return this;
        }
    }
}
