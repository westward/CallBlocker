
package ua.cv.westward.blocker.utils;

import static org.apache.commons.lang3.StringUtils.capitalize;

import android.content.Context;
import android.os.Build;
import android.text.Editable;
import android.util.TypedValue;
import android.widget.EditText;

import androidx.annotation.AttrRes;
import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;

import org.apache.commons.lang3.StringUtils;

import io.reactivex.exceptions.CompositeException;
import timber.log.Timber;

public final class Utils {

    /**
     * Converts dp (density-independent pixels) to pixels.
     */
    public static int dpToPx( @NonNull Context context, int dp ) {
        return Math.round( dp * context.getResources().getDisplayMetrics().density );
    }

    @NonNull
    public static String getDeviceName() {
        String manufacturer = Build.MANUFACTURER != null ? Build.MANUFACTURER : "Unknown manufacturer";
        String model = Build.MODEL != null ? Build.MODEL : "Unknown model";
        if( model.startsWith( manufacturer )) {
            return capitalize( model );
        } else {
            return capitalize( manufacturer ) + " " + model;
        }
    }

    public static String getValue( @NonNull EditText editText ) {
        final Editable editable = editText.getText();
        return editable != null ? editable.toString().trim() : StringUtils.EMPTY;
    }

    public static void logError( @NonNull String tag, @NonNull String prefix, @NonNull Throwable ex ) {
        if( ex instanceof CompositeException ) {
            for( Throwable throwable : ((CompositeException) ex).getExceptions() ) {
                logFormattedError( tag, prefix, throwable );
            }
        } else {
            logFormattedError( tag, prefix, ex );
        }
    }

    public static void logError( @NonNull String tag, @NonNull String message, @NonNull Throwable ex, Object... args ) {
        final String msg = String.format( message, args );
        logError( tag, msg, ex );
    }

    public static void logFormattedError( @NonNull String tag, @NonNull String prefix, @NonNull Throwable ex ) {
        String msg = ex.getMessage();
        if( msg == null && ex.getCause() != null ) {
            msg = ex.getCause().toString();
        }
        Timber.tag( tag ).e( "%s: (%s) %s", prefix, ex.getClass().getSimpleName(), msg );
    }

    /**
     * Resolves a color attribute to a color integer.
     */
    @ColorInt
    public static int resolveColor( @NonNull Context context, @AttrRes int attr ) {
        final TypedValue typedValue = new TypedValue();
        if( context.getTheme().resolveAttribute( attr, typedValue, true ) ) {
            return typedValue.data;
        }
        return 0;
    }
}
