package ua.cv.westward.smscallblocker.ui.base;

import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import com.google.android.material.snackbar.Snackbar;

import timber.log.Timber;
import ua.cv.westward.smscallblocker.R;

/**
 * Created by Vladimir Kuts on 29.03.2026.
 */
public class BaseFragment extends Fragment {

    protected void safeStartActivity( @NonNull Intent intent ) {

        //todo getTag()  research fragment tag or nad destination labels

        if( intent.resolveActivity( requireContext().getPackageManager() ) != null ) {
            startActivity( intent );
        } else {
            final String msg = getString( R.string.msg_activity_not_found_error );
            showSnackbar( msg, R.color.snackbar_error_bg );
            Timber.tag( TAG ).e("%s (%s): %s", intent.getAction(), intent.getData(), msg );
        }
    }

    protected void showSnackbar( @StringRes int msgId ) {
        final View rootView = requireActivity().findViewById( R.id.root_coordinator_layout );
        if( rootView != null ) {
            showLiftedSnackbar( Snackbar.make( rootView, msgId, Snackbar.LENGTH_SHORT ));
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
