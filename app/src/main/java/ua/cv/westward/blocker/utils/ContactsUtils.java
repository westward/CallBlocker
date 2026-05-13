package ua.cv.westward.blocker.utils;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;

import androidx.annotation.Nullable;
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

    /**
     * Returns the thumbnail photo {@link Uri} for the contact associated with the given phone
     * number, or {@code null} if the contact does not exist, has no photo, or READ_CONTACTS
     * permission is not granted.
     *
     * <p>Uses the indexed {@link ContactsContract.PhoneLookup} URI so the query is fast enough
     * to be called from the UI thread.</p>
     */
    @Nullable
    public static Uri getContactPhotoUri( Context context, @Nullable String phoneNumber ) {
        if( !hasContactsPermission( context ) ) return null;
        if( phoneNumber == null || phoneNumber.isEmpty() ) return null;

        final Uri uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode( phoneNumber ) );

        try( Cursor cursor = context.getContentResolver().query(
                uri,
                new String[]{ ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI },
                null, null, null ) ) {
            if( cursor != null && cursor.moveToFirst() ) {
                final String raw = cursor.getString( 0 );
                if( raw != null && !raw.isEmpty() ) {
                    return Uri.parse( raw );
                }
            }
        } catch( Exception ignored ) {}
        return null;
    }
}
