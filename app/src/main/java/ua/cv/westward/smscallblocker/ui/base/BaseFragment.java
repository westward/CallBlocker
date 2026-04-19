package ua.cv.westward.smscallblocker.ui.base;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.snackbar.Snackbar;

import timber.log.Timber;
import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.model.ui.PopupMessage;

/**
 * Created by Vladimir Kuts on 29.03.2026.
 */
public class BaseFragment extends Fragment {

    private static final String TAG = "BaseFragment";

    protected void safeStartActivity( @NonNull Intent intent ) {
        // resolveActivity() may return null on Android 11+ (API 30+) due to Package Visibility
        // restrictions even when the target app is installed. Additionally, even a non-null result
        // from resolveActivity() is no guarantee that startActivity() will succeed (race conditions,
        // component disabled at runtime, etc.), so we always guard with a single try/catch.
        try {
            startActivity( intent );
        } catch( ActivityNotFoundException e ) {
            Timber.tag( TAG ).w("No activity found for intent %s (%s)", intent.getAction(), intent.getData() );
        }
    }

    protected void showSnackbar( @NonNull PopupMessage message ) {
        final View rootView = requireActivity().findViewById( R.id.root_coordinator_layout );
        if( rootView != null ) {
            final Snackbar snackbar = Snackbar.make( rootView, message.getText(), Snackbar.LENGTH_SHORT );
            if( message.getColor() != 0 ) {
                snackbar.setBackgroundTint( ContextCompat.getColor( requireActivity(), message.getColor() ));
            }
            if( message.getActionId() != 0 && message.getActionText() != null ) {
                snackbar.setAction( message.getActionText(), v ->
                    viewModel.post( message.getActionId(), message.getPayloadUnchecked() ));
            }

//            // Action is optional. Snackbar applies it ONLY if action text is provided.
//            snackbar.setAction( message.getActionText(), v ->
//                viewModel.post( message.getActionId(), message.getPayloadUnchecked() ));

            snackbar.show();
        }
    }

    @Deprecated
    protected void showSnackbar( @StringRes int msgId ) {
        final View rootView = requireActivity().findViewById( R.id.root_coordinator_layout );
        if( rootView != null ) {
            Snackbar.make( rootView, msgId, Snackbar.LENGTH_SHORT ).show();
        }
    }

    @Deprecated
    protected void showSnackbar( @NonNull String message ) {
        final View rootView = requireActivity().findViewById( R.id.root_coordinator_layout );
        if( rootView != null ) {
            Snackbar.make( rootView, message, Snackbar.LENGTH_SHORT ).show();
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
