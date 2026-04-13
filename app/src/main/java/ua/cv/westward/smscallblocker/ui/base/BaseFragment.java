package ua.cv.westward.smscallblocker.ui.base;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.snackbar.Snackbar;

import timber.log.Timber;
import ua.cv.westward.smscallblocker.R;

/**
 * Created by Vladimir Kuts on 29.03.2026.
 */
public class BaseFragment extends Fragment {

    protected void safeStartActivity( @NonNull Intent intent ) {
        // resolveActivity() may return null on Android 11+ (API 30+) due to Package Visibility
        // restrictions even when the target app is installed. Additionally, even a non-null result
        // from resolveActivity() is no guarantee that startActivity() will succeed (race conditions,
        // component disabled at runtime, etc.), so we always guard with a single try/catch.
        try {
            startActivity( intent );
        } catch( ActivityNotFoundException e ) {
            final String tag = getTag() != null ? getTag() : "BaseFragment";
            Timber.tag( tag ).w("No activity found for intent %s (%s)", intent.getAction(), intent.getData() );
            showSnackbar( R.string.no_activity_for_intent, R.color.snackbar_error );    //fixme ? remove snackbar ?
        }
    }

    protected void showSnackbar( @StringRes int msgId ) {
        final View rootView = requireActivity().findViewById( R.id.root_coordinator_layout );
        if( rootView != null ) {
            showLiftedSnackbar( Snackbar.make( rootView, msgId, Snackbar.LENGTH_SHORT ));
        }
    }

    protected void showSnackbar( @StringRes int msgId, @ColorRes int colorRes ) {
        final View rootView = requireActivity().findViewById( R.id.root_coordinator_layout );
        if( rootView != null ) {
            final Snackbar snackbar = Snackbar.make( rootView, msgId, Snackbar.LENGTH_SHORT );
            snackbar.setBackgroundTint( ContextCompat.getColor( requireActivity(), colorRes ));
            showLiftedSnackbar( snackbar );
        }
    }

    protected void showSnackbar( @NonNull String message ) {
        final View rootView = requireActivity().findViewById( R.id.root_coordinator_layout );
        if( rootView != null ) {
            showLiftedSnackbar( Snackbar.make( rootView, message, Snackbar.LENGTH_SHORT ));
        }
    }

    /**
     * Shows the Snackbar and moves it up by 64dp to avoid overlapping with the bottom navigation bar.
     * @param snackbar The Snackbar to show.
     */
    protected void showLiftedSnackbar( @NonNull Snackbar snackbar ) {
        final View snackbarView = snackbar.getView();
        final ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) snackbarView.getLayoutParams();
        params.bottomMargin += (int) (64 * snackbarView.getResources().getDisplayMetrics().density);
        snackbarView.setLayoutParams( params );
        snackbar.show();
    }
}
