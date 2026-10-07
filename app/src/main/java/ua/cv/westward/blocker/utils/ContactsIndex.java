package ua.cv.westward.blocker.utils;

import android.content.Context;
import android.database.ContentObserver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import timber.log.Timber;

/**
 * In-memory snapshot of the device contacts, keyed for phone-number lookup.
 * <p>
 * The obvious way to resolve a number to a contact is one {@code PhoneLookup} query per
 * number, but each of those is a binder round-trip into the Contacts provider — measured at
 * ~13.5ms on a Samsung M51 — so a list of a few hundred calls spends seconds doing nothing
 * else. This class instead reads the phone table <em>once</em> and answers every subsequent
 * lookup from a hash map.
 * <p>
 * The snapshot is process-wide and rebuilt lazily. A {@link ContentObserver} drops it when
 * the user edits their contacts, so a newly added contact shows up without a restart.
 * <p>
 * Matching follows the same trailing-digit rule the provider uses — see {@link PhoneMatchKey}.
 */
public final class ContactsIndex {

    private static final String TAG = "ContactsIndex";

    /** One indexed contact phone row. */
    private static final class Entry {
        final String digits;        // full digit string, for disambiguating shared keys
        final ContactInfo info;

        Entry( @NonNull String digits, @NonNull ContactInfo info ) {
            this.digits = digits;
            this.info = info;
        }
    }

    private static final Object LOCK = new Object();

    /** Immutable once published; {@code null} means "needs (re)building". */
    @Nullable
    private static volatile Map<String, List<Entry>> sIndex;

    private static boolean sObserverRegistered;

    private ContactsIndex() {}

    /**
     * Returns the contact matching {@code phoneNumber}, or {@code null} if there is none
     * (or READ_CONTACTS is not granted).
     * <p>
     * The first call builds the snapshot and blocks on a single provider query; later calls
     * are hash-map lookups. Safe to call from any thread, but prefer a background one for
     * the first call.
     */
    @Nullable
    public static ContactInfo lookup( @NonNull Context context, @Nullable String phoneNumber ) {
        final String key = PhoneMatchKey.of( phoneNumber );
        if( key == null ) return null;

        final List<Entry> candidates = getIndex( context ).get( key );
        if( candidates == null || candidates.isEmpty() ) return null;
        if( candidates.size() == 1 ) return candidates.get( 0 ).info;

        // Several contacts share the trailing digits — prefer one whose full number is
        // suffix-compatible with the query, so +380501234567 wins over a same-tail 0441234567.
        final String digits = PhoneMatchKey.digitsOf( phoneNumber );
        for( Entry candidate : candidates ) {
            if( PhoneMatchKey.isSuffixCompatible( candidate.digits, digits )) return candidate.info;
        }
        return candidates.get( 0 ).info;
    }

    /** Drops the snapshot so the next lookup rebuilds it. */
    public static void invalidate() {
        sIndex = null;
    }

    // ----------------------------------------------------------------
    //  Private helpers

    @NonNull
    private static Map<String, List<Entry>> getIndex( @NonNull Context context ) {
        final Map<String, List<Entry>> published = sIndex;
        if( published != null ) return published;

        synchronized( LOCK ) {
            // Re-check: another thread may have built it while we waited on the lock.
            Map<String, List<Entry>> index = sIndex;
            if( index == null ) {
                final Context appContext = context.getApplicationContext();
                index = build( appContext );
                registerObserver( appContext );
                sIndex = index;
            }
            return index;
        }
    }

    /**
     * Reads every contact phone row in a single query and groups it by match key.
     * Returns an empty map when READ_CONTACTS is missing or the query fails, so callers get
     * the same "no contact" answer a failed PhoneLookup used to give them.
     */
    @NonNull
    private static Map<String, List<Entry>> build( @NonNull Context context ) {
        if( !ContactsUtils.hasContactsPermission( context )) return Collections.emptyMap();

        final long startedAt = System.nanoTime();
        final Map<String, List<Entry>> index = new HashMap<>();
        int rows = 0;

        try( Cursor cursor = context.getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[] {
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
                    ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI
                },
                null, null, null )) {

            if( cursor != null ) {
                while( cursor.moveToNext() ) {
                    rows++;
                    final String number     = cursor.getString( 0 );
                    final String normalized = cursor.getString( 1 );
                    final String name       = cursor.getString( 2 );
                    final String photo      = cursor.getString( 3 );

                    // Prefer the normalised (E.164) form the provider computed, when present.
                    final String source = (normalized != null && !normalized.isEmpty()) ? normalized : number;
                    final String key = PhoneMatchKey.of( source );
                    if( key == null ) continue;

                    final Uri photoUri = (photo != null && !photo.isEmpty()) ? Uri.parse( photo ) : null;
                    final Entry entry = new Entry( PhoneMatchKey.digitsOf( source ),
                                                   new ContactInfo( name, photoUri ));
                    index.computeIfAbsent( key, k -> new ArrayList<>( 1 )).add( entry );
                }
            }
        } catch( Exception ex ) {
            Utils.logError( TAG, "Failed to read contacts phone table; contact names unavailable", ex );
            return Collections.emptyMap();
        }

        Timber.tag( TAG ).d( "Indexed %d contact phone rows into %d keys in %.1fms",
                             rows, index.size(), (System.nanoTime() - startedAt) / 1e6 );
        return index;
    }

    /**
     * Watches the contacts provider so an edit made elsewhere invalidates the snapshot.
     * Registered once per process; the observer intentionally outlives any single screen.
     */
    private static void registerObserver( @NonNull Context context ) {
        if( sObserverRegistered ) return;
        try {
            context.getContentResolver().registerContentObserver(
                ContactsContract.Contacts.CONTENT_URI,
                true,                                   // also notify for descendant URIs
                new ContentObserver( null ) {
                    @Override
                    public void onChange( boolean selfChange ) {
                        Timber.tag( TAG ).d( "Contacts changed; dropping index" );
                        invalidate();
                    }
                });
            sObserverRegistered = true;
        } catch( Exception ex ) {
            // Without an observer the snapshot just goes stale until the process restarts.
            Utils.logError( TAG, "Failed to observe contacts changes", ex );
        }
    }
}
