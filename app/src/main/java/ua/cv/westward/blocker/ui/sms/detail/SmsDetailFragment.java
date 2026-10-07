package ua.cv.westward.blocker.ui.sms.detail;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static ua.cv.westward.blocker.ui.sms.detail.SmsDetailState.Navigation.COPY_SMS;
import static ua.cv.westward.blocker.ui.sms.detail.SmsDetailState.Navigation.FIND_WITH_BROWSER;
import static ua.cv.westward.blocker.ui.sms.detail.SmsDetailState.Navigation.OPEN_LINK;
import static ua.cv.westward.blocker.ui.sms.detail.SmsDetailState.Navigation.SHARE_SMS;

import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewGroup.MarginLayoutParams;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.SmsDetailFragmentBinding;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.ui.base.BaseFragment;
import ua.cv.westward.blocker.ui.base.NavTarget;
import ua.cv.westward.blocker.ui.component.SegmentedListDecoration;
import ua.cv.westward.blocker.ui.main.MainActivity;
import ua.cv.westward.blocker.ui.sms.SmsDisplayItem;
import ua.cv.westward.blocker.utils.ContactInfo;
import ua.cv.westward.blocker.utils.PhoneNumberInfo;
import ua.cv.westward.blocker.utils.UrlSafety;

@AndroidEntryPoint
public class SmsDetailFragment extends BaseFragment implements SmsDetailAdapter.OnSmsActionListener {

    static final String TAG = "SmsDetailScreen";

    // ================================================================
    // region Fragment

    private SmsDetailFragmentBinding binding;
    private SmsDetailViewModel viewModel;
    private SmsDetailAdapter adapter;

    @Nullable
    @Override
    public View onCreateView( @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState ) {
        binding = SmsDetailFragmentBinding.inflate( inflater, container, false );
        return binding.getRoot();
    }

