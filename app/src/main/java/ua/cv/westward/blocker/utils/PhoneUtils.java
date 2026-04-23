package ua.cv.westward.blocker.utils;

import android.telephony.PhoneNumberUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class PhoneUtils {

    @NonNull
    public static String normalizeNumber( @Nullable String sender ) {
        if( sender == null ) {
            return "";
        } else if( PhoneNumberUtils.isGlobalPhoneNumber( sender )) {
            // Removes all characters from the string except digits and plus signs.
            return sender.replaceAll( "[^+0-9]", "" );
        } else {
            // If the sender is not a global phone number, return it as-is.
            return sender.trim();
        }
    }
}
