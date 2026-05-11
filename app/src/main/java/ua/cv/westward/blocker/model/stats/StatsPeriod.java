package ua.cv.westward.blocker.model.stats;

/**
 * Time period filter for the Stats screen.
 * TODAY  — current calendar day (hourly chart buckets).
 * WEEK   — last 7 days (daily chart buckets).
 * MONTH  — last 30 days (daily chart buckets).
 * ALL    — all recorded events (monthly chart buckets).
 */
public enum StatsPeriod {
    TODAY,
    WEEK,
    MONTH,
    ALL
}

