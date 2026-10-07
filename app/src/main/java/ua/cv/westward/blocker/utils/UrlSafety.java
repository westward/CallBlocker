package ua.cv.westward.blocker.utils;

import androidx.annotation.NonNull;

import java.net.IDN;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * Local-only inspection of a URL taken from an SMS body.
 * <p>
 * Deliberately contains no Android imports and makes no network calls: everything it
 * reports is derived from the URL text itself. See the design spec for why link previews,
 * reputation lookups and unshortening were rejected.
 */
public final class UrlSafety {

    /** Things about a URL worth telling the user before they leave the app. */
    public enum Warning { EMBEDDED_CREDENTIALS, NON_ASCII_HOST, SHORTENER }

    /* ---- Result ---- */

    public static final class Result {
        /** The URL as it should be shown. Never pass this to an Intent. */
        @NonNull public final String displayUrl;
        /** The host the browser will actually resolve. Empty when the URL is unparseable. */
        @NonNull public final String host;
        /** Range of {@link #host} within {@link #displayUrl}, for emphasis. */
        public final int hostStart;
        public final int hostEnd;
        @NonNull public final EnumSet<Warning> warnings;

        private Result( @NonNull String displayUrl, @NonNull String host,
                        int hostStart, int hostEnd, @NonNull EnumSet<Warning> warnings ) {
            this.displayUrl = displayUrl;
            this.host = host;
            this.hostStart = hostStart;
            this.hostEnd = hostEnd;
            this.warnings = warnings;
        }
    }

    /* ---- API ---- */

    /**
     * Known URL shorteners. The destination is never resolved — doing so would confirm to
     * a smishing operator that the number is live and the message was opened. The list
     * will drift as new services appear; a stale entry means one missing warning, never a
     * wrong one.
     */
    private static final Set<String> SHORTENERS = Set.of(
        "bit.ly",
        "tinyurl.com",
        "t.co",
        "goo.gl",
        "ow.ly",
        "is.gd",
        "buff.ly",
        "cutt.ly",
        "rebrand.ly",
        "rb.gy",
        "t.ly",
        "shorturl.at",
        "tiny.cc",
        "lnkd.in",
        "clck.ru",
        "s.id",
        "v.gd",
        "bit.do",
        "shrtco.de",
        "short.io"
    );

    /**
     * Parses {@code url} and flags anything suspicious about it.
     * Never throws: an unparseable URL yields an empty host and no warnings.
     */
    @NonNull
    public static Result inspect( @NonNull String url ) {
        final EnumSet<Warning> warnings = EnumSet.noneOf( Warning.class );

        // Authority starts after "://" when a scheme is present, at 0 otherwise.
        final int schemeEnd = url.indexOf( "://" );
        final int authorityStart = schemeEnd < 0 ? 0 : schemeEnd + 3;
        final int authorityEnd = authorityEnd( url, authorityStart );
        final String authority = url.substring( authorityStart, authorityEnd );

        // Everything before '@' is user info the browser discards: the real target follows it.
        final int at = authority.lastIndexOf( '@' );
        if( at >= 0 ) {
            warnings.add( Warning.EMBEDDED_CREDENTIALS );
        }
        final int hostPartStart = authorityStart + at + 1;
        final String hostPart = authority.substring( at + 1 );

        final String host = stripPort( hostPart );
        if( host.isEmpty() ) {
            return new Result( url, "", 0, 0, warnings );
        }

        String displayHost = host;
        if( isNonAscii( host )) {
            warnings.add( Warning.NON_ASCII_HOST );
            displayHost = toPunycode( host );
        }

        if( isShortener( displayHost )) {
            warnings.add( Warning.SHORTENER );
        }

        // Rewrite the host in place so the user reads the punycode form, not the lookalike.
        final String displayUrl = url.substring( 0, hostPartStart )
            + displayHost
            + url.substring( hostPartStart + host.length() );

        return new Result( displayUrl, displayHost,
            hostPartStart, hostPartStart + displayHost.length(), warnings );
    }

    /* ---- Internals ---- */

    /** Index of the first character that ends the authority, or the end of the string. */
    private static int authorityEnd( @NonNull String url, int from ) {
        for( int i = from; i < url.length(); i++ ) {
            final char c = url.charAt( i );
            if( c == '/' || c == '?' || c == '#' ) return i;
        }
        return url.length();
    }

    /** Drops a ":port" suffix. Handles bracketed IPv6 literals. */
    @NonNull
    private static String stripPort( @NonNull String hostPart ) {
        if( hostPart.startsWith( "[" )) {
            final int close = hostPart.indexOf( ']' );
            return close < 0 ? hostPart : hostPart.substring( 0, close + 1 );
        }
        final int colon = hostPart.indexOf( ':' );
        return colon < 0 ? hostPart : hostPart.substring( 0, colon );
    }

    /** True when the host is not plain ASCII, or already carries a punycode label. */
    private static boolean isNonAscii( @NonNull String host ) {
        for( int i = 0; i < host.length(); i++ ) {
            if( host.charAt( i ) > 127 ) return true;
        }
        final String lower = host.toLowerCase( Locale.ROOT );
        return lower.startsWith( "xn--" ) || lower.contains( ".xn--" );
    }

    /** Converts to the ASCII form the browser will resolve, falling back to the input. */
    @NonNull
    private static String toPunycode( @NonNull String host ) {
        try {
            return IDN.toASCII( host, IDN.ALLOW_UNASSIGNED );
        } catch( IllegalArgumentException e ) {
            return host;
        }
    }

    /** Exact host match, or a subdomain of a known shortener. */
    private static boolean isShortener( @NonNull String host ) {
        final String lower = host.toLowerCase( Locale.ROOT );
        if( SHORTENERS.contains( lower )) return true;
        for( String shortener : SHORTENERS ) {
            if( lower.endsWith( "." + shortener )) return true;
        }
        return false;
    }

    private UrlSafety() {
    }
}
