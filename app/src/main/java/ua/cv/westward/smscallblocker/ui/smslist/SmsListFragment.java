package ua.cv.westward.smscallblocker.ui.smslist;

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

import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.databinding.SmsListFragmentBinding;
import ua.cv.westward.smscallblocker.model.entity.SmsMessageEntity;
import ua.cv.westward.smscallblocker.ui.BaseFragment;
import ua.cv.westward.smscallblocker.ui.component.SegmentedListDecoration;
import ua.cv.westward.smscallblocker.ui.main.MainViewModel;

@AndroidEntryPoint
public class SmsListFragment extends BaseFragment implements SmsAdapter.OnSmsActionListener {

    static final String TAG = "SmsList";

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
                    .setPositiveButton( R.string.delete, ( d, w ) -> viewModel.post( R.id.delete_all_sms ))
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
                viewModel.post( R.id.selection_clear );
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
            updateSelectionBar( state );
        });

        // Setup floating toolbar
        binding.selectionMarkRead.setOnClickListener( this::simpleOnClickListener );
        binding.selectionCopyText.setOnClickListener( this::simpleOnClickListener );
        binding.selectionShareSms.setOnClickListener( this::simpleOnClickListener );
        binding.selectionDeleteSms.setOnClickListener( this::simpleOnClickListener );

        // Handle back press to dismiss selection mode
        requireActivity().getOnBackPressedDispatcher().addCallback( getViewLifecycleOwner(), new BackPressedCallback() );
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
    public void onBlock( @NonNull SmsMessageEntity msg ) {
        new MaterialAlertDialogBuilder( requireContext() )
            .setTitle( R.string.dialog_block_title )
            .setMessage( getString( R.string.dialog_block_message, msg.sender ))
            .setPositiveButton( R.string.block, ( d, w ) -> {
                viewModel.post( R.id.block_sms_sender, msg, SmsMessageEntity.class );
                showSnackbar( getString( R.string.number_blocked, msg.sender ));
            })
            .setNegativeButton( R.string.cancel, null )
            .setCancelable( false )
            .show();
    }

    @Override
    public void onDelete( @NonNull SmsMessageEntity msg, boolean confirm ) {
        if( confirm ) {
            new MaterialAlertDialogBuilder( requireContext() )
                .setTitle( R.string.dialog_delete_title )
                .setMessage( R.string.dialog_delete_sms_message )
                .setPositiveButton( R.string.delete, ( d, w ) -> {
                    viewModel.post( R.id.delete_sms, msg, SmsMessageEntity.class );
                    showSnackbar( R.string.sms_deleted );
                })
                .setNegativeButton( R.string.cancel, null )
                .setCancelable( false )
                .show();
        } else {
            viewModel.post( R.id.delete_sms, msg, SmsMessageEntity.class );
        }
    }

    @Override
    public void onSwipe( @NonNull SmsMessageEntity msg ) {
        viewModel.post( R.id.swipe_close, msg, SmsMessageEntity.class );
    }

    @Override
    public void onToggleSelection( long id ) {
        viewModel.post( R.id.selection_toggle, id, Long.class );
    }

    // endregion

    // ================================================================
    // region Internal

    private void simpleOnClickListener( @NonNull View v ) {
        viewModel.post( v.getId() );
    }

    private void updateSelectionBar( @NonNull SmsListState state ) {
        if( state.isSelectionMode() ) {
            // Make the toolbar visible (reset animation state so it isn't stuck off-screen)
            if( binding.selectionToolbar.getVisibility() != View.VISIBLE ) {
                mainViewModel.post( R.id.selection_toggle, true, Boolean.class );
                binding.selectionToolbar.setTranslationY( 0 );
                binding.selectionToolbar.setAlpha( 1f );
                binding.selectionToolbar.setVisibility( View.VISIBLE );
            }
        } else {
            binding.selectionToolbar.setVisibility( View.GONE );
            mainViewModel.post( R.id.selection_toggle, false, Boolean.class );
        }
    }

    /** Cached current SMS list for share/copy operations. */
    private List<SmsListItem> currentSmsList;

    /** Shares the body text of all selected messages via the system share sheet. */
    private void handleShare() {
        final SmsListState state = viewModel.getUIState().getValue();
        if( state == null || state.selectedIds.isEmpty() || currentSmsList == null ) return;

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
        viewModel.post( R.id.selection_clear );
    }

    /** Copies the body text of all selected messages to the clipboard. */
    private void handleCopyText() {
        final SmsListState state = viewModel.getUIState().getValue();
        if( state == null || state.selectedIds.isEmpty() || currentSmsList == null ) return;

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
        viewModel.post( R.id.selection_clear );
    }

    // endregion
}
