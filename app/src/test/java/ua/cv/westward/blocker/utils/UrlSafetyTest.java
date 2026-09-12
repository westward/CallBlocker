package ua.cv.westward.blocker.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Tests for {@link UrlSafety}. Pure JUnit — {@code UrlSafety} has no Android imports.
 */
public class UrlSafetyTest {

    /** The substring the dialog will emphasise. */
    private static String emphasised( UrlSafety.Result r ) {
        return r.displayUrl.substring( r.hostStart, r.hostEnd );
    }

    /* ---- Parsing ---- */

    @Test
    public void plainUrl() {
        final UrlSafety.Result r = UrlSafety.inspect( "https://example.com/path?q=1" );
        assertEquals( "example.com", r.host );
        assertEquals( "example.com", emphasised( r ));
        assertEquals( "https://example.com/path?q=1", r.displayUrl );
        assertTrue( r.warnings.isEmpty() );
    }

    @Test
    public void wwwSubdomainIsPartOfTheHost() {
        final UrlSafety.Result r = UrlSafety.inspect( "http://www.example.com" );
        assertEquals( "www.example.com", r.host );
        assertEquals( "www.example.com", emphasised( r ));
    }

    @Test
    public void lookalikeSubdomain_emphasisCoversTheWholeHost() {
        // Must NOT stop at "paypal.com" — that is the trick this defends against.
        final UrlSafety.Result r = UrlSafety.inspect( "https://paypal.com.secure-login.tk/verify" );
        assertEquals( "paypal.com.secure-login.tk", r.host );
        assertEquals( "paypal.com.secure-login.tk", emphasised( r ));
    }

    @Test
    public void lookalikeInPath_isOutsideTheEmphasis() {
        final UrlSafety.Result r = UrlSafety.inspect( "https://evil.tk/paypal.com/login" );
        assertEquals( "evil.tk", r.host );
        assertEquals( "evil.tk", emphasised( r ));
    }

    @Test
    public void portIsExcludedFromTheHost() {
        final UrlSafety.Result r = UrlSafety.inspect( "https://example.com:8443/x" );
        assertEquals( "example.com", r.host );
        assertEquals( "example.com", emphasised( r ));
    }

    @Test
    public void underscoreInHost_doesNotBreakParsing() {
        // java.net.URI.getHost() returns null here. This is why parsing is hand-rolled.
        final UrlSafety.Result r = UrlSafety.inspect( "https://host_name.example.com/x" );
        assertEquals( "host_name.example.com", r.host );
    }

    @Test
    public void schemeIsOptional() {
        final UrlSafety.Result r = UrlSafety.inspect( "www.example.com" );
        assertEquals( "www.example.com", r.host );
        assertEquals( 0, r.hostStart );
    }

    @Test
    public void fragmentEndsTheAuthority() {
        final UrlSafety.Result r = UrlSafety.inspect( "https://example.com#top" );
        assertEquals( "example.com", r.host );
    }

    /* ---- Malformed input never throws ---- */

    @Test
    public void emptyString() {
        final UrlSafety.Result r = UrlSafety.inspect( "" );
        assertEquals( "", r.host );
        assertEquals( 0, r.hostStart );
        assertEquals( 0, r.hostEnd );
        assertTrue( r.warnings.isEmpty() );
    }

    @Test
    public void schemeOnly() {
        final UrlSafety.Result r = UrlSafety.inspect( "https://" );
        assertEquals( "", r.host );
        assertEquals( "https://", r.displayUrl );
    }

    @Test
    public void garbage() {
        final UrlSafety.Result r = UrlSafety.inspect( "::::" );
        assertEquals( "", r.host );
        assertTrue( r.warnings.isEmpty() );
    }

    /* ---- EMBEDDED_CREDENTIALS ---- */

    @Test
    public void embeddedCredentials_hostIsWhatFollowsTheAtSign() {
        final UrlSafety.Result r = UrlSafety.inspect( "https://apple.com@evil.tk/x" );
        assertEquals( "evil.tk", r.host );
        assertEquals( "evil.tk", emphasised( r ));
        assertTrue( r.warnings.contains( UrlSafety.Warning.EMBEDDED_CREDENTIALS ));
    }

    @Test
    public void noAtSign_noCredentialsWarning() {
        final UrlSafety.Result r = UrlSafety.inspect( "https://example.com/a@b" );
        assertTrue( r.warnings.isEmpty() );
    }

    /* ---- NON_ASCII_HOST ---- */

    @Test
    public void nonAsciiHost_isShownAsPunycode() {
        // Cyrillic 'а' (U+0430) followed by "pple.com".
        final UrlSafety.Result r = UrlSafety.inspect( "https://аpple.com/x" );
        assertTrue( r.warnings.contains( UrlSafety.Warning.NON_ASCII_HOST ));
        // Assert the shape, not a hand-computed punycode value.
        assertTrue( "expected an xn-- host, got " + r.host, r.host.startsWith( "xn--" ));
        assertTrue( r.displayUrl.contains( r.host ));
        assertEquals( r.host, emphasised( r ));
        for( int i = 0; i < r.displayUrl.length(); i++ ) {
            assertTrue( "displayUrl must be ASCII", r.displayUrl.charAt( i ) < 128 );
        }
    }

    @Test
    public void punycodeWrittenDirectly_isStillFlagged() {
        final UrlSafety.Result r = UrlSafety.inspect( "https://xn--pple-43d.com" );
        assertTrue( r.warnings.contains( UrlSafety.Warning.NON_ASCII_HOST ));
    }

    @Test
    public void asciiHost_isNotFlagged() {
        final UrlSafety.Result r = UrlSafety.inspect( "https://example.com" );
        assertTrue( r.warnings.isEmpty() );
    }

    /* ---- SHORTENER ---- */

    @Test
    public void knownShortener() {
        final UrlSafety.Result r = UrlSafety.inspect( "https://bit.ly/abc" );
        assertTrue( r.warnings.contains( UrlSafety.Warning.SHORTENER ));
    }

    @Test
    public void shortenerWithSubdomain() {
        final UrlSafety.Result r = UrlSafety.inspect( "https://www.bit.ly/abc" );
        assertTrue( r.warnings.contains( UrlSafety.Warning.SHORTENER ));
    }

    @Test
    public void shortenerMatchIsLabelBoundaryOnly() {
        // "notbit.ly" must not match "bit.ly".
        final UrlSafety.Result r = UrlSafety.inspect( "https://notbit.ly/abc" );
        assertTrue( r.warnings.isEmpty() );
    }

    @Test
    public void shortenerIsCaseInsensitive() {
        final UrlSafety.Result r = UrlSafety.inspect( "https://BIT.LY/abc" );
        assertTrue( r.warnings.contains( UrlSafety.Warning.SHORTENER ));
    }

    /* ---- Combined ---- */

    @Test
    public void warningsAccumulate() {
        final UrlSafety.Result r = UrlSafety.inspect( "https://apple.com@bit.ly/x" );
        assertEquals( 2, r.warnings.size() );
        assertTrue( r.warnings.contains( UrlSafety.Warning.EMBEDDED_CREDENTIALS ));
        assertTrue( r.warnings.contains( UrlSafety.Warning.SHORTENER ));
    }
}
