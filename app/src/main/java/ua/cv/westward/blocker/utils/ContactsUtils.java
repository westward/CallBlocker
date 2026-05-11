package ua.cv.westward.blocker.utils;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;

import androidx.core.content.ContextCompat;

/**
 * Utility helpers for querying the system Contacts database.
 * <p>
 * Created by Vladimir Kuts on 11.05.2026.
 */
public final class ContactsUtils {

    private ContactsUtils() {}

    /**
     * Returns {@code true} if the given phone number is stored in the device contacts.
     * Always returns {@code false} when READ_CONTACTS permission is not granted.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public static boolean isKnownContact( Context context, String phoneNumber ) {
        if( ContextCompat.checkSelfPermission( context, Manifest.permission.READ_CONTACTS )
                != PackageManager.PERMISSION_GRANTED ) {
            return false;
        }
        if( phoneNumber == null || phoneNumber.isEmpty() ) return false;

        final Uri uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode( phoneNumber ) );

        try( Cursor cursor = context.getContentResolver().query(
                uri,
                new String[]{ ContactsContract.PhoneLookup._ID },
                null, null, null ) ) {
            return cursor != null && cursor.moveToFirst();
        } catch( Exception e ) {
            return false;
        }
    }

    /** Returns {@code true} if READ_CONTACTS permission is currently granted. */
    public static boolean hasContactsPermission( Context context ) {
        return ContextCompat.checkSelfPermission( context, Manifest.permission.READ_CONTACTS )
               == PackageManager.PERMISSION_GRANTED;
    }
}

