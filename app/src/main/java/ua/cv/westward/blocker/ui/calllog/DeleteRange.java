package ua.cv.westward.blocker.ui.calllog;

import androidx.annotation.StringRes;

import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.utils.TimeRanges;

/**
 * The time ranges offered by the call log's delete dialog.
 * <p>
 * Each constant maps to a single exclusive upper bound, so one query
 * ({@code DELETE FROM call_logs WHERE timestamp < :cutoff}) serves all of them —
 * {@link #ALL} simply bounds at {@link Long#MAX_VALUE}.
 */
public enum DeleteRange {

    ALL( R.string.call_log_delete_range_all ) {
        @Override
        public long cutoff( long now ) {
            return Long.MAX_VALUE;
        }
    },

    BEFORE_PREV_MONTH( R.string.call_log_delete_range_before_prev_month ) {
        @Override
        public long cutoff( long now ) {
            return TimeRanges.startOfPrevMonth( now );
        }
    },

    BEFORE_THIS_YEAR( R.string.call_log_delete_range_before_this_year ) {
        @Override
        public long cutoff( long now ) {
            return TimeRanges.startOfYear( now );
        }
    };

    @StringRes
    public final int labelRes;

    DeleteRange( @StringRes int labelRes ) {
        this.labelRes = labelRes;
    }

    /**
     * Returns the exclusive upper bound for this range: calls with a timestamp
     * strictly below it are deleted.
     */
    public abstract long cutoff( long now );
}
