package ua.cv.westward.smscallblocker.ui.smslist;

import androidx.annotation.NonNull;

import java.util.HashSet;
import java.util.Set;

import ua.cv.westward.smscallblocker.ui.ScreenState;

/**
 * Created by Vladimir Kuts on 29.03.2026.
 */
public class SmsListState extends ScreenState<SmsListState.Builder> {

    /**
     * The set of selected SMS message IDs. Empty when not in selection mode.
     */
    @NonNull
    public final Set<Long> selectedIds;

    private SmsListState( @NonNull Builder builder ) {
        this.selectedIds = Set.copyOf( builder.selectedIds );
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

        public Builder() {}

        private Builder( @NonNull SmsListState state ) {
            this.selectedIds = new HashSet<>( state.selectedIds );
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
