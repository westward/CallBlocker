package ua.cv.westward.smscallblocker.persistence.settings;

import android.content.SharedPreferences;

import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.HashMap;
import java.util.Map;

import javax.inject.Inject;
import javax.inject.Singleton;

import ua.cv.westward.smscallblocker.utils.Utils;

/**
 * A convenient way to work with shared preferences.
 * Created by Vladimir Kuts on 24.02.2021.
 */
@SuppressWarnings("unused")
@Singleton
public class Settings {

    private static final String TAG = "Settings";

    /**
     * Available settings types.
     */

    @Retention( RetentionPolicy.SOURCE )
    @IntDef( {Settings.TYPE_BOOLEAN, Settings.TYPE_INT, Settings.TYPE_LONG, Settings.TYPE_STRING, Settings.TYPE_FLOAT} )
    public @interface Type {}

    public static final int TYPE_BOOLEAN     = 0;
    public static final int TYPE_INT         = 1;
    public static final int TYPE_LONG        = 2;
    public static final int TYPE_STRING      = 3;
    public static final int TYPE_FLOAT       = 4;

    /**
     * Settings
     */

    private final SharedPreferences prefs;
    private final SharedPreferences.Editor editor;
    private boolean importCommitFlag;

    @Inject
    public Settings( @NonNull SharedPreferences prefs ) {
        this.prefs = prefs;
        this.editor = prefs.edit();
    }

    /* The Settings public API */

    /**
     * Checks does the preference is already persists or not.
     * @param meta The preference metadata to check.
     * @return True when the value is already stored, false otherwise.
     */
    public boolean contains( @NonNull Metadata meta ) {
        return prefs.contains( meta.key );
    }

    /**
     * Get a value as boolean for the given setting metadata from SharedPreferences.
     * @param meta Setting metadata
     * @return boolean value of a given setting
     */
    public boolean getBoolean( @NonNull Metadata meta ) {
        if( meta.type == TYPE_BOOLEAN ) {
            try {
                return prefs.getBoolean( meta.key, meta.booleanDefault() );
            } catch( Exception ex ) {
                return meta.booleanDefault();
            }
        } else {
            throw new IllegalStateException( String.format( "Option %s has no boolean type", meta.key ));
        }
    }

    /**
     * Get a value as float for the given setting metadata from SharedPreferences.
     * @param meta Setting metadata
     * @return integer value of a given setting
     */
    public float getFloat( @NonNull Metadata meta ) {
        if( meta.type == TYPE_FLOAT ) {
            try {
                return prefs.getFloat( meta.key, meta.floatDefault() );
            } catch( Exception ex ) {
                return meta.floatDefault();
            }
        } else {
            throw new IllegalStateException( String.format( "Option %s has no float type", meta.key ));
        }
    }

    /**
     * Get a value as int for the given setting metadata from SharedPreferences.
     * @param meta Setting metadata
     * @return integer value of a given setting
     */
    public int getInt( @NonNull Metadata meta ) {
        if( meta.type == TYPE_INT ) {
            try {
                return prefs.getInt( meta.key, meta.intDefault() );
            } catch( Exception ex ) {
                return meta.intDefault();
            }
        } else {
            throw new IllegalStateException( String.format( "Option %s has no integer type", meta.key ));
        }
    }

    public long getLong( @NonNull Metadata meta ) {
        if( meta.type == TYPE_LONG ) {
            try {
                return prefs.getLong( meta.key, meta.longDefault() );
            } catch( Exception ex ) {
                return meta.longDefault();
            }
        } else {
            throw new IllegalStateException( String.format( "Option %s has no long type", meta.key ));
        }
    }

    @Nullable
    public static Metadata getMetadata( String key ) {
        if( key != null ) {
            for( Metadata meta : Metadata.values() ) {
                if( meta.key.equals( key )) {
                    return meta;
                }
            }
        }
        return null;
    }

    /**
     * Get a value as a simple String for the given setting metadata from Android SharedPreferences.
     * @param meta Setting metadata
     * @return string value of a given setting. Returned value cannot be null
     */
    public String getString( @NonNull Metadata meta ) {
        if( meta.type == TYPE_STRING ) {
            try {
                return prefs.getString( meta.key, meta.stringDefault() );
            } catch( Exception ex ) {
                return meta.stringDefault();
            }
        } else {
            throw new IllegalStateException( String.format( "Option %s has no string type", meta.key ));
        }
    }

    void importApply() {
        if( importCommitFlag ) {
            importCommitFlag = false;
            editor.apply();
        }
    }

    void importOption( @NonNull Metadata meta, @NonNull Object value ) {
        switch( meta.type ) {
            case TYPE_BOOLEAN:
                editor.putBoolean( meta.key, (boolean) value );
                break;
            case TYPE_INT:
                editor.putInt( meta.key, (int) value );
                break;
            case TYPE_LONG:
                editor.putLong( meta.key, (long) value );
                break;
            case TYPE_STRING:
                editor.putString( meta.key, (String) value );
                break;
            case TYPE_FLOAT:
                editor.putFloat( meta.key, (float) value );
                break;
            default:
                // Do nothing
        }
        importCommitFlag = true;
    }

    @NonNull
    public Map<String,Object> rawCopyOf() {
        final Metadata[] values = Metadata.values();
        final Map<String, Object> result = new HashMap<>( values.length );
        try {
            final Map<String, ?> rawPrefs = prefs.getAll();
            for( Metadata meta : values ) {
                result.put( meta.key, rawPrefs.get( meta.key ));
            }
        } catch( Exception ex ) {
            Utils.logError( TAG, "Failed to get raw copy of settings", ex );
        }
        return result;
    }

    public void remove( @NonNull Metadata meta ) {
        editor.remove( meta.key ).apply();
    }

    public void setBoolean( @NonNull Metadata meta, boolean value ) {
        if( meta.type == TYPE_BOOLEAN ) {
            editor.putBoolean( meta.key, value ).apply();
        } else {
            throw new IllegalStateException( String.format( "The preference %s has no boolean type", meta.key ));
        }
    }

    public void setFloat( @NonNull Metadata meta, float value ) {
        if( meta.type == TYPE_FLOAT ) {
            editor.putFloat( meta.key, value ).apply();
        } else {
            throw new IllegalStateException( String.format( "The preference %s has no float type", meta.key ));
        }
    }

    /**
     * For the given setting metadata stores an int-value into Android SharedPreferences.
     * @param meta Setting metadata
     * @param value A value to be saved
     */
    public void setInt( @NonNull Metadata meta, int value ) {
        if( meta.type == TYPE_INT) {
            editor.putInt( meta.key, value ).apply();
        } else {
            throw new IllegalStateException( String.format( "The preference %s has no int type", meta.key ));
        }
    }

    public void setLong( @NonNull Metadata meta, long value ) {
        if( meta.type == TYPE_LONG ) {
            editor.putLong( meta.key, value ).apply();
        } else {
            throw new IllegalStateException( String.format( "The preference %s has no long type", meta.key ));
        }
    }

    /**
     * For the given setting metadata stores a string-value into Android SharedPreferences.
     * @param meta Setting metadata
     * @param value A value to be saved
     */
    public void setString( @NonNull Metadata meta, String value ) {
        if( meta.type == TYPE_STRING ) {
            if( value == null ) value = "";
            editor.putString( meta.key, value ).apply();
        } else {
            throw new IllegalStateException( String.format( "The preference %s has no string type", meta.key ));
        }
    }
}
