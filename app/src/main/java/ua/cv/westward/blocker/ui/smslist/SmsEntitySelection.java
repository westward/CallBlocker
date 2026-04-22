package ua.cv.westward.blocker.ui.smslist;

import androidx.annotation.NonNull;

import java.util.List;
import java.util.Locale;

import ua.cv.westward.blocker.model.entity.SmsEntity;

/**
 * DTO representing the current selection of SMS messages in the UI.
 * Created by Vladimir Kuts on 12.04.2026.
 */
public class SmsEntitySelection {
    public final List<SmsEntity> messages;

    public SmsEntitySelection( List<SmsEntity> selectedMessages ) {
        this.messages = selectedMessages;
    }

    @NonNull
    @Override
    public String toString() {
        return String.format( Locale.US, "SmsEntitySelection {%d msgs}", messages.size() );
    }
}
