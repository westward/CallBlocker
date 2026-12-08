package ua.cv.westward.blocker.ui.calllog

import androidx.annotation.StringRes
import ua.cv.westward.blocker.R
import ua.cv.westward.blocker.utils.TimeRanges

/**
 * The time ranges offered by the call log's delete dialog.
 *
 * Each constant maps to a single exclusive upper bound, so one query
 * (`DELETE FROM call_logs WHERE timestamp < :cutoff`) serves all of them —
 * [ALL] simply bounds at [Long.MAX_VALUE].
 */
enum class DeleteRange(@param:StringRes val labelRes: Int) {

    ALL(R.string.call_log_delete_range_all) {
        override fun cutoff(now: Long): Long = Long.MAX_VALUE
    },

    BEFORE_PREV_MONTH(R.string.call_log_delete_range_before_prev_month) {
        override fun cutoff(now: Long): Long = TimeRanges.startOfPrevMonth(now)
    },

    BEFORE_THIS_YEAR(R.string.call_log_delete_range_before_this_year) {
        override fun cutoff(now: Long): Long = TimeRanges.startOfYear(now)
    };

    /**
     * Returns the exclusive upper bound for this range: calls with a timestamp
     * strictly below it are deleted.
     */
    abstract fun cutoff(now: Long): Long
}
