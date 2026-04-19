package ua.cv.westward.smscallblocker.ui.base;

import android.content.Context;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import java.io.FileNotFoundException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;
import ua.cv.westward.smscallblocker.R;

/**
 * Created by Vladimir Kuts on 12.04.2026.
 */
@Singleton
public class ContextHelper {

    private final Context context;
    private final Set<Integer> suppressedUIEvents;

    @Inject
    public ContextHelper( @ApplicationContext Context context ) {
        this.context = context;
        this.suppressedUIEvents = makeSuppressedUIEvents();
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

    @NonNull
    public Set<Integer> getSuppressedUIEvents() {
        return suppressedUIEvents;
    }

    @NonNull
    public String makeEnabledDisabledMsg( @StringRes int resId, boolean enabled ) {
        String formatArg = context.getString( enabled ? R.string.common_enabled : R.string.common_disabled );
        return context.getString( resId, formatArg );
    }

    @NonNull
    public ParcelFileDescriptor openFileDescriptor( @NonNull Uri uri ) throws FileNotFoundException {
        final ParcelFileDescriptor pfd = context.getContentResolver().openFileDescriptor( uri, "w" );
        if( pfd != null ) {
            return pfd;
        } else {
            throw new FileNotFoundException( "Unable to open file descriptor for URI: " + uri );
        }
    }

    /* Internal */

    @NonNull
    private Set<Integer> makeSuppressedUIEvents() {
        try( TypedArray ta = context.getResources().obtainTypedArray( R.array.no_log_actions )) {
            final Set<Integer> set = new HashSet<>();
            for( int i = 0; i < ta.length(); i++ ) {
                int id = ta.getResourceId( i, 0 );
                if( id != 0 ) set.add( id );
            }
            return set;
        } catch( Resources.NotFoundException e ) {
            return Collections.emptySet();
        }
    }
}
