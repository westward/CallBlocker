package ua.cv.westward.blocker.ui.calllog;

import androidx.annotation.NonNull;

import ua.cv.westward.blocker.model.ui.ListFilter;
import ua.cv.westward.blocker.ui.base.NavTrigger;
import ua.cv.westward.blocker.ui.base.ViewModelState;

public class CallLogState extends ViewModelState {

    public enum Navigation {ADD_CONTACT, CALL_BACK, CONFIRM_DELETE, COPY_NUMBER, FIND_WITH_BROWSER}

     /* CallLogState */

    @NonNull public final NavTrigger<Navigation> navigation;
    @NonNull public final ListFilter filter;
    /** The "Block all except device contacts" setting, shown as a toolbar toggle. */
    public final boolean blockUnknownCallers;

    protected CallLogState( @NonNull Builder builder ) {
        super( builder );
        navigation = builder.navigation;
        filter = builder.filter;
        blockUnknownCallers = builder.blockUnknownCallers;
    }

    @Override
    public Builder newBuilder() {
        return new Builder( this );
    }

    /* Builder */

    public static class Builder extends ViewModelState.Builder<Builder, CallLogState> {

        private final NavTrigger<Navigation> navigation;
        private ListFilter filter = ListFilter.ALL;
        private boolean blockUnknownCallers = false;

        public Builder() {
            navigation = new NavTrigger<>();
        }

        protected Builder( @NonNull CallLogState state ) {
            super( state );
            navigation = new NavTrigger<>( state.navigation );
            this.filter = state.filter;
            this.blockUnknownCallers = state.blockUnknownCallers;
        }

        @NonNull
        @Override
        public CallLogState build() {
            return new CallLogState( this );
        }

        Builder navigateTo( @NonNull Navigation where, @NonNull Object payload ) {
            navigation.setTarget( where, payload );
            return this;
        }

        @NonNull
        public Builder filter( @NonNull ListFilter value ) {
            this.filter = value;
            return this;
        }

        @NonNull
        public Builder blockUnknownCallers( boolean value ) {
            this.blockUnknownCallers = value;
            return this;
        }
    }
}
