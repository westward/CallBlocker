package ua.cv.westward.blocker.utils;

import android.Manifest;
import android.os.Build;

public final class PermissionUtils {

    private PermissionUtils() {}

    public static final String[] REQUIRED_PERMISSIONS;

    /**
     * Optional permissions that improve the user experience but are not required for core
     * blocking functionality. The app must remain fully functional if these are denied.
     */
    public static final String[] OPTIONAL_PERMISSIONS = new String[] {
            Manifest.permission.READ_CONTACTS
    };

    static {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            REQUIRED_PERMISSIONS = new String[] {
                    Manifest.permission.RECEIVE_SMS,
                    Manifest.permission.READ_SMS,
                    Manifest.permission.READ_PHONE_STATE,
                    Manifest.permission.READ_CALL_LOG,
                    Manifest.permission.ANSWER_PHONE_CALLS,
                    Manifest.permission.POST_NOTIFICATIONS
            };
        } else {
            REQUIRED_PERMISSIONS = new String[] {
                    Manifest.permission.RECEIVE_SMS,
                    Manifest.permission.READ_SMS,
                    Manifest.permission.READ_PHONE_STATE,
                    Manifest.permission.READ_CALL_LOG,
                    Manifest.permission.ANSWER_PHONE_CALLS
            };
        }
    }
}
