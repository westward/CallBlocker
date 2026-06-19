package ua.cv.westward.blocker.utils;

import static android.Manifest.permission.READ_CONTACTS;
import static android.content.pm.PackageManager.PERMISSION_GRANTED;

import static com.google.i18n.phonenumbers.PhoneNumberUtil.MatchType.EXACT_MATCH;
import static com.google.i18n.phonenumbers.PhoneNumberUtil.MatchType.NSN_MATCH;
import static com.google.i18n.phonenumbers.PhoneNumberUtil.MatchType.SHORT_NSN_MATCH;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.i18n.phonenumbers.PhoneNumberUtil;

import timber.log.Timber;

/**
 * Utility helpers for querying the system Contacts database.
 * <p>
 * Created by Vladimir Kuts on 11.05.2026.
 */
public final class ContactsUtils {

    private static final String TAG = "ContactsUtils";

    // Simple cache to prevent redundant queries from SmsReceiver and NotificationListener
    private static String sLastCheckedNumber;
    private static boolean sLastResult;
    private static long sLastCheckTime;
    private static final long CACHE_EXPIRATION_MS = 2000; // 2 seconds is enough for the SMS flow

    private ContactsUtils() {}

    /**
     * Returns the contact information (display name and thumbnail photo URI) for the
     * contact associated with the given phone number, or {@code null} if the contact does not exist
     * or READ_CONTACTS permission is not granted.
     * <p>
     * Uses the indexed {@link ContactsContract.PhoneLookup} URI to find the contact quickly.
     */
    @Nullable
    public static ContactInfo getContactInfo( Context context, @Nullable String phoneNumber ) {
        if( !hasContactsPermission( context ) ) return null;
        if( phoneNumber == null || phoneNumber.isEmpty() ) return null;

        final Uri phoneLookupUri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode( phoneNumber ) );

        try( Cursor cursor = context.getContentResolver().query(
                phoneLookupUri,
                new String[]{
                    ContactsContract.PhoneLookup.DISPLAY_NAME_PRIMARY,
                    ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI
                },
                null, null, null )) {

            if( cursor != null && cursor.moveToFirst() ) {
                final String displayName = cursor.getString( 0 );
                final String photoUriString = cursor.getString( 1 );
                final Uri photoUri = (photoUriString != null && !photoUriString.isEmpty())
                        ? Uri.parse( photoUriString )
                        : null;
                return new ContactInfo( displayName, photoUri );
            }
        } catch( Exception ex ) {
            Utils.logError( TAG, "Failed to query contact information for number: " + phoneNumber, ex );
        }
        return null;
    }

    /**
     * Returns {@code true} if the given phone number is stored in the device contacts.
     * This method uses an optimized index (O(1)) and caches the result for a short period
     * to avoid redundant lookups when multiple system events trigger for the same message.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public synchronized static boolean isKnownContact( Context context, String phoneNumber ) {
        if( !hasContactsPermission( context )) return false;
        if( phoneNumber == null || phoneNumber.isEmpty() ) return false;

        // Check if it's an alpha-sender (contains letters)
        if (phoneNumber.chars().anyMatch(Character::isLetter)) {
            return isKnownContactName(context, phoneNumber);
        }

        // Check cache first
        final long now = System.currentTimeMillis();
        if( phoneNumber.equals( sLastCheckedNumber ) && (now - sLastCheckTime) < CACHE_EXPIRATION_MS ) {
            return sLastResult;
        }

        // Perform optimized lookup
        boolean found = false;
        final Uri phoneLookupUri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode( phoneNumber ) );

        try( Cursor cursor = context.getContentResolver().query(
            phoneLookupUri,
            new String[] { ContactsContract.PhoneLookup._ID },
            null, null, null )) {

            found = cursor != null && cursor.moveToFirst();
        } catch( Exception e ) {
            Utils.logError( TAG, "Failed to check if number '%s' is a known contact", e, phoneNumber );
        }

        // Update cache
        sLastCheckedNumber = phoneNumber;
        sLastResult = found;
        sLastCheckTime = now;

        if (found) {
            Timber.tag(TAG).d("Number '%s' found in contacts via PhoneLookup", phoneNumber);
        }

        return found;
    }

    /**
     * Returns {@code true} if the given name is a known contact's display name.
     */
    public static boolean isKnownContactName( Context context, String name ) {
        if( !hasContactsPermission( context )) return false;
        if( name == null || name.isEmpty() ) return false;

        try( Cursor cursor = context.getContentResolver().query(
            ContactsContract.Contacts.CONTENT_URI,
            new String[] { ContactsContract.Contacts._ID },
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY + " = ?",
            new String[] { name },
            null )) {

            return cursor != null && cursor.moveToFirst();
        } catch( Exception e ) {
            Utils.logError( TAG, "Failed to check if name '%s' is a known contact", e, name );
        }
        return false;
    }

    /**
     * Returns {@code true} if the given phone number is stored in the device contacts.
     * Always returns {@code false} when READ_CONTACTS permission is not granted.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public static boolean isKnownContact2( Context context, String phoneNumber ) {
        if( !hasContactsPermission( context )) return false;
        if( phoneNumber == null || phoneNumber.isEmpty() ) return false;

        try( Cursor cursor = context.getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[] {
                    ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER,
                    ContactsContract.PhoneLookup.DISPLAY_NAME_PRIMARY
                },
            null, null, null )) {

            if( cursor != null && cursor.moveToFirst() ) {
                final PhoneNumberUtil phoneUtil = PhoneNumberUtil.getInstance();
                do {
                    final String contactNumber = cursor.getString( 0 );
                    final String contactName = cursor.getString( 1 );
                    final PhoneNumberUtil.MatchType matchType = phoneUtil.isNumberMatch( phoneNumber, contactNumber );
                    if( matchType == EXACT_MATCH || matchType == NSN_MATCH || matchType == SHORT_NSN_MATCH ) {
                        Timber.tag( TAG ).d( "Number '%s' has %s with contact '%s'", phoneNumber, matchType, contactName );
                        return true;
                    }
                } while( cursor.moveToNext() );
            }
        } catch( Exception e ) {
            Utils.logError( TAG, "Failed to check if number '%s' is a known contact", e, phoneNumber );
        }
        return false;
    }

    /** Returns {@code true} if READ_CONTACTS permission is currently granted. */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public static boolean hasContactsPermission( Context context ) {
        return ContextCompat.checkSelfPermission( context, READ_CONTACTS ) == PERMISSION_GRANTED;
    }
}