    @Override
    public void onViewCreated( @NonNull View view, @Nullable Bundle savedInstanceState ) {
        super.onViewCreated( view, savedInstanceState );

        binding.smsList.setLayoutManager( new LinearLayoutManager( view.getContext() ));
        binding.smsList.addItemDecoration( new SegmentedListDecoration( view.getContext(), 4 ));
        adapter = new SmsDetailAdapter( view.getContext(), this );
        binding.smsList.setAdapter( adapter );

        // Apply system-bar insets so items aren't clipped by the navigation bar in any orientation.
        // Store base paddings from XML (16dp horizontal, 8dp vertical) as the floor values.
        final int basePadH = binding.smsList.getPaddingLeft();   // 16 dp
        final int basePadV = binding.smsList.getPaddingTop();    // 8 dp
        ViewCompat.setOnApplyWindowInsetsListener( binding.smsList, ( v, insets ) -> {
            final androidx.core.graphics.Insets nav =
                insets.getInsets( WindowInsetsCompat.Type.systemBars() );
            v.setPadding(
                basePadH + nav.left,
                basePadV,
                basePadH + nav.right,
                basePadV + nav.bottom
            );
            return insets;
        });

        binding.fabMenu.setMenuItemClickListener( menuItemId -> viewModel.post( menuItemId ));

        // Apply system-bar insets to the FAB so it stays above the navigation bar in any orientation.
        // Base margins (16 dp each) are captured from the XML layout before any inset pass.
        final MarginLayoutParams fabLp = (MarginLayoutParams) binding.fabMenu.getLayoutParams();
        final int baseFabMarginBottom = fabLp.bottomMargin;
        final int baseFabMarginEnd    = fabLp.rightMargin;   // ConstraintLayout stores end as right
        ViewCompat.setOnApplyWindowInsetsListener( binding.fabMenu, ( v, insets ) -> {
            final androidx.core.graphics.Insets nav =
                insets.getInsets( WindowInsetsCompat.Type.systemBars() );
            final MarginLayoutParams lp = (MarginLayoutParams) v.getLayoutParams();
            lp.bottomMargin = baseFabMarginBottom + nav.bottom;
            lp.rightMargin  = baseFabMarginEnd    + nav.right;
            v.setLayoutParams( lp );
            return insets;
        });

        viewModel = new ViewModelProvider( this ).get( SmsDetailViewModel.class );
        viewModel.getSmsLiveData().observe( getViewLifecycleOwner(), list -> {
            adapter.submitList( list );
            if( list == null || list.isEmpty() ) {
                binding.emptyView.setVisibility( VISIBLE );
            } else {
                binding.emptyView.setVisibility( GONE );
                // Dynamically check if any SMS items are unread and mark them as read
                final boolean hasUnreadItems = list.stream()
                    .filter( item -> item instanceof SmsDisplayItem.Sms )
                    .map( item -> (SmsDisplayItem.Sms) item )
                    .anyMatch( item -> item.entity.isUnread );
                if( hasUnreadItems ) {
                    viewModel.post( R.id.action_mark_read_sms );
                }
            }
        });

        viewModel.getUIState().observe( getViewLifecycleOwner(), state -> {
            updateTopAppBar( state.displayName, state.contactInfo );
            updateFabMenu( state.entity );
            updateNumberInfo( state.entity, state.numberInfo );
            state.messageTrigger.getMessage().ifPresent( this::showSnackbar );
            state.navigation.getTarget().ifPresent( this::dispatchNavigation );
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    // endregion


    // ================================================================
    // region Adapter callbacks


    @Override
    public void onCopyText( @NonNull SmsEntity entity ) {
        viewModel.post( R.id.action_copy_sms, entity );
    }

    @Override
    public void onShare( @NonNull SmsEntity entity ) {
        viewModel.post( R.id.action_share_sms, entity );
    }

    @Override
    public void onDelete( @NonNull SmsEntity entity ) {
        viewModel.post( R.id.action_delete_sms, entity );
    }

    @Override
    public void onOpenLink( @NonNull String url ) {
        viewModel.post( R.id.action_open_link, url );
    }

    // endregion

    // ================================================================
    // region Business logic

    private void dispatchNavigation( @NonNull NavTarget<SmsDetailState.Navigation> target ) {
        // Find phone number with browser
        if( target.where() == FIND_WITH_BROWSER ) {
            target.payload().ifPresent( payload -> {
                final Intent intent = new Intent( Intent.ACTION_VIEW, (Uri) payload );
                intent.addFlags( Intent.FLAG_ACTIVITY_NEW_TASK );
                safeStartActivity( Intent.createChooser( intent, getString( R.string.sms_detail_find_number )));
            });
        }
        // Copy SMS content to clipboard
        else if( target.where() == COPY_SMS ) {
            target.payload().ifPresent( payload -> copyToClipboard( (String) payload ));
        }
        // Share SMS content
        else if( target.where() == SHARE_SMS ) {
            target.payload().ifPresent( payload -> {
                final Intent intent = new Intent( Intent.ACTION_SEND );
                intent.setType( "text/plain" );
                intent.putExtra( Intent.EXTRA_TEXT, (String) payload );
                safeStartActivity( Intent.createChooser( intent, "Share SMS via" ));
            });
        }
        // Open a web link from the SMS body, behind a confirmation dialog
        else if( target.where() == OPEN_LINK ) {
            target.payload().ifPresent( payload -> showOpenLinkDialog( (String) payload ));
        }
    }

    private void showOpenLinkDialog( @NonNull String url ) {
        new MaterialAlertDialogBuilder( requireContext() )
            .setTitle( R.string.sms_detail_open_link_title )
            .setMessage( buildLinkMessage( url ))
            .setPositiveButton( R.string.sms_detail_open_link_open, ( d, w ) -> openInBrowser( url ))
            .setNegativeButton( R.string.cancel, null )
            .show();
    }

    /**
     * The URL with its host emphasised, followed by any safety warnings.
     * <p>
     * A plain string reads as "paypal" at a glance in both
     * {@code https://paypal.com.secure-login.tk/verify} and
     * {@code https://evil.tk/paypal.com/login}. Emphasising the host alone defeats that.
     */
    @NonNull
    private CharSequence buildLinkMessage( @NonNull String url ) {
        final UrlSafety.Result result = UrlSafety.inspect( url );
        final View view = requireView();

        final int dim = MaterialColors.getColor( view, com.google.android.material.R.attr.colorOnSurfaceVariant );
        final int strong = MaterialColors.getColor( view, com.google.android.material.R.attr.colorOnSurface );
        final int error = MaterialColors.getColor( view, androidx.appcompat.R.attr.colorError );

        final SpannableStringBuilder sb = new SpannableStringBuilder( result.displayUrl );
        sb.setSpan( new ForegroundColorSpan( dim ), 0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE );
        if( result.hostEnd > result.hostStart ) {
            sb.setSpan( new ForegroundColorSpan( strong ), result.hostStart, result.hostEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE );
            sb.setSpan( new StyleSpan( Typeface.BOLD ), result.hostStart, result.hostEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE );
        }

        // Warnings inform, they never block: a check that refused to open a link would push
        // people back to copy-paste, which is worse.
        for( String warning : warningTexts( result )) {
            final int start = sb.length();
            sb.append( "\n\n" ).append( warning );
            sb.setSpan( new ForegroundColorSpan( error ), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE );
        }
        return sb;
    }

    @NonNull
    private List<String> warningTexts( @NonNull UrlSafety.Result result ) {
        final List<String> texts = new ArrayList<>();
        if( result.warnings.contains( UrlSafety.Warning.EMBEDDED_CREDENTIALS )) {
            texts.add( getString( R.string.sms_detail_link_warn_credentials, result.host ));
        }
        if( result.warnings.contains( UrlSafety.Warning.NON_ASCII_HOST )) {
            texts.add( getString( R.string.sms_detail_link_warn_idn ));
        }
        if( result.warnings.contains( UrlSafety.Warning.SHORTENER )) {
            texts.add( getString( R.string.sms_detail_link_warn_shortener ));
        }
        return texts;
    }

    private void openInBrowser( @NonNull String url ) {
        // No chooser: the user's default browser, as designed. No <queries> entry is needed
        // because startActivity() does not require package visibility — only resolveActivity()
        // would — and safeStartActivity() already handles ActivityNotFoundException.
        final Intent intent = new Intent( Intent.ACTION_VIEW, Uri.parse( url ));
        intent.addFlags( Intent.FLAG_ACTIVITY_NEW_TASK );
        safeStartActivity( intent );
    }

    private void updateTopAppBar( @NonNull String displayName, @Nullable ContactInfo contactInfo ) {
        final AppCompatActivity activity = (AppCompatActivity) requireActivity();
        if( activity.getSupportActionBar() != null ) {
            activity.getSupportActionBar().setTitle( displayName );
            // Load contact photo (or initials fallback) into the toolbar trailing image
            final Uri photoUri = contactInfo != null ? contactInfo.photoUri : null;
            ((MainActivity) activity).setToolbarContactAvatar( displayName, photoUri );
            ((MainActivity) activity).setToolbarImageVisibility( VISIBLE );
        }
    }

    private void updateFabMenu( @NonNull SmsEntity entity ) {
        binding.fabMenu.setMenuItemVisible( R.id.action_block_number, !entity.isBlocked );
        binding.fabMenu.setMenuItemVisible( R.id.action_unblock_number, entity.isBlocked );
    }

    private void updateNumberInfo( @NonNull SmsEntity entity, @NonNull PhoneNumberInfo info ) {
        // Country, carrier and description (if available)
        final String countryInfo = String.join(", ",
            Stream.of( info.countryName, info.description, info.carrier )
                .filter( StringUtils::isNotEmpty )
                .toArray( String[]::new )
        );
        if( countryInfo.isEmpty() ) {
            binding.countryChip.setVisibility( GONE );
        } else {
            binding.countryChip.setText( countryInfo );
            binding.countryChip.setVisibility( VISIBLE );
        }
        // Sender status (blocked/unblocked, blacklisted)
        binding.blockedChip.setVisibility( entity.isBlocked ? VISIBLE : GONE );
        binding.blacklistChip.setVisibility( entity.isBlacklisted ? VISIBLE : GONE );
    }

    // endregion
}
