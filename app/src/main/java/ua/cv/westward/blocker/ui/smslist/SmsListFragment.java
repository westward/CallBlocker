package ua.cv.westward.blocker.ui.smslist;

import static ua.cv.westward.blocker.ui.smslist.SmsListState.Navigation.SHARE_SMS;
import static ua.cv.westward.blocker.ui.smslist.SmsListState.Navigation.SHOW_DETAIL;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.TooltipCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.SmsListFragmentBinding;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.ui.base.BaseFragment;
import ua.cv.westward.blocker.ui.base.NavTarget;
import ua.cv.westward.blocker.ui.component.SegmentedListDecoration;
import ua.cv.westward.blocker.ui.main.MainViewModel;

@AndroidEntryPoint
public class SmsListFragment extends BaseFragment implements SmsAdapter.OnSmsActionListener {

    static final String TAG = "SmsListScreen";

    // ================================================================
    // region BackPressedCallback

    private class BackPressedCallback extends OnBackPressedCallback {
        public BackPressedCallback() {
            super( true );
        }

        @Override
        public void handleOnBackPressed() {
            final SmsListState state = viewModel.getUIState().getValue();
            if( state != null && state.isSelectionMode() ) {
                // Do not propagate back press
                viewModel.post( R.id.action_selection_clear );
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
            adapter.submitList( list );
            // The list only contains DisplayItem.Sms entries when there is actual data;
            // headers are only added alongside SMS items, so isEmpty() correctly signals "no SMS".
            final boolean hasSmsItems = list != null
                && list.stream().anyMatch( item -> item instanceof DisplayItem.Sms );        //fixme??
            binding.emptyView.setVisibility( hasSmsItems ? View.GONE : View.VISIBLE );
        });
        viewModel.getUIState().observe( getViewLifecycleOwner(), state -> {
            adapter.setSelectionState( state.selectedItems );
            updateSelectionToolbar( state.isSelectionMode() );
            state.messageTrigger.getMessage().ifPresent( this::showSnackbar );
            state.navigation.getTarget().ifPresent( this::dispatchNavigation );
        });

        // Setup docked toolbar
        setupToolbarItem( binding.selectionBlockSms );
        setupToolbarItem( binding.selectionMarkReadSms );
        setupToolbarItem( binding.selectionShareSms );
        setupToolbarItem( binding.selectionDeleteSms );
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
        viewModel.post( R.id.action_block_sms, new SmsEntitySelection( entity ));
    }

    @Override
    public void onItemDelete( @NonNull SmsEntity entity ) {
        viewModel.post( R.id.action_delete_sms, new SmsEntitySelection( entity ));
    }

    @Override
    public void onItemOpen( @NonNull SmsEntity entity ) {
        viewModel.post( R.id.action_open_sms_details, entity );
    }

    @Override
    public void onToggleSelection( @NonNull SmsEntity entity ) {
        viewModel.post( R.id.action_selection_toggle, entity );
    }

    // endregion

    // ================================================================
    // region Internal

    private void dispatchNavigation( @NonNull NavTarget<SmsListState.Navigation> target ) {
        // Open the SMS detail fragment, passing the sender as an argument so it can load the relevant messages
        if( target.where() == SHOW_DETAIL ) {
            target.payload().ifPresent( sender -> {
                final Bundle args = new Bundle();
                args.putString( AppConstants.TAG_SMS_SENDER, (String) sender );
                NavHostFragment.findNavController( this )
                    .navigate( R.id.action_smsListFragment_to_smsDetailFragment, args );
            });
        }
        // Open the system share sheet with the SMS text as content
        else if( target.where() == SHARE_SMS ) {
            target.payload().ifPresent( text -> {
                final Intent shareIntent = new Intent( Intent.ACTION_SEND );
                shareIntent.setType( "text/plain" );
                shareIntent.putExtra( Intent.EXTRA_TEXT, (String) text );
                safeStartActivity( Intent.createChooser( shareIntent, "Share SMS via" ));
            });
        }
    }

    private void setupToolbarItem( @NonNull View view ) {
        view.setOnClickListener( v -> {
            // Only allow actions when in selection mode
            final SmsListState state = viewModel.getUIState().getValue();
            if( state != null && state.isSelectionMode() ) {
                final int actionId = viewToActionId( v );
                final SmsEntitySelection selection = new SmsEntitySelection( state.selectedItems );
                viewModel.post( actionId, selection );
            }
        });
        TooltipCompat.setTooltipText( view, view.getContentDescription() );
    }

    private void updateSelectionToolbar( boolean isSelectionMode ) {
        if( isSelectionMode ) {
            // Make the toolbar visible (reset animation state so it isn't stuck off-screen)
            if( binding.selectionToolbar.getVisibility() != View.VISIBLE ) {
                mainViewModel.post( R.id.action_selection_started );
                binding.selectionToolbar.setTranslationY( 0 );
                binding.selectionToolbar.setAlpha( 1f );
                binding.selectionToolbar.setVisibility( View.VISIBLE );
            }
        } else {
            binding.selectionToolbar.setVisibility( View.GONE );
            mainViewModel.post( R.id.action_selection_done );
        }
    }

    // endregion

    // region Mappers

    private static int viewToActionId( @NonNull View view ) {
        final int id = view.getId();
        if( id == R.id.selection_block_sms )        return R.id.action_block_sms;
        if( id == R.id.selection_mark_read_sms )    return R.id.action_mark_read_sms;
        if( id == R.id.selection_share_sms )        return R.id.action_share_sms;
        if( id == R.id.selection_delete_sms )       return R.id.action_delete_sms;
        return 0;                                   // Unknown or invalid ID, no action
    }

    // endregion
}
