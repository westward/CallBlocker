package ua.cv.westward.smscallblocker.ui.smslist;

import static ua.cv.westward.smscallblocker.ui.smslist.SmsListState.Navigation.SHARE_SMS;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.MenuProvider;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.databinding.SmsListFragmentBinding;
import ua.cv.westward.smscallblocker.model.entity.SmsEntity;
import ua.cv.westward.smscallblocker.model.ui.PopupMessage;
import ua.cv.westward.smscallblocker.ui.base.BaseFragment;
import ua.cv.westward.smscallblocker.ui.base.NavTarget;
import ua.cv.westward.smscallblocker.ui.component.SegmentedListDecoration;
import ua.cv.westward.smscallblocker.ui.main.MainViewModel;

@AndroidEntryPoint
public class SmsListFragment extends BaseFragment implements SmsAdapter.OnSmsActionListener {

    static final String TAG = "SmsListScreen";

    // ================================================================
    // region MenuProvider

    private class SmsMenuProvider implements MenuProvider {
        @Override
        public void onCreateMenu( @NonNull Menu menu, @NonNull MenuInflater menuInflater ) {
            menuInflater.inflate( R.menu.menu_sms_list, menu );
        }

        @Override
        public boolean onMenuItemSelected( @NonNull MenuItem item ) {
            if( item.getItemId() == R.id.action_delete_all_sms ) {
                new MaterialAlertDialogBuilder( requireContext() )
                    .setTitle( R.string.dialog_delete_title )
                    .setMessage( R.string.sms_delete_all_confirm )
                    .setPositiveButton( R.string.delete, ( d, w ) -> viewModel.post( R.id.action_delete_all_sms ))
                    .setNegativeButton( R.string.cancel, null )
                    .setCancelable( false )
                    .show();
                return true;
            }
            return false;
        }
    }

    // endregion

    // ================================================================
    // region BackPressedCallback

    private class BackPressedCallback extends OnBackPressedCallback {
        public BackPressedCallback() {
            super( true );
        }

        @Override
        public void handleOnBackPressed() {
            SmsListState state = viewModel.getUIState().getValue();
            if( state != null && state.isSelectionMode() ) {
                viewModel.post( R.id.action_selection_clear );
                // Do not propagate back press
            } else {
                // Not in selection mode, let back press propagate
                setEnabled( false );
                requireActivity().getOnBackPressedDispatcher().onBackPressed();
                setEnabled( true );
            }
        }
    }

    // endregion

    // ================================================================
    // region Fragment

    private SmsListFragmentBinding binding;
    private MainViewModel mainViewModel;
    private SmsViewModel viewModel;
    private SmsAdapter adapter;

    @Nullable
    @Override
    public View onCreateView( @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState ) {
        binding = SmsListFragmentBinding.inflate( inflater, container, false );
        return binding.getRoot();
    }

    @Override
    public void onViewCreated( @NonNull View view, @Nullable Bundle savedInstanceState ) {
        super.onViewCreated( view, savedInstanceState );
        // Add MenuProvider for options menu
        requireActivity().addMenuProvider( new SmsMenuProvider(), getViewLifecycleOwner() );
        // Add back press to dismiss selection mode
        requireActivity().getOnBackPressedDispatcher().addCallback( getViewLifecycleOwner(), new BackPressedCallback() );

        // Setup RecyclerView with spacing between items
        binding.smsList.setLayoutManager( new LinearLayoutManager( requireContext() ));
        binding.smsList.addItemDecoration( new SegmentedListDecoration( requireContext() ));
        adapter = new SmsAdapter( requireContext(), this );
        binding.smsList.setAdapter( adapter );

        // Connect to ViewModels, observe SMS list and screen state
        mainViewModel = new ViewModelProvider( requireActivity() ).get( MainViewModel.class );
        viewModel = new ViewModelProvider( this ).get( SmsViewModel.class );
        viewModel.getSmsLiveData().observe( getViewLifecycleOwner(), list -> {
            currentSmsList = list;
            adapter.submitList( list );
            binding.emptyView.setVisibility( (list == null || list.isEmpty()) ? View.VISIBLE : View.GONE );
        });
        viewModel.getUIState().observe( getViewLifecycleOwner(), state -> {
            adapter.setSelectionState( state.selectedIds );
            updateSelectionToolbar( state.isSelectionMode() );
            state.messageTrigger.getMessage().ifPresent( this::showSnackbar );
            state.navigation.getTarget().ifPresent( this::dispatchNavigation );
        });

        // Setup floating toolbar
//        binding.selectionMarkRead.setOnClickListener( this::simpleOnClickListener );
//        binding.selectionCopyText.setOnClickListener( this::simpleOnClickListener );
        binding.selectionShareSms.setOnClickListener( v -> viewModel.post( R.id.action_bulk_share_sms ));
        binding.selectionDeleteSms.setOnClickListener( v -> viewModel.post( R.id.action_bulk_delete_sms ));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        mainViewModel = null;
    }

    // endregion

    // ================================================================
    // region Adapter callbacks

    @Override
    public void onItemBlock( @NonNull SmsEntity entity ) {
        viewModel.post( R.id.action_block_sms, entity );
    }

