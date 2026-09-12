package ua.cv.westward.blocker.ui.sms.list;

import androidx.annotation.NonNull;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.model.ui.ListFilter;
import ua.cv.westward.blocker.ui.base.NavTrigger;
import ua.cv.westward.blocker.ui.base.ViewModelState;

/**
 * Created by Vladimir Kuts on 29.03.2026.
 */
public class SmsListState extends ViewModelState {

    /**
     * Navigation
     * Represents possible navigation actions from the SMS list screen.
     */
    public enum Navigation {SHOW_DETAIL, SHARE_SMS}

    /* SmsListState */

    // The set of selected SMS message IDs. Empty when not in selection mode.
    // Used in UI to determine which items are selected, so usage of Set vs. List is preferable.
    @NonNull public final Set<SmsEntity> selectedItems;
    @NonNull public final NavTrigger<Navigation> navigation;
    @NonNull public final ListFilter filter;

    protected SmsListState( @NonNull Builder builder ) {
        super( builder );
        selectedItems = Set.copyOf( builder.selectedItems );
        navigation = builder.navigation;
        filter = builder.filter;
    }

    /**
     * Returns true if any items are selected (i.e. the UI is in selection mode).
     */
    public boolean isSelectionMode() {
        return !selectedItems.isEmpty();
    }

    @Override
    public Builder newBuilder() {
        return new Builder( this );
    }

    /* Builder */

    @SuppressWarnings("UnusedReturnValue")
    public static class Builder extends ViewModelState.Builder<Builder, SmsListState> {

        private final Set<SmsEntity> selectedItems;
        private final NavTrigger<Navigation> navigation;
        private ListFilter filter = ListFilter.ALL;

        public Builder() {
            selectedItems = new HashSet<>();
            navigation = new NavTrigger<>();
        }

        protected Builder( @NonNull SmsListState state ) {
            super( state );
            selectedItems = new HashSet<>( state.selectedItems );
            navigation = new NavTrigger<>( state.navigation );
            this.filter = state.filter;
        }

        @NonNull
        @Override
        public SmsListState build() {
            return new SmsListState( this );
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
        public Builder selectionClear() {
            selectedItems.clear();
            return this;
        }

        @NonNull
        public Builder selectionRemove( @NonNull List<SmsEntity> items ) {
            items.forEach( selectedItems::remove );
            return this;
        }

        @NonNull
        public Builder selectionToggle( @NonNull SmsEntity item ) {
            if( selectedItems.contains( item ) ) {
                selectedItems.remove( item );
            } else {
                selectedItems.add( item );
            }
            return this;
        }
    }
}
