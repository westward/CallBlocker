package ua.cv.westward.blocker.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/**
 * Tests for {@link PhoneMatchKey}, the in-memory equivalent of the matching that
 * {@code ContactsContract.PhoneLookup} performs inside the Contacts provider.
 * <p>
 * PhoneLookup compares the trailing digits of a number (7 by default), which is what
 * lets a contact saved as {@code 050 123 45 67} match an incoming {@code +380501234567}.
 */
public class PhoneMatchKeyTest {

    /* ---- Normalisation: formatting must not affect the key ---- */

    @Test
    public void ignoresSeparatorsAndPunctuation() {
        assertEquals( PhoneMatchKey.of( "0501234567" ), PhoneMatchKey.of( "050 123-45-67" ));
        assertEquals( PhoneMatchKey.of( "0501234567" ), PhoneMatchKey.of( "(050) 123 45 67" ));
        assertEquals( PhoneMatchKey.of( "0501234567" ), PhoneMatchKey.of( "050.123.45.67" ));
    }

    /* ---- The whole point: local and international forms must collide ---- */

    @Test
    public void matchesLocalNumberAgainstInternationalForm() {
        assertEquals( PhoneMatchKey.of( "+380501234567" ), PhoneMatchKey.of( "0501234567" ));
    }

    @Test
    public void matchesAcrossTrunkPrefixAndCountryCode() {
        assertEquals( PhoneMatchKey.of( "+1 202 555 0143" ), PhoneMatchKey.of( "(202) 555-0143" ));
    }

    /* ---- Distinct numbers must stay distinct ---- */

    @Test
    public void doesNotMatchDifferentNumbers() {
        assertNotEquals( PhoneMatchKey.of( "0501234567" ), PhoneMatchKey.of( "0507654321" ));
    }

    @Test
    public void doesNotMatchNumbersDifferingInsideTheMatchWindow() {
        assertNotEquals( PhoneMatchKey.of( "+380501234567" ), PhoneMatchKey.of( "+380501234568" ));
    }

    /* ---- Short numbers use every digit they have ---- */

    @Test
    public void shortNumbersKeyOnAllTheirDigits() {
        assertEquals( "1234", PhoneMatchKey.of( "1234" ));
        assertNotEquals( PhoneMatchKey.of( "1234" ), PhoneMatchKey.of( "5678" ));
    }

    /* ---- Alphanumeric senders (SMS short names) key on the name ---- */

    @Test
    public void alphaSendersKeyOnNormalisedName() {
        assertEquals( PhoneMatchKey.of( "InfoSMS" ), PhoneMatchKey.of( "infosms" ));
        assertEquals( PhoneMatchKey.of( "InfoSMS" ), PhoneMatchKey.of( "  InfoSMS  " ));
        assertNotEquals( PhoneMatchKey.of( "InfoSMS" ), PhoneMatchKey.of( "SpamCo" ));
    }

    @Test
    public void alphaSenderNeverCollidesWithDigitKey() {
        // A name-derived key must live in a different namespace than a digit-derived one.
        assertNotEquals( PhoneMatchKey.of( "1234" ), PhoneMatchKey.of( "1234" ) + "x" );
        assertNotEquals( PhoneMatchKey.of( "InfoSMS" ), PhoneMatchKey.of( "1234567" ));
    }

    /* ---- Degenerate input ---- */

    @Test
    public void returnsNullForUnusableInput() {
        assertNull( PhoneMatchKey.of( null ));
        assertNull( PhoneMatchKey.of( "" ));
        assertNull( PhoneMatchKey.of( "   " ));
        assertNull( PhoneMatchKey.of( "+-()" ));
    }

    /* ---- Suffix comparison used to disambiguate index collisions ---- */

    @Test
    public void detectsWhenOneNumberIsAnExtensionOfAnother() {
        assertEquals( true,  PhoneMatchKey.isSuffixCompatible( "380501234567", "0501234567" ));
        assertEquals( true,  PhoneMatchKey.isSuffixCompatible( "0501234567", "380501234567" ));
        assertEquals( false, PhoneMatchKey.isSuffixCompatible( "380501234567", "381501234567" ));
    }
}
