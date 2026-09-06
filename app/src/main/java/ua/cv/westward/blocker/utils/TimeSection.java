package ua.cv.westward.blocker.utils;

/**
 * The fixed time buckets used by the call log and SMS list section headers.
 * <p>
 * Declaration order is significant: it runs newest to oldest and matches the order
 * of the section title arrays in the list transformers, which index by {@code ordinal()}.
 */
public enum TimeSection {
    TODAY,
    YESTERDAY,
    THIS_MONTH,
    PREV_MONTH,
    THIS_YEAR,
    OLDER
}
