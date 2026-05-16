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
    CALL_LOG   ( R.id.nav_call_log,     R.id.action_to_call_log,  true,  false ),
    SMS_LIST   ( R.id.nav_sms_list,     R.id.action_to_sms_list,  true,  false ),
    BLACKLIST  ( R.id.nav_blacklist,    R.id.action_to_blacklist, true,  false ),
    STATS      ( R.id.nav_stats,        R.id.action_to_stats,     true,  false ),
    SMS_DETAIL ( R.id.nav_sms_detail,   R.integer.action_none,    false, true  ),
    SETTINGS   ( R.id.nav_settings,     R.integer.action_none,    false, false ),
    LOG        ( R.id.nav_log,          R.integer.action_none,    false, false ),
    ABOUT      ( R.id.nav_about,        R.integer.action_none,    false, false ),
    LICENSES   ( R.id.nav_licenses,     R.integer.action_none,    false, false ),
    DEDICATION ( R.id.nav_dedication,   R.integer.action_none,    false, false ),
    DUMMY      ( R.integer.action_none, R.integer.action_none,    false, false );

    public final int screenId;
    public final int navActionId;
    public final boolean topLevel;
    public final boolean showToolbarIcon;

    AppScreenInfo( int screenId, int navActionId, boolean topLevel, boolean showToolbarIcon ) {
        this.screenId = screenId;
        this.navActionId = navActionId;
        this.topLevel = topLevel;
        this.showToolbarIcon = showToolbarIcon;
    }

    @NonNull
    public static AppScreenInfo getByScreenId( int id ) {
        for( AppScreenInfo item : values() ) {
            if( item.screenId == id ) {
                return item;
            }
        }
        return DUMMY;
    }

    @NonNull
    public static AppScreenInfo getByKey( @NonNull String key ) {
        return EnumUtils.getEnum( AppScreenInfo.class, key, CALL_LOG );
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
}
