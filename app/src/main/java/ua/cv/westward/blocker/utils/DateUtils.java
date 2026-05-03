
package ua.cv.westward.blocker.utils;

import androidx.annotation.NonNull;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;

public final class DateUtils {

    private static final ZoneId ZONE_ID = ZoneId.systemDefault();

    private DateUtils() {}

    @NonNull
    public static String formatTime(long ts) {
        ZonedDateTime zdt = Instant.ofEpochMilli(ts).atZone(ZONE_ID);
        DateTimeFormatter fmt = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(Locale.getDefault());
        return fmt.format(zdt);
    }

    @NonNull
    public static String formatDateTime(long ts) {
        ZonedDateTime zdt = Instant.ofEpochMilli(ts).atZone(ZONE_ID);
        DateTimeFormatter fmt = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(Locale.getDefault());
        return fmt.format(zdt);
    }

    @NonNull
    public static String formatDuration( int seconds) {
        Duration duration = Duration.ofSeconds(seconds);
        long h = duration.toHours();
        long m = duration.toMinutes() % 60;
        long s = duration.getSeconds() % 60;
        Locale locale = Locale.getDefault();
        if (h > 0) {
            return String.format(locale, "%dh %dm", h, m);
        } else if (m > 0) {
            return String.format(locale, "%dm %ds", m, s);
        } else {
            return String.format(locale, "%ds", Math.max(s, 0));
        }
    }

    /**
     * Returns a human-readable day label used as a section header,
     * e.g. "22 березня 2026".
     */
    @NonNull
    public static String formatSectionDate(long ts) {
        ZonedDateTime zdt = Instant.ofEpochMilli(ts).atZone(ZONE_ID);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault());
        return fmt.format(zdt);
    }
}
