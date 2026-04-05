package ua.cv.westward.smscallblocker.ui.smslist;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.MenuProvider;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.databinding.SmsListFragmentBinding;
import ua.cv.westward.smscallblocker.model.entity.SmsMessageEntity;
import ua.cv.westward.smscallblocker.ui.BaseFragment;
import ua.cv.westward.smscallblocker.ui.SegmentedListDecoration;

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
    // region Fragment

    private SmsListFragmentBinding binding;
    private SmsViewModel viewModel;
    private SmsAdapter adapter;

    @Nullable
    @Override
    public View onCreateView( @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState ) {
        binding = SmsListFragmentBinding.inflate( inflater, container, false );
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Add MeuProvider for options menu
        requireActivity().addMenuProvider( new SmsMenuProvider(), getViewLifecycleOwner() );

        // Setup RecyclerView with spacing between items
        binding.smsList.setLayoutManager(new LinearLayoutManager( requireContext() ));
        binding.smsList.addItemDecoration( new SegmentedListDecoration( requireContext() ));
        adapter = new SmsAdapter(requireContext(), this );
        binding.smsList.setAdapter( adapter );

        // Connect to ViewModel, observe SMS list and screen state
        viewModel = new ViewModelProvider( this ).get( SmsViewModel.class );
        viewModel.getSmsLiveData().observe( getViewLifecycleOwner(), list -> {
            adapter.submitList( list );
            binding.emptyView.setVisibility( (list == null || list.isEmpty()) ? View.VISIBLE : View.GONE );
        });
        viewModel.getUIState().observe( getViewLifecycleOwner(), state -> {
            adapter.setSelectionState( state.selectedIds );
            updateSelectionBar( state );
        });

        // Setup bottom toolbar
        binding.bottomBar.setOnMenuItemClickListener(item -> {
            viewModel.post( item.getItemId() );
            return true;
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    // endregion

    // region Adapter callbacks

//    private void handleMarkAsRead() {
//        // TODO: Implement mark as read logic for selected items
//        Toast.makeText(getContext(), "Mark as read (not implemented)", Toast.LENGTH_SHORT).show();
//        adapter.clearSelection();
//        updateSelectionBar();
//    }

//    private void handleDeleteSelected() {
//        // TODO: Implement delete logic for selected items
//        Toast.makeText(getContext(), "Delete selected (not implemented)", Toast.LENGTH_SHORT).show();
//        adapter.clearSelection();
//        updateSelectionBar();
//    }

//    private void handleCopyText() {
//        // TODO: Implement copy text logic for selected items
//        Toast.makeText(getContext(), "Copy text (not implemented)", Toast.LENGTH_SHORT).show();
//        adapter.clearSelection();
//        updateSelectionBar();
//    }

//    private void handleShare() {
//        // TODO: Implement share logic for selected items
//        Toast.makeText(getContext(), "Share (not implemented)", Toast.LENGTH_SHORT).show();
//        adapter.clearSelection();
//        updateSelectionBar();
//    }

//    // Optionally handle back press to clear selection
//    @Override
//    public void onHiddenChanged(boolean hidden) {
//        super.onHiddenChanged(hidden);
//        if (!hidden) updateSelectionBar();
//    }

    /* SmsAdapter.OnSmsActionListener */

    @Override
    public void onBlock( @NonNull SmsMessageEntity msg) {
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
        // Post the close event to 'reset' the throttleFirst logic in the ViewModel
        viewModel.post( R.id.swipe_close, msg, SmsMessageEntity.class );
    }

    @Override
    public void onToggleSelection( long id ) {
        viewModel.post( R.id.selection_toggle, id, Long.class );
    }

    // endregion

    // region Internal

    private void updateSelectionBar( @NonNull SmsListState state ) {
        if( state.isSelectionMode() ) {
            binding.bottomBar.setVisibility( View.VISIBLE );
            binding.bottomBar.setTitle( getString( R.string.selected_count, state.selectedIds.size() ));
        } else {
            binding.bottomBar.setVisibility( View.GONE );
        }
    }

    // endregion
}
