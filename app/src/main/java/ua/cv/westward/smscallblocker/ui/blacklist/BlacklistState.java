package ua.cv.westward.smscallblocker.ui.blacklist;

import androidx.annotation.NonNull;

import ua.cv.westward.smscallblocker.ui.base.ViewModelState;

/**
 * Created by Vladimir Kuts on 29.03.2026.
 */
public class BlacklistState extends ViewModelState {

    @Override
    public Builder newBuilder() {
        return new Builder();
    }

    /* Builder */

    public static class Builder extends ViewModelState.Builder {

        @NonNull
        @Override
        protected BlacklistState build() {
            return new BlacklistState();
        }
    }
}
