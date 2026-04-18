package ua.cv.westward.smscallblocker.ui.calllog;

import androidx.annotation.NonNull;

import ua.cv.westward.smscallblocker.ui.base.ViewModelState;

public class CallLogState extends ViewModelState {

    @Override
    public Builder newBuilder() {
        return new Builder();
    }

    /* Builder */

    public static class Builder extends ViewModelState.Builder {

        @NonNull
        @Override
        protected CallLogState build() {
            return new CallLogState();
        }
    }
}
