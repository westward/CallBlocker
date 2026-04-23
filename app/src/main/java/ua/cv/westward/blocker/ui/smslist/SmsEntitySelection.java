package ua.cv.westward.blocker.ui.smslist;

import androidx.annotation.NonNull;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

import ua.cv.westward.blocker.model.entity.SmsEntity;

/**
 * DTO representing the current selection of SMS messages in the UI.
 * Created by Vladimir Kuts on 12.04.2026.
 */
public class SmsEntitySelection {
    public final List<SmsEntity> messages;

    public SmsEntitySelection( @NonNull Collection<SmsEntity> set ) {
        this.messages = List.copyOf( set );
    }

    public SmsEntitySelection( @NonNull SmsEntity entity ) {
        this.messages = List.of( entity );
    }

    @NonNull
    @Override
    public String toString() {
        String senders = messages.stream()
            .map( sms -> sms.sender )
            .distinct()
            .reduce( ( a, b ) -> a + "," + b )
            .orElse( "" );
        return String.format( Locale.US, "SmsEntitySelection (%d) {%s}", messages.size(), senders );
    }
}
