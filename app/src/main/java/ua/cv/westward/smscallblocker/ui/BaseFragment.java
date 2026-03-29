package ua.cv.westward.smscallblocker.ui;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import com.google.android.material.snackbar.Snackbar;

/**
 * Created by Vladimir Kuts on 29.03.2026.
 */
public class BaseFragment extends Fragment {

    protected void showSnackbar( @StringRes int messageResId ) {
        final View rootView = getView();
        if( rootView != null ) {
            Snackbar.make( rootView, messageResId, Snackbar.LENGTH_SHORT ).show();
        }
    }

    protected void showSnackbar( @NonNull String message ) {
        final View rootView = getView();
        if( rootView != null ) {
            Snackbar.make( rootView, message, Snackbar.LENGTH_SHORT ).show();
        }
    }
}
