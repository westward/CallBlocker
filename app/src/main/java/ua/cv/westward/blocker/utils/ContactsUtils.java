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

import androidx.annotation.NonNull;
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
     * Backed by {@link ContactsIndex}, so this is a hash-map lookup rather than a query into
     * the Contacts provider. That matters because this method is called once per row while
     * building list screens — a per-number {@code PhoneLookup} query costs ~13.5ms, which a
     * few hundred rows turn into seconds.
     */
    @Nullable
    public static ContactInfo getContactInfo( Context context, @Nullable String phoneNumber ) {
        return ContactsIndex.lookup( context, phoneNumber );
    }

    /**
     * Returns the contact's display name for {@code phoneNumber}, falling back to the number
     * itself when there is no matching contact or READ_CONTACTS is not granted. Never null,
     * so callers can use the result as display text without a null branch.
     * <p>
     * Backed by {@link ContactsIndex}, so this is a hash-map lookup. Prefer a background
     * thread for the first call, which builds the index.
     */
    @NonNull
    public static String getDisplayName( Context context, @NonNull String phoneNumber ) {
        final ContactInfo info = getContactInfo( context, phoneNumber );
        return (info != null && info.displayName != null) ? info.displayName : phoneNumber;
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
