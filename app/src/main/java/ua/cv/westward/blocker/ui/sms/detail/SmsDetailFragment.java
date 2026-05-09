package ua.cv.westward.blocker.ui.sms.detail;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static ua.cv.westward.blocker.ui.sms.detail.SmsDetailState.Navigation.COPY_SMS;
import static ua.cv.westward.blocker.ui.sms.detail.SmsDetailState.Navigation.FIND_WITH_BROWSER;
import static ua.cv.westward.blocker.ui.sms.detail.SmsDetailState.Navigation.SHARE_SMS;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.color.MaterialColors;

import org.apache.commons.lang3.StringUtils;

import java.util.stream.Stream;

import dagger.hilt.android.AndroidEntryPoint;
import timber.log.Timber;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.SmsDetailFragmentBinding;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.ui.base.BaseFragment;
import ua.cv.westward.blocker.ui.base.NavTarget;
import ua.cv.westward.blocker.ui.component.ContactInitialsDrawable;
import ua.cv.westward.blocker.ui.component.SegmentedListDecoration;
import ua.cv.westward.blocker.ui.main.MainActivity;
import ua.cv.westward.blocker.ui.sms.SmsDisplayItem;
import ua.cv.westward.blocker.utils.PhoneNumberInfo;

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

        binding.fabMenu.setMenuItemClickListener( menuItemId -> viewModel.post( menuItemId ));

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
            updateTopAppBar( state.entity.sender );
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
    }

    private void copyToClipboard( @NonNull String text ) {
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

    private void updateTopAppBar( String sender ) {
        final AppCompatActivity activity = (AppCompatActivity) requireActivity();
        if( activity.getSupportActionBar() != null ) {
            activity.getSupportActionBar().setTitle( sender );
        }

        // Set Contact image or Sender initials in toolbar
        final int bgColor = MaterialColors.getColor( binding.getRoot(), com.google.android.material.R.attr.colorPrimaryContainer );
        final int textColor = MaterialColors.getColor( binding.getRoot(), androidx.appcompat.R.attr.colorPrimary );
        final String initials = ContactInitialsDrawable.extractInitials( sender );
        final ContactInitialsDrawable drawable = new ContactInitialsDrawable( textColor, bgColor, initials );
        ((MainActivity) activity).setTrailingImageDrawable( drawable );
        ((MainActivity) activity).setTrailingImageVisibility( VISIBLE );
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
        // Sender status (blocked/unblocked)
        binding.statusChip.setVisibility( entity.isBlocked ? VISIBLE : GONE );
    }

    // endregion
}
