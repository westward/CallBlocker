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

    public static final long   LOG_CLEANUP_PERIOD = 60 * 60 * 1000L;              // 1 hour
    public static final long   LOG_DEFAULT_CLEANUP_HOURS = 24L;                   // 1 day

    public static final String DEFAULT_COUNTRY_CODE = "UA";                       // Ukraine country code by default

    public static final String TAG_SMS_SENDER = "Sender";
}
