package ua.cv.westward.smscallblocker.ui.smslist;

import androidx.annotation.NonNull;

import java.util.HashSet;
import java.util.Set;

import ua.cv.westward.smscallblocker.model.ui.PopupMessage;
import ua.cv.westward.smscallblocker.ui.base.MessageTrigger;
import ua.cv.westward.smscallblocker.ui.base.NavTrigger;
import ua.cv.westward.smscallblocker.ui.base.ScreenState;

/**
 * Created by Vladimir Kuts on 29.03.2026.
 */
public class SmsListState extends ScreenState<SmsListState.Builder> {

    /* Navigation */

    /**
     * Represents possible navigation actions from the log screen.
     */
    public enum Navigation {SHARE_SMS}


    /* SmsListState */

    // The set of selected SMS message IDs. Empty when not in selection mode.
    @NonNull public final Set<Long> selectedIds;
    @NonNull public final MessageTrigger messageTrigger;
    @NonNull public final NavTrigger<Navigation> navigation;

    private SmsListState( @NonNull Builder builder ) {
        selectedIds = Set.copyOf( builder.selectedIds );
        messageTrigger = builder.messageTrigger;
        navigation = builder.navigation;
    }

    /**
     * Returns true if any items are selected (i.e. the UI is in selection mode).
     */
    public boolean isSelectionMode() {
        return !selectedIds.isEmpty();
    }

    @Override
    public Builder newBuilder() {
        return new Builder( this );
    }

    /* Builder */

    @SuppressWarnings("UnusedReturnValue")
    public static class Builder extends ScreenState.Builder<Builder> {

        private Set<Long> selectedIds = new HashSet<>();
        private final MessageTrigger messageTrigger;
        private final NavTrigger<Navigation> navigation;

        public Builder() {
            messageTrigger = new MessageTrigger();
            navigation = new NavTrigger<>();
        }

        private Builder( @NonNull SmsListState state ) {
            selectedIds = new HashSet<>( state.selectedIds );
            messageTrigger = new MessageTrigger( state.messageTrigger );
            navigation = new NavTrigger<>( state.navigation );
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
        public Builder selectedIds( @NonNull Set<Long> ids ) {
            this.selectedIds = new HashSet<>( ids );
            return this;
        }

        @NonNull
        @Override
        protected SmsListState build() {
            return new SmsListState( this );
        }
    }
}
