package ua.cv.westward.blocker;

/**
 * Created by Vladimir Kuts on 28.03.2026.
 */
public class AppConstants {

    private AppConstants() {
        // no-op
    }

    public static final String DATABASE_NAME     = "blocker_db";
    public static final String SHARED_PREFS_NAME = "settings";

    /* Log */
    public static final long   LOG_CLEANUP_PERIOD = 60 * 60 * 1000L;    // 1 hour
    public static final long   LOG_DEFAULT_CLEANUP_HOURS = 24L;         // 1 day

    /* Defaults */
    public static final String DEFAULT_COUNTRY_CODE = "UA";             // Ukraine country code by default
    public static final int    DEFAULT_MARK_SMS_AS_READ = 5;            // Seconds
    public static final String DEFAULT_BLOCK_CALL_ACTION = "ignore";    // Call blocking action (ignore/decline)

    public static final String TAG_SMS_ENTITY = "SmsEntity";
    public static final String TAG_CONTACT_INFO = "ContactInfo";
}
