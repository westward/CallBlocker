package ua.cv.westward.smscallblocker.ui.calllog;

import androidx.annotation.NonNull;

import ua.cv.westward.smscallblocker.ui.base.ScreenState;

public class CallLogState extends ScreenState<CallLogState.Builder> {

    @Override
    public Builder newBuilder() {
        return new Builder();
    }

    /* Builder */

    public static class Builder extends ScreenState.Builder<Builder> {

        @NonNull
        @Override
        protected CallLogState build() {
            return new CallLogState();
        }
    }
}
