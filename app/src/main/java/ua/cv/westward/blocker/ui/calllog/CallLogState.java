package ua.cv.westward.blocker.ui.calllog;

import androidx.annotation.NonNull;

import ua.cv.westward.blocker.ui.base.ViewModelState;

public class CallLogState extends ViewModelState {

    protected CallLogState( @NonNull Builder builder ) {
        super( builder );
    }

    @Override
    public Builder newBuilder() {
        return new Builder();
    }

    /* Builder */

    public static class Builder extends ViewModelState.Builder<Builder, CallLogState> {

        @NonNull
        @Override
        public CallLogState build() {
            return new CallLogState( this );
        }
    }
}
