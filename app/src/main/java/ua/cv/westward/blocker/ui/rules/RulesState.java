package ua.cv.westward.blocker.ui.rules;

import androidx.annotation.NonNull;

import ua.cv.westward.blocker.ui.base.ViewModelState;

public class RulesState extends ViewModelState {

    protected RulesState( @NonNull Builder builder ) {
        super( builder );
    }

    @Override
    public Builder newBuilder() {
        return new Builder();
    }

    /* Builder */

    public static class Builder extends ViewModelState.Builder<Builder, RulesState> {

        @NonNull
        @Override
        public RulesState build() {
            return new RulesState( this );
        }
    }
}
