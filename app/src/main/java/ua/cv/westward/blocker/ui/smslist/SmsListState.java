package ua.cv.westward.blocker.ui.smslist;

import androidx.annotation.NonNull;

import java.util.HashSet;
import java.util.Set;

import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.model.ui.PopupMessage;
import ua.cv.westward.blocker.ui.base.MessageTrigger;
import ua.cv.westward.blocker.ui.base.NavTrigger;
import ua.cv.westward.blocker.ui.base.ViewModelState;

/**
 * Created by Vladimir Kuts on 29.03.2026.
 */
public class SmsListState extends ViewModelState {

    /**
     * Navigation
     * Represents possible navigation actions from the log screen.
     */
    public enum Navigation {SHOW_DETAIL, SHARE_SMS}

    /* SmsListState */

    // The set of selected SMS message IDs. Empty when not in selection mode.
    // Used in UI to determine which items are selected, so usage of Set vs. List is preferable.
    @NonNull public final Set<SmsEntity> selectedItems;
    @NonNull public final MessageTrigger messageTrigger;
    @NonNull public final NavTrigger<Navigation> navigation;

    private SmsListState( @NonNull Builder builder ) {
        selectedItems = Set.copyOf( builder.selectedItems );
        messageTrigger = builder.messageTrigger;
        navigation = builder.navigation;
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
    public static class Builder extends ViewModelState.Builder {

        private Set<SmsEntity> selectedItems;
        private final MessageTrigger messageTrigger;
        private final NavTrigger<Navigation> navigation;

        public Builder() {
            selectedItems = new HashSet<>();
            messageTrigger = new MessageTrigger();
            navigation = new NavTrigger<>();
        }

        private Builder( @NonNull SmsListState state ) {
            selectedItems = new HashSet<>( state.selectedItems );
            messageTrigger = new MessageTrigger( state.messageTrigger );
            navigation = new NavTrigger<>( state.navigation );
        }

        @NonNull
        @Override
        protected SmsListState build() {
            return new SmsListState( this );
        }

        Builder navigateTo( @NonNull Navigation where ) {
            navigation.setTarget( where );
            return this;
        }

        Builder navigateTo( @NonNull Navigation where, @NonNull Object payload ) {
            navigation.setTarget( where, payload );
            return this;
        }

        @NonNull
        public Builder popupMessage( @NonNull PopupMessage message ) {
            messageTrigger.setMessage( message );
            return this;
        }

        @NonNull
        public Builder selectionClear() {
            selectedItems.clear();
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

        @NonNull
        public Builder selectedItems( @NonNull Set<SmsEntity> items ) {
            this.selectedItems = items;
            return this;
        }
    }
}