    @Override
    public void onItemDelete( @NonNull SmsEntity entity ) {
        viewModel.post( R.id.action_delete_sms, entity );
    }

    @Override
    public void onItemSwipe( @NonNull SmsEntity entity ) {
        viewModel.post( R.id.action_swipe_close, entity );
    }

    @Override
    public void onToggleSelection( long id ) {
        viewModel.post( R.id.action_selection_toggle, id );
    }

    /*
            new MaterialAlertDialogBuilder( requireContext() )
                .setTitle( R.string.dialog_delete_title )
                .setMessage( R.string.dialog_delete_sms_message )
                .setPositiveButton( R.string.delete, ( d, w ) -> {
                    viewModel.post( R.id.delete_sms, msg, SmsEntity.class );
                    showSnackbar( R.string.sms_deleted );
                })
                .setNegativeButton( R.string.cancel, null )
                .setCancelable( false )
                .show();
    */

    /*
        new MaterialAlertDialogBuilder( requireContext() )
            .setTitle( R.string.dialog_block_title )
            .setMessage( getString( R.string.dialog_block_message, entity.sender ))
            .setPositiveButton( R.string.block, ( d, w ) -> {
                viewModel.post( R.id.block_sms_sender, entity, SmsEntity.class );
                showSnackbar( getString( R.string.number_blocked, entity.sender ));
            })
            .setNegativeButton( R.string.cancel, null )
            .setCancelable( false )
            .show();
    */

    // endregion

    // ================================================================
    // region Internal


    private void dispatchNavigation( @NonNull NavTarget<SmsListState.Navigation> target ) {
        if( target.where() == SHARE_SMS ) {
            target.payload().ifPresent( text -> {
                final Intent shareIntent = new Intent( Intent.ACTION_SEND );
                shareIntent.setType( "text/plain" );
                shareIntent.putExtra( Intent.EXTRA_TEXT, (String) text );
                safeStartActivity( Intent.createChooser( shareIntent, "Share SMS via" ));
            });
        }
    }

    protected void showSnackbar( @NonNull PopupMessage message ) {
        final View rootView = requireActivity().findViewById( R.id.root_coordinator_layout );
        if( rootView != null ) {
            final Snackbar snackbar = Snackbar.make( rootView, message.getText(), Snackbar.LENGTH_SHORT );
            // Action is optional. Snackbar applies it ONLY if action text is provided.
            snackbar.setAction( message.getActionText(), v ->
                viewModel.post( message.getActionId(), message.getPayloadUnchecked() ));        // todo how to make this generic?
            showLiftedSnackbar( snackbar );
        }
    }

    private void updateSelectionToolbar( boolean isSelectionMode ) {
        if( isSelectionMode ) {
            // Make the toolbar visible (reset animation state so it isn't stuck off-screen)
            if( binding.selectionToolbar.getVisibility() != View.VISIBLE ) {
                mainViewModel.post( R.id.action_selection_toggle, true );
                binding.selectionToolbar.setTranslationY( 0 );
                binding.selectionToolbar.setAlpha( 1f );
                binding.selectionToolbar.setVisibility( View.VISIBLE );
            }
        } else {
            binding.selectionToolbar.setVisibility( View.GONE );
            mainViewModel.post( R.id.action_selection_toggle, false );
        }
    }

    /** Cached current SMS list for share/copy operations. */
    private List<SmsListItem> currentSmsList;

    /** Shares the body text of all selected messages via the system share sheet. */
    private void handleShare() {
        final SmsListState state = viewModel.getUIState().getValue();
        if( state == null || !state.isSelectionMode() || currentSmsList == null ) return;

        final StringBuilder sb = new StringBuilder();
        for( SmsListItem item : currentSmsList ) {
            if( state.selectedIds.contains( item.entity.id )) {
                if( sb.length() > 0 ) sb.append( "\n\n" );
                sb.append( item.entity.sender ).append( ": " ).append( item.entity.body );
            }
        }
        if( sb.length() == 0 ) return;

        final Intent intent = new Intent( Intent.ACTION_SEND );
        intent.setType( "text/plain" );
        intent.putExtra( Intent.EXTRA_TEXT, sb.toString() );
        startActivity( Intent.createChooser( intent, getString( R.string.share ) ));
        viewModel.post( R.id.action_selection_clear );
    }

    /** Copies the body text of all selected messages to the clipboard. */
    private void handleCopyText() {
        final SmsListState state = viewModel.getUIState().getValue();
        if( state == null || !state.isSelectionMode() || currentSmsList == null ) return;

        final StringBuilder sb = new StringBuilder();
        for( SmsListItem item : currentSmsList ) {
            if( state.selectedIds.contains( item.entity.id )) {
                if( sb.length() > 0 ) sb.append( "\n\n" );
                sb.append( item.entity.body );
            }
        }
        if( sb.length() == 0 ) return;

        final ClipboardManager cm = (ClipboardManager) requireContext().getSystemService( Context.CLIPBOARD_SERVICE );
        cm.setPrimaryClip( ClipData.newPlainText( "SMS", sb.toString() ));
        showSnackbar( R.string.copied_to_clipboard );
        viewModel.post( R.id.action_selection_clear );
    }

    // endregion
}
