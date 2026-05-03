package ua.cv.westward.blocker.ui.sms.list;

import androidx.annotation.NonNull;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;
import java.util.Locale;

import ua.cv.westward.blocker.model.entity.SmsEntity;

/**
 * Formats a list of SmsEntity items into a single text block, suitable for sharing or copying.
 * <p>
 * Each message is separated by a clear separator (e.g. "\n\n---\n\n").
 * <p>
 * Each message is formatted as:
 * <p>
 * From: [sender]
 * Date: [formatted date-time]
 * Message: [body]
 * <p>
 * Created by Vladimir Kuts on 03.05.2026.
 */
public class SmsFormatter {

    private final ZoneId zoneId = ZoneId.systemDefault();
    private final DateTimeFormatter fmt = DateTimeFormatter
        .ofLocalizedDateTime( FormatStyle.MEDIUM, FormatStyle.SHORT )
        .withLocale( Locale.getDefault() );

    @NonNull
    public String asText( @NonNull List<SmsEntity> list ) {
        // Pre-allocate to avoid multiple resizes (assuming average 200 chars per message)
        final StringBuilder sb = new StringBuilder( list.size() * 200 );
        for( int i = 0; i < list.size(); i++ ) {
            // Clear separator between messages
            if( i > 0 ) sb.append( "\n\n---\n\n" );
            final String str = formatSmsAsText( list.get( i ) );
            sb.append( str );
        }
        return sb.toString();
    }

    @NonNull
    private String formatSmsAsText( @NonNull SmsEntity sms ) {
        return "From: "    + sms.sender + "\n"
            +  "Date: "    + formatDateTime( sms.timestamp ) + "\n"
            +  "Message: " + sms.body;
    }

    private String formatDateTime( long ts ) {
        ZonedDateTime zdt = Instant.ofEpochMilli( ts ).atZone( zoneId );
        return fmt.format( zdt );
    }
}
