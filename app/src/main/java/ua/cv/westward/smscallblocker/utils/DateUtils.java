package ua.cv.westward.smscallblocker.utils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class DateUtils {

    private static final SimpleDateFormat DATE_FMT     =
            new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    private static final SimpleDateFormat TIME_FMT     =
            new SimpleDateFormat("HH:mm", Locale.getDefault());
    private static final SimpleDateFormat DATETIME_FMT =
            new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault());

    private DateUtils() {}

    public static String formatDate(long ts)     { return DATE_FMT.format(new Date(ts)); }
    public static String formatTime(long ts)     { return TIME_FMT.format(new Date(ts)); }
    public static String formatDateTime(long ts) { return DATETIME_FMT.format(new Date(ts)); }

    public static String formatDuration(int seconds) {
        if (seconds <= 0) return "0s";
        int h = seconds / 3600;
        int m = (seconds % 3600) / 60;
        int s = seconds % 60;
        if (h > 0) return String.format(Locale.getDefault(), "%dh %dm", h, m);
        if (m > 0) return String.format(Locale.getDefault(), "%dm %ds", m, s);
        return s + "s";
    }
}
