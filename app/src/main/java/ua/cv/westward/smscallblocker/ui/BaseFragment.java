package ua.cv.westward.smscallblocker.ui;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import com.google.android.material.snackbar.Snackbar;

import java.util.function.Consumer;

/**
 * Created by Vladimir Kuts on 29.03.2026.
 */
public class BaseFragment extends Fragment {

    protected void showSnackbar( @StringRes int msgId ) {
        final View rootView = getView();
        if( rootView != null ) {
            Snackbar.make( rootView, msgId, Snackbar.LENGTH_SHORT ).show();
        }
    }

    protected void showSnackbar( @NonNull String message ) {
        final View rootView = getView();
        if( rootView != null ) {
            Snackbar.make( rootView, message, Snackbar.LENGTH_SHORT ).show();
        }
    }

    protected void showSnackbar( @StringRes int msgId, @NonNull Consumer<Snackbar> configurator ) {
        final View rootView = getView();
        if( rootView != null ) {
            final Snackbar snackbar = Snackbar.make( rootView, msgId, Snackbar.LENGTH_SHORT );
            configurator.accept( snackbar );
            snackbar.show();
        }
    }

    protected void showSnackbar( String msg, @NonNull Consumer<Snackbar> configurator ) {
        final View rootView = getView();
        if( rootView != null ) {
            final Snackbar snackbar = Snackbar.make( rootView, msg, Snackbar.LENGTH_SHORT );
            configurator.accept( snackbar );
            snackbar.show();
        }
    }
}
