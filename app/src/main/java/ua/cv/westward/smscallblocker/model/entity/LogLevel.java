package ua.cv.westward.smscallblocker.model.entity;

import android.util.Log;

import androidx.annotation.NonNull;

public enum LogLevel {

    PANIC, ERROR, WARN, INFO, DEBUG;

    @NonNull
    public static LogLevel fromString( String v ) {
        try {
            return Enum.valueOf( LogLevel.class, v );
        } catch( Exception e ) {
            return LogLevel.INFO;
        }
    }

    public static int toPriority( @NonNull LogLevel level ) {
        switch( level ) {
            case DEBUG: return Log.DEBUG;
            case WARN:  return Log.WARN;
            case ERROR: return Log.ERROR;
            case PANIC: return Log.ASSERT;
            case INFO:
            default:    return Log.INFO;
        }
    }

    @NonNull
    public static String toString( int priority ) {
        switch( priority ) {
            case Log.DEBUG:         return DEBUG.name();
            case Log.WARN:          return WARN.name();
            case Log.ERROR:         return ERROR.name();
            case Log.ASSERT:        return PANIC.name();
            case Log.INFO:
            default:                return INFO.name();
        }
    }
}
