package ua.cv.westward.blocker.utils;

import android.Manifest;
import android.content.Context;
import android.os.Build;

import androidx.annotation.NonNull;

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

    /**
     * Checks if the Notification Listener Service permission is granted for this app.
     * Note: This is a system-level "Special Access" permission that requires user manual action.
     */
    public static boolean isNotificationListenerEnabled( @NonNull Context context ) {
        final String pkgName = context.getPackageName();
        final String flat = android.provider.Settings.Secure.getString(
            context.getContentResolver(), "enabled_notification_listeners" );
        if( flat != null ) {
            final String[] names = flat.split( ":" );
            for( String name : names ) {
                final android.content.ComponentName cn = android.content.ComponentName.unflattenFromString( name );
                if( cn != null && pkgName.equals( cn.getPackageName() )) return true;
            }
        }
        return false;
    }
}
