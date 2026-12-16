package ua.cv.westward.blocker.ui.base;

import static android.view.View.VISIBLE;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.view.View;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.snackbar.Snackbar;

import timber.log.Timber;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.ui.PopupMessage;
import ua.cv.westward.blocker.utils.Utils;

/**
 * Created by Vladimir Kuts on 29.03.2026.
 */
public class BaseFragment extends Fragment {

    private static final String TAG = "BaseFragment";

    protected void copyToClipboard( @NonNull String text ) {
        final ClipboardManager clipboard = ContextCompat.getSystemService( requireContext(), ClipboardManager.class );
        if( clipboard != null ) {
            final ClipData clip = ClipData.newPlainText( "SMS", text );
            clipboard.setPrimaryClip( clip );
            showSnackbar( R.string.copied_to_clipboard, 0 );
        } else {
            Timber.tag( TAG ).w( "Clipboard service is not available" );
            showSnackbar( R.string.clipboard_unavailable, R.color.snackbar_error );
        }
    }

    protected void safeStartActivity( @NonNull Intent intent ) {
        // resolveActivity() may return null on Android 11+ (API 30+) due to Package Visibility
        // restrictions even when the target app is installed. Additionally, even a non-null result
        // from resolveActivity() is no guarantee that startActivity() will succeed (race conditions,
        // component disabled at runtime, etc.), so we always guard with a single try/catch.
        try {
            startActivity( intent );
        } catch( ActivityNotFoundException e ) {
            final String msg = String.format( "No activity found for intent %s (%s)", intent.getAction(), intent.getData() );
            Utils.logError( TAG, msg, e );
            showSnackbar( msg, R.color.snackbar_error );
        }
    }

    protected void showSnackbar( @NonNull PopupMessage message ) {
        final View rootView = requireActivity().findViewById( R.id.root_coordinator_layout );
        if( rootView != null ) {
            final Snackbar snackbar = Snackbar.make( rootView, message.getText(), Snackbar.LENGTH_SHORT );
            if( message.getColor() != 0 ) {
                snackbar.setBackgroundTint( ContextCompat.getColor( requireActivity(), message.getColor() ));
            }
            if( message.getActionText() != null && message.getActionCallback() != null ) {
                snackbar.setAction( message.getActionText(), v -> message.getActionCallback().run() );
            }
            anchorAboveBottomNav( snackbar );
            snackbar.show();
        }
    }

    protected void showSnackbar( @StringRes int msgId, @ColorRes int color ) {
        final View rootView = requireActivity().findViewById( R.id.root_coordinator_layout );
        if( rootView != null ) {
            final Snackbar snackbar = Snackbar.make( rootView, msgId, Snackbar.LENGTH_SHORT );
            if( color != 0 ) {
                snackbar.setBackgroundTint( ContextCompat.getColor( requireActivity(), color ));
            }
            anchorAboveBottomNav( snackbar );
            snackbar.show();
        }
    }

    protected void showSnackbar( String msg, @ColorRes int color ) {
        final View rootView = requireActivity().findViewById( R.id.root_coordinator_layout );
        if( rootView != null ) {
            final Snackbar snackbar = Snackbar.make( rootView, msg, Snackbar.LENGTH_SHORT )
                .setBackgroundTint( ContextCompat.getColor( requireActivity(), color ) );
            anchorAboveBottomNav( snackbar );
            snackbar.show();
        }
    }

    private void anchorAboveBottomNav( @NonNull Snackbar snackbar ) {
        final View bottomNav = requireActivity().findViewById( R.id.bottom_nav );
        if( bottomNav != null && bottomNav.getVisibility() == VISIBLE ) {
            snackbar.setAnchorView( bottomNav );
        }
    }
}
