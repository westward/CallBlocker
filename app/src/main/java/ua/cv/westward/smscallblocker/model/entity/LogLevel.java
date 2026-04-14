package ua.cv.westward.smscallblocker.model.entity;

import android.util.Log;

import androidx.annotation.NonNull;

public enum LogLevel {
    PANIC, ERROR, WARN, INFO, DEBUG;

    @NonNull
    public static LogLevel toLevel( int priority ) {
        switch( priority ) {
            case Log.VERBOSE:
            case Log.DEBUG:         return DEBUG;
            case Log.WARN:          return WARN;
            case Log.ERROR:         return ERROR;
            case Log.ASSERT:        return PANIC;
            case Log.INFO:
            default:                return INFO;
        }
    }

    @NonNull
    public static LogLevel toLevel( String v ) {
        try {
            return Enum.valueOf( LogLevel.class, v );
        } catch( Exception e ) {
            return LogLevel.INFO;
        }
    }
}
