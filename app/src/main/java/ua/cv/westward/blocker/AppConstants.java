package ua.cv.westward.blocker;

import androidx.annotation.NonNull;

/**
 * Created by Vladimir Kuts on 28.03.2026.
 */
public class AppConstants {

    private AppConstants() {
        // no-op
    }

    public static final String DATABASE_NAME     = "blocker_db";
    public static final String SHARED_PREFS_NAME = "settings";
    public static final String GOOGLE_SEARCH_URL = "https://www.google.com/search?q=";

    /* Log */
    public static final long   LOG_CLEANUP_PERIOD = 60 * 60 * 1000L;    // 1 hour
    public static final long   LOG_DEFAULT_CLEANUP_HOURS = 24L;         // 1 day

    /* Call log */
    public static final int CALL_LOG_MAX_ENTRIES = 1000;

    /* Defaults */
    public static final String DEFAULT_COUNTRY_CODE = "UA";             // Ukraine country code by default
    public static final int    DEFAULT_MARK_SMS_AS_READ = 2;            // Seconds
    public static final String DEFAULT_BLOCK_CALL_ACTION = "reject";    // Call blocking action (ignore/reject)

    /* Activity arguments */

    public static final String TAG_TARGET_SCREEN = withAppId("Screen");

    /* Fragments arguments */
    public static final String TAG_SMS_ENTITY = "SmsEntity";
    public static final String TAG_CONTACT_INFO = "ContactInfo";

    /* Sort Order constants */
    public static final String SORT_BY_DATE = "date";
    public static final String SORT_BY_NUMBER = "number";

    @NonNull
    @SuppressWarnings("SameParameterValue")
    private static String withAppId( @NonNull String name ) {
        return BuildConfig.APPLICATION_ID + "." + name;
    }
}
