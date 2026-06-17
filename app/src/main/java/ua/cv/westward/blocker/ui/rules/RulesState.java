package ua.cv.westward.blocker.ui.rules;

import androidx.annotation.NonNull;

import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.ui.base.ViewModelState;

public class RulesState extends ViewModelState {

    public final String sortOrder;

    protected RulesState( @NonNull Builder b ) {
        super( b );
        this.sortOrder = b.sortOrder;
    }

    @Override
    public Builder newBuilder() {
        return new Builder( this );
    }

    /* Builder */

    public static class Builder extends ViewModelState.Builder<Builder, RulesState> {

        private String sortOrder = AppConstants.SORT_BY_DATE;

        public Builder() {
        }

        private Builder( @NonNull RulesState state ) {
            super( state );
            this.sortOrder = state.sortOrder;
        }

        @NonNull
        @Override
        public RulesState build() {
            return new RulesState( this );
        }

        @NonNull
        public Builder sortOrder( String value ) {
            this.sortOrder = value;
            return this;
        }
    }
}
