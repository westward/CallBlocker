package ua.cv.westward.blocker.persistence.settings;

import androidx.annotation.NonNull;

import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.model.entity.LogLevel;
import ua.cv.westward.blocker.model.stats.StatsPeriod;
import ua.cv.westward.blocker.model.ui.ListFilter;
import ua.cv.westward.blocker.ui.main.AppScreenInfo;

/**************************************************************************
 * Settings metadata
 * A unified way to access preferences using simple get( Metadata meta ) methods.
 * Each metadata enum record contains:
 * - the shared preferences key, resources ID
 * - the preference type, should be one of boolean, int, string
 * - the default value (string representation)
 */

@SuppressWarnings({"java:S1144", "unused"})
public enum Metadata {

    COMMON_SELECTED_SCREEN ( "SELECTED_SCREEN",       AppScreenInfo.CALL_LOG.name() ),          // SMS screen is the default
    COMMON_COUNTRY_CODE    ( "COUNTRY_CODE",          AppConstants.DEFAULT_COUNTRY_CODE ),
    // Logging settings
    LOG_LEVEL              ( "LOG_LEVEL",             LogLevel.INFO.name() ),                   // INFO is the default log level
    LOG_AUTOSCROLL         ( "LOG_AUTOSCROLL",        Boolean.TRUE ),
    LOG_CLEANUP_HOURS      ( "LOG_CLEANUP_HOURS",     AppConstants.LOG_DEFAULT_CLEANUP_HOURS ),
    // Block calls settings
    BLOCK_BLACKLIST_CALLS  ( "BLACKLIST_CALLS",       Boolean.FALSE ),
    BLOCK_HIDDEN_NUMBERS   ( "BLOCK_HIDDEN",          Boolean.FALSE ),
    BLOCK_UNKNOWN_CALLERS  ( "BLOCK_UNKNOWN_CALLERS", Boolean.FALSE ),
    BLOCK_CALL_ACTION      ( "BLOCK_CALL_ACTION",     AppConstants.DEFAULT_BLOCK_CALL_ACTION ),
    // Block SMS settings
    BLOCK_BLACKLIST_SMS    ( "BLACKLIST_SMS",         Boolean.FALSE ),
    BLOCK_UNKNOWN_SENDERS  ( "BLOCK_UNKNOWN_SENDERS", Boolean.FALSE ),
    BLOCK_ALPHA_SENDERS    ( "BLOCK_ALPHA_SENDERS",   Boolean.FALSE ),
    // Notification settings
    NOTIFY_NEW_SMS         ( "NOTIFY_NEW_SMS",        Boolean.TRUE ),
    NOTIFY_BLOCKED_CALL    ( "NOTIFY_BLOCKED_CALL",   Boolean.TRUE ),
    // Stats period
    STATS_PERIOD           ( "STATS_PERIOD",          StatsPeriod.TODAY.name() ),
    // Rules sorting
    RULES_SORT_ORDER       ( "RULES_SORT_ORDER",      AppConstants.SORT_BY_DATE ),
    // List filters, independent per screen
    CALL_LOG_FILTER        ( "CALL_LOG_FILTER",       ListFilter.ALL.name() ),
    SMS_LIST_FILTER        ( "SMS_LIST_FILTER",       ListFilter.ALL.name() );

    public final String key;
    @Settings.Type
    final int type;
    final Object defaultValue;

    /**
     * Constructor with all the parameters provided.
     *
     * @param key  The shared preferences key
     * @param type A setting type
     * @param def  Default string value, cannot be null
     */
    Metadata( @NonNull String key, int type, @NonNull Object def ) {
        this.key = key;
        this.type = type;
        this.defaultValue = def;
    }

    /**
     * Make a String setting with a given name and a default non-null value.
     *
     * @param key The shared preferences key
     * @param def Default string value, cannot be null
     */
    Metadata( @NonNull String key, @NonNull String def ) {
        this.key = key;
        this.type = Settings.TYPE_STRING;
        this.defaultValue = def;
    }

    /**
     * Make a Boolean setting with a given name and a default non-null value.
     *
     * @param key The shared preferences key
     * @param def Default boolean value, cannot be null. Must be one of {@link Boolean#FALSE} or {@link Boolean#TRUE}
     */
    Metadata( @NonNull String key, @NonNull Boolean def ) {
        this.key = key;
        this.type = Settings.TYPE_BOOLEAN;
        this.defaultValue = def;
    }

    /**
     * Make an Integer setting with a given name and a default non-null value.
     *
     * @param key The shared preferences key
     * @param def Default integer value, cannot be null.
     */
    Metadata( @NonNull String key, @NonNull Integer def ) {
        this.key = key;
        this.type = Settings.TYPE_INT;
        this.defaultValue = def;
    }

    /**
     * Make an Integer setting with a given name and a default non-null value.
     *
     * @param key The shared preferences key
     * @param def Default integer value, cannot be null.
     */
    Metadata( @NonNull String key, @NonNull Long def ) {
        this.key = key;
        this.type = Settings.TYPE_LONG;
        this.defaultValue = def;
    }

    /**
     * Make a float setting with a given name and a default non-null value.
     *
     * @param key The shared preferences key
     * @param def Default float value, cannot be null.
     */
    Metadata( @NonNull String key, @NonNull Float def ) {
        this.key = key;
        this.type = Settings.TYPE_FLOAT;
        this.defaultValue = def;
    }

    // ==========================

    /**
     * @return Default value casting it to Integer
     */
    public int intDefault() {
        return (Integer) defaultValue;
    }

    public long longDefault() {
        return (Long) defaultValue;
    }

    /**
     * @return Default value casting it to Float
     */
    public float floatDefault() {
        return (Float) defaultValue;
    }

    /**
     * @return Default value casting it to Boolean
     */
    public boolean booleanDefault() {
        return (Boolean) defaultValue;
    }

    /**
     * @return Default value casting it to String
     */
    public String stringDefault() {
        return (String) defaultValue;
    }
}
