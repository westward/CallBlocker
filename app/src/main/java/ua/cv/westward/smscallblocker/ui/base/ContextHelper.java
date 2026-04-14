package ua.cv.westward.smscallblocker.ui.base;

import android.content.Context;
import android.content.res.Resources;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

/**
 * Created by Vladimir Kuts on 12.04.2026.
 */
public class ContextHelper {

    private final Context context;

    public ContextHelper( Context context ) {
        this.context = context;
    }

    @NonNull
    public String getResourceName( int resId ) {
        try {
            return context.getResources().getResourceEntryName( resId );
        } catch( Resources.NotFoundException e ) {
            return "<?>";
        }
    }

    @NonNull
    public String getString( @StringRes int resId ) {
        return context.getString( resId );
    }

    @NonNull
    public String getString( @StringRes int resId, Object... formatArgs ) {
        return context.getString( resId, formatArgs );
    }
}
