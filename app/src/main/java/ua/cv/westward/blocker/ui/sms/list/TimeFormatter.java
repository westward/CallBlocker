package ua.cv.westward.blocker.ui.sms.list;

import androidx.annotation.NonNull;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.FormatStyle;
import java.util.Locale;

/**
 * Timestamp formatter for SMS list items. Formats the timestamp as:
 * - time only if today
 * - day and month and time if this year
 * - day, month, year otherwise
 * <p>
 * Created by Vladimir Kuts on 03.05.2026.
 */
public class TimeFormatter {

    private final ZoneId zoneId;
    private final DateTimeFormatter timeFmt;
    private final DateTimeFormatter dayMonthTimeFmt;
    private final DateTimeFormatter dayMonthYearFmt;

    private final LocalDate today;
    private final int currentYear;

    public TimeFormatter() {
        zoneId = ZoneId.systemDefault();
        timeFmt = DateTimeFormatter.ofLocalizedTime( FormatStyle.SHORT ).withLocale( Locale.getDefault() );
        dayMonthTimeFmt = new DateTimeFormatterBuilder()
                .appendPattern( "d MMM · " )
                .append( DateTimeFormatter.ofLocalizedTime( FormatStyle.SHORT ).withLocale( Locale.getDefault() ) )
                .toFormatter()
                .withLocale( Locale.getDefault() );
        dayMonthYearFmt = DateTimeFormatter.ofLocalizedDate( FormatStyle.MEDIUM ).withLocale( Locale.getDefault() );

        final ZonedDateTime now = ZonedDateTime.now( zoneId );
        today = now.toLocalDate();
        currentYear = now.getYear();
    }

    @NonNull
    public String formatTimestamp( long ts ) {
        final ZonedDateTime zdt = Instant.ofEpochMilli( ts ).atZone( zoneId );
        // If the date is today, show only time
        if( today.equals( zdt.toLocalDate() ) ) {
            return timeFmt.format( zdt );
        }
        // If the date is within the current year, show day and month
        if( currentYear == zdt.getYear() ) {
            return dayMonthTimeFmt.format( zdt );
        }
        // Otherwise, show day, month and year
        return dayMonthYearFmt.format( zdt );
    }
}
