package ua.cv.westward.smscallblocker.utils;

import android.icu.text.MeasureFormat;
import android.icu.text.MeasureFormat.FormatWidth;
import android.icu.util.Measure;
import android.icu.util.MeasureUnit;
import android.icu.util.ULocale;
import android.text.format.DateFormat;

import androidx.annotation.NonNull;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class DateUtils {

    // Build a SimpleDateFormat whose pattern is chosen by the OS for the current locale.
    // Skeletons define *which* fields are wanted; getBestDateTimePattern decides order,
    // separators, month length and 12/24-hour preference automatically.
    @NonNull
    private static SimpleDateFormat buildFmt( String skeleton) {
        Locale locale = Locale.getDefault();
        String pattern = DateFormat.getBestDateTimePattern(locale, skeleton);
        return new SimpleDateFormat(pattern, locale);
    }

    private static final SimpleDateFormat DATE_FMT         = buildFmt("yMMMd");    // e.g. "22 Mar 2026" / "2026年3月22日"
    private static final SimpleDateFormat TIME_FMT         = buildFmt("jm");       // e.g. "14:05" or "2:05 PM" per locale
    private static final SimpleDateFormat DATETIME_FMT     = buildFmt("yMMMdjm");  // e.g. "22 Mar 2026, 14:05"
    private static final SimpleDateFormat SECTION_DATE_FMT = buildFmt("yMMMMd");   // e.g. "22 March 2026" / "22 березня 2026"

    private DateUtils() {}

    @NonNull
    public static String formatDate( long ts )       { return DATE_FMT.format(new Date(ts)); }

    @NonNull
    public static String formatTime( long ts )       { return TIME_FMT.format(new Date(ts)); }

    @NonNull
    public static String formatDateTime( long ts )   { return DATETIME_FMT.format(new Date(ts)); }

    public static String formatDuration(int seconds) {
        MeasureFormat fmt = MeasureFormat.getInstance(
            ULocale.forLocale(Locale.getDefault()), FormatWidth.SHORT);
        int h = seconds / 3600;
        int m = (seconds % 3600) / 60;
        int s = seconds % 60;
        if (h > 0) return fmt.formatMeasures(new Measure(h, MeasureUnit.HOUR),
            new Measure(m, MeasureUnit.MINUTE));
        if (m > 0) return fmt.formatMeasures(new Measure(m, MeasureUnit.MINUTE),
            new Measure(s, MeasureUnit.SECOND));
        return fmt.formatMeasures(new Measure(Math.max(s, 0), MeasureUnit.SECOND));
    }

    /**
     * Returns a human-readable day label used as a section header,
     * e.g. "22 березня 2026".
     */
    @NonNull
    public static String formatSectionDate( long ts ) {
        return SECTION_DATE_FMT.format( new Date( ts ));
    }

    /**
     * Formats the timestamp as:
     * - time only if today
     * - day and month if this year
     * - day, month, year otherwise
     */
    @NonNull
    public static String formatSmartTimestamp( @NonNull Calendar now, long ts ) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(ts);

        boolean sameDay = now.get(Calendar.YEAR) == cal.get(Calendar.YEAR)
            && now.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR);
        if (sameDay) {
            return formatTime(ts);
        }
        boolean sameYear = now.get(Calendar.YEAR) == cal.get(Calendar.YEAR);
        if (sameYear) {
            // Show day and month only
            SimpleDateFormat dayMonthFmt = buildFmt("MMMd");
            return dayMonthFmt.format(new Date(ts));
        }
        // Show full date
        return formatDate(ts);
    }
}
