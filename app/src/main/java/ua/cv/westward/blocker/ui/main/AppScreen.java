package ua.cv.westward.blocker.ui.main;

import androidx.annotation.NonNull;

import org.apache.commons.lang3.EnumUtils;

import ua.cv.westward.blocker.R;

/**
 * Top level app screens and its metadata.
 * Each screen has a unique ID and a key for storing the last selected screen in app Settings.
 * <p>
 * Created by Vladimir Kuts on 25.04.2026.
 */
public enum AppScreen {
    SMS_LIST  ( R.id.nav_sms_list,  "sms_list",  true ),
    BLACKLIST ( R.id.nav_blacklist, "blacklist", true ),
    CALL_LOG  ( R.id.nav_call_log,  "call_log",  true );

    public final int screenId;
    public final String screenKey;
    public final boolean isTopLevel;

    AppScreen( int screenId, String screenKey, boolean isTopLevel ) {
        this.screenId = screenId;
        this.screenKey = screenKey;
        this.isTopLevel = isTopLevel;
    }

    /**
     * Get screen ID by its key. If key is not found, returns SMS_LIST screen ID as default.
     * @param key Screen key to look up.
     * @return Screen ID corresponding to the given key.
     */
    public static int getIdByKey( @NonNull String key ) {
        final AppScreen item = EnumUtils.getEnum( AppScreen.class, key, SMS_LIST );
        return item.screenId;
    }

    /**
     * Get screen key by its ID. If ID is not found, returns SMS_LIST screen key as default.
     * @param id Screen ID to look up.
     * @return Screen key corresponding to the given ID.
     */
    @NonNull
    public static String getKeyById( int id ) {
        for( AppScreen item : values() ) {
            if( item.screenId == id ) {
                return item.screenKey;
            }
        }
        return SMS_LIST.screenKey;
    }

    /**
     * Get an array of screen IDs for all top-level screens.
     * @return Array of screen IDs for top-level screens.
     */
    @NonNull
    public static int[] getTopLevelIds() {
        return EnumUtils.getEnumList( AppScreen.class ).stream()
           .filter( screen -> screen.isTopLevel )
           .mapToInt( screen -> screen.screenId )
           .toArray();
    }

    /**
     * Check if the given screen ID corresponds to a top-level screen.
     * @param id Screen ID to check.
     * @return True if the ID corresponds to a top-level screen, false otherwise.
     */
    public static boolean isTopLevelId( int id ) {
        return EnumUtils.getEnumList( AppScreen.class ).stream()
           .filter( screen -> screen.isTopLevel )
           .anyMatch( screen -> screen.screenId == id );
    }
}
