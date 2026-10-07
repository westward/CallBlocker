package ua.cv.westward.blocker.utils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;

/**
 * Derives a stable hash-map key that lets a phone number be matched in memory the same way
 * {@code ContactsContract.PhoneLookup} matches it inside the Contacts provider.
 * <p>
 * PhoneLookup compares the <em>trailing</em> digits of two numbers rather than the whole
 * string, which is what allows a contact saved as {@code 050 123 45 67} to be found from an
 * incoming {@code +380501234567}. Reproducing that rule locally means a single bulk read of
 * the contacts phone table can replace one provider query per row.
 *
 * @see ContactsIndex
 */
public final class PhoneMatchKey {

    /**
     * Number of trailing digits compared when matching two numbers. Mirrors the Contacts
     * provider's {@code MIN_MATCH} default, which is 7 on all current Android builds.
     */
    public static final int MIN_MATCH_DIGITS = 7;

    /** Prefix marking a key derived from an alphanumeric sender name rather than digits. */
    private static final char NAME_KEY_PREFIX = '@';

    private PhoneMatchKey() {}

    /**
     * Returns the match key for {@code number}, or {@code null} if it contains nothing usable.
     * <p>
     * Numbers key on their last {@value #MIN_MATCH_DIGITS} digits (or all of them, when
     * shorter). Senders that carry no digits at all — SMS short names such as {@code InfoSMS}
     * — key on their upper-cased name in a separate namespace, so a name can never collide
     * with a digit key.
     */
    @Nullable
    public static String of( @Nullable String number ) {
        if( number == null ) return null;

        final int length = number.length();
        final StringBuilder digits = new StringBuilder( length );
        for( int i = 0; i < length; i++ ) {
            final char c = number.charAt( i );
            if( c >= '0' && c <= '9' ) digits.append( c );
        }

        if( digits.length() == 0 ) {
            // No digits: treat it as an alphanumeric sender if there is any letter to key on.
            final String trimmed = number.trim();
            return trimmed.isEmpty() || !hasLetter( trimmed )
                ? null
                : NAME_KEY_PREFIX + trimmed.toUpperCase( Locale.ROOT );
        }

        final int digitCount = digits.length();
        return digitCount <= MIN_MATCH_DIGITS
            ? digits.toString()
            : digits.substring( digitCount - MIN_MATCH_DIGITS );
    }

    /**
     * Returns the digits of {@code number} with everything else stripped out, for the
     * full-length comparison used to disambiguate two contacts that share a match key.
     */
    @NonNull
    public static String digitsOf( @Nullable String number ) {
        if( number == null ) return "";
        final StringBuilder digits = new StringBuilder( number.length() );
        for( int i = 0; i < number.length(); i++ ) {
            final char c = number.charAt( i );
            if( c >= '0' && c <= '9' ) digits.append( c );
        }
        return digits.toString();
    }

    /**
     * Returns {@code true} when two digit strings could denote the same subscriber, i.e. when
     * the shorter one is a suffix of the longer one ({@code 0501234567} vs
     * {@code 380501234567}). Used to pick the right contact when several share a match key.
     */
    public static boolean isSuffixCompatible( @NonNull String digitsA, @NonNull String digitsB ) {
        final String longer  = digitsA.length() >= digitsB.length() ? digitsA : digitsB;
        final String shorter = digitsA.length() >= digitsB.length() ? digitsB : digitsA;
        return !shorter.isEmpty() && longer.endsWith( shorter );
    }

    private static boolean hasLetter( @NonNull String value ) {
        for( int i = 0; i < value.length(); i++ ) {
            if( Character.isLetter( value.charAt( i ))) return true;
        }
        return false;
    }
}
