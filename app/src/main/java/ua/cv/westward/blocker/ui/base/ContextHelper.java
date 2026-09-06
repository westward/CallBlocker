package ua.cv.westward.blocker.ui.base;

import android.content.Context;
import android.content.res.Resources;
import android.content.res.TypedArray;

import androidx.annotation.NonNull;
import androidx.annotation.PluralsRes;
import androidx.annotation.StringRes;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;
import ua.cv.westward.blocker.R;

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
    public String getQuantityString( @PluralsRes int resId, int quantity, Object... formatArgs ) {
        return context.getResources().getQuantityString( resId, quantity, formatArgs );
    }

    @NonNull
    public Set<Integer> getSuppressedUIEvents() {
        return suppressedUIEvents;
    }

    @NonNull
    public <T> T getWithContext( @NonNull Function<Context, T> provider ) {
        return provider.apply( context );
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
