package ua.cv.westward.blocker.ui.blacklist;

import androidx.annotation.NonNull;

import ua.cv.westward.blocker.ui.base.ViewModelState;

/**
 * Created by Vladimir Kuts on 29.03.2026.
 */
public class BlacklistState extends ViewModelState {

    protected BlacklistState( @NonNull Builder builder ) {
        super( builder );
    }

    @Override
    public Builder newBuilder() {
        return new Builder();
    }

    /* Builder */

    public static class Builder extends ViewModelState.Builder<Builder, BlacklistState> {

        @NonNull
        @Override
        public BlacklistState build() {
            return new BlacklistState( this );
        }
    }
}
