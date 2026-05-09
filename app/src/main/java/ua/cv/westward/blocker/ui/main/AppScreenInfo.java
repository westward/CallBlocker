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
public enum AppScreenInfo {
    SMS_LIST   ( R.id.nav_sms_list,  "sms_list",  true, false ),
    BLACKLIST  ( R.id.nav_blacklist, "blacklist", true, false ),
    CALL_LOG   ( R.id.nav_call_log,  "call_log",  true, false ),
    SMS_DETAIL ( R.id.nav_sms_detail,"sms_detail",false,true  ),
    SETTINGS   ( R.id.nav_settings,  "settings",  false,false ),
    LOG        ( R.id.nav_log,       "log",       false,false ),
    DUMMY      ( -1,          "dummy",     false,false );

    public final int screenId;
    public final String screenKey;
    public final boolean topLevel;
    public final boolean showTrailingIcon;

    AppScreenInfo( int screenId, String screenKey, boolean topLevel, boolean showTrailingIcon ) {
        this.screenId = screenId;
        this.screenKey = screenKey;
        this.topLevel = topLevel;
        this.showTrailingIcon = showTrailingIcon;
    }

    /**
     * Get screen ID by its key. If key is not found, returns SMS_LIST screen ID as default.
     * @param key Screen key to look up.
     * @return Screen ID corresponding to the given key.
     */
    public static int getIdByKey( @NonNull String key ) {
        for( AppScreenInfo item : values() ) {
            if( item.screenKey.equals( key ) ) {
                return item.screenId;
            }
        }
        return R.id.nav_sms_list;
    }

    /**
     * Get screen key by its ID. If ID is not found, returns SMS_LIST screen key as default.
     * @param id Screen ID to look up.
     * @return Screen key corresponding to the given ID.
     */
    @NonNull
    public static String getKeyById( int id ) {
        for( AppScreenInfo item : values() ) {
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
        return EnumUtils.getEnumList( AppScreenInfo.class ).stream()
           .filter( screen -> screen.topLevel )
           .mapToInt( screen -> screen.screenId )
           .toArray();
    }

    /**
     * Check if the given screen ID corresponds to a top-level screen.
     * @param id Screen ID to check.
     * @return True if the ID corresponds to a top-level screen, false otherwise.
     */
    public static boolean isTopLevelId( int id ) {
        return EnumUtils.getEnumList( AppScreenInfo.class ).stream()
           .filter( screen -> screen.topLevel )
           .anyMatch( screen -> screen.screenId == id );
    }

    @NonNull
    public static AppScreenInfo getById( int id ) {
        for( AppScreenInfo item : values() ) {
            if( item.screenId == id ) {
                return item;
            }
        }
        return DUMMY;
    }
}
