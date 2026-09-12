package ua.cv.westward.blocker.ui.sms.list;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static ua.cv.westward.blocker.ui.sms.list.SmsListState.Navigation.SHARE_SMS;
import static ua.cv.westward.blocker.ui.sms.list.SmsListState.Navigation.SHOW_DETAIL;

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
import androidx.appcompat.widget.TooltipCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.MenuCompat;
import androidx.core.view.MenuProvider;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.SmsListFragmentBinding;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.model.ui.ListFilter;
import ua.cv.westward.blocker.ui.base.BaseFragment;
import ua.cv.westward.blocker.ui.base.ListFilterMenu;
import ua.cv.westward.blocker.ui.base.NavTarget;
import ua.cv.westward.blocker.ui.component.SegmentedListDecoration;
import ua.cv.westward.blocker.ui.main.MainViewModel;
import ua.cv.westward.blocker.ui.sms.SmsDisplayItem;
import ua.cv.westward.blocker.ui.sms.SmsEntitySelection;
import ua.cv.westward.blocker.utils.Utils;

@AndroidEntryPoint
public class SmsListFragment extends BaseFragment implements SmsListAdapter.OnSmsActionListener {

    static final String TAG = "SmsListScreen";

    // ================================================================
    // region MenuProvider

    private class SmsListMenuProvider implements MenuProvider {

        private MenuItem filterItem;

        @Override
        public void onCreateMenu( @NonNull Menu menu, @NonNull MenuInflater menuInflater ) {
            menuInflater.inflate( R.menu.menu_sms_list, menu );
            MenuCompat.setGroupDividerEnabled( menu, true );
            filterItem = menu.findItem( R.id.action_filter );
        }

        @Override
        public void onPrepareMenu( @NonNull Menu menu ) {
            final SmsListState state = viewModel.getUIState().getValue();
            if( state == null || filterItem == null ) return;

            ListFilterMenu.applyIcon( requireContext(), filterItem, state.filter );
            final MenuItem checked = menu.findItem( ListFilterMenu.menuItemIdOf( state.filter ));
            if( checked != null ) checked.setChecked( true );
        }

        @Override
        public boolean onMenuItemSelected( @NonNull MenuItem item ) {
            if( ListFilterMenu.fromMenuItemId( item.getItemId() ) != null ) {
                viewModel.post( item.getItemId() );
                return true;
            }
            if( item.getItemId() == R.id.action_mark_read_all ) {
                new MaterialAlertDialogBuilder( requireContext() )
                    .setTitle( R.string.sms_list_mark_read_title )
                    .setMessage( R.string.sms_list_mark_read_confirm )
                    .setPositiveButton( R.string.delete, ( d, w ) -> viewModel.post( R.id.action_mark_read_all ))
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
    private SmsListViewModel viewModel;
    private SmsListAdapter adapter;
    /** The filter the toolbar was last built for; the menu is rebuilt only when it changes. */
    @Nullable private ListFilter lastFilter;

    /** System insets (status bar, nav bar, display cutouts). */
    private Insets systemInsets = Insets.NONE;
    /** Base list paddings captured once from XML after inflation. */
    private int basePadLeft, basePadTop, basePadRight, basePadBottom;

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
        requireActivity().addMenuProvider( new SmsListMenuProvider(), getViewLifecycleOwner(), Lifecycle.State.RESUMED );
        requireActivity().getOnBackPressedDispatcher().addCallback( getViewLifecycleOwner(), new BackPressedCallback() );

        // Capture the base paddings set in XML (8 dp) before we start changing it in code.
        basePadLeft   = binding.smsList.getPaddingLeft();
        basePadTop    = binding.smsList.getPaddingTop();
        basePadRight  = binding.smsList.getPaddingRight();
        basePadBottom = binding.smsList.getPaddingBottom();

        // Setup RecyclerView with spacing between items
        binding.smsList.setLayoutManager( new LinearLayoutManager( requireContext() ));
        binding.smsList.addItemDecoration( new SegmentedListDecoration( requireContext() ));
        adapter = new SmsListAdapter( requireContext(), this );
        binding.smsList.setAdapter( adapter );

        // Track system insets (navigation bars, status bar, etc.) to ensure content
        // is never clipped by system UI elements or display cutouts.
        ViewCompat.setOnApplyWindowInsetsListener( binding.smsList, ( v, windowInsets ) -> {
            systemInsets = windowInsets.getInsets( WindowInsetsCompat.Type.systemBars() );
            updateListBottomPadding();
            return windowInsets;
        });

        // Connect to ViewModels, observe SMS list and screen state
        mainViewModel = new ViewModelProvider( requireActivity() ).get( MainViewModel.class );
        viewModel = new ViewModelProvider( this ).get( SmsListViewModel.class );
        viewModel.getSmsLiveData().observe( getViewLifecycleOwner(), filtered -> {
            adapter.submitList( filtered.items );
            binding.emptyView.setVisibility( filtered.items.isEmpty() ? VISIBLE : GONE );
            binding.emptyView.setText( filtered.emptyDueToFilter
                ? R.string.sms_list_empty_filtered
                : R.string.no_sms_received );
        });
        viewModel.getUIState().observe( getViewLifecycleOwner(), state -> {
            // Only the filter affects this toolbar, and rebuilding it allocates and tints
            // a Drawable, so leave the menu alone while the filter is unchanged.
            if( state.filter != lastFilter ) {
                lastFilter = state.filter;
                requireActivity().invalidateMenu();
            }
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
        // The next view gets a fresh menu, so the filter must be re-applied to it.
        lastFilter = null;
    }

    // endregion

    // ================================================================
    // region Adapter callbacks

    @Override
    public void onItemBlock( @NonNull SmsEntity entity ) {
        viewModel.post( R.id.action_block_sms, new SmsEntitySelection( entity ));
    }

    @Override
    public void onItemWhitelist( @NonNull SmsEntity entity ) {
        viewModel.post( R.id.action_whitelist_sms, new SmsEntitySelection( entity ));
    }

    @Override
    public void onItemDelete( @NonNull SmsEntity entity ) {
        viewModel.post( R.id.action_delete_sms, new SmsEntitySelection( entity ));
    }

    @Override
    public void onItemOpen( @NonNull SmsDisplayItem.Sms item ) {
        viewModel.post( R.id.action_open_sms_details, item );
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
                final SmsDisplayItem.Sms item = (SmsDisplayItem.Sms) sender;
                final Bundle args = new Bundle();
                args.putParcelable( AppConstants.TAG_SMS_ENTITY, item.entity );
                args.putParcelable( AppConstants.TAG_CONTACT_INFO, item.contactInfo );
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

    /**
     * Keeps the RecyclerView's bottom padding consistent with whatever occupies the bottom
     * of the screen at any given moment:
     * <ul>
     *   <li>Selection toolbar VISIBLE → pad by the toolbar's full height (which already
     *       includes the system-bar insets).</li>
     *   <li>Selection toolbar GONE → pad by the system-bar insets PLUS an additional offset
     *       for the {@code BottomNavigationView} so that content isn't trapped behind it
     *       and the list remains scrollable to trigger the hide-on-scroll behavior.</li>
     * </ul>
     */
    private void updateListBottomPadding() {
        if( binding == null ) return;
        final boolean toolbarVisible = binding.selectionToolbar.getVisibility() == VISIBLE;
        final int toolbarHeight      = toolbarVisible ? binding.selectionToolbar.getHeight() : 0;

        // When the selection toolbar is gone, we must pad for the BottomNavigationView (approx 80dp)
        // so that the content is scrollable and the bottom nav can hide.
        final int bottomNavOffset = toolbarVisible ? 0 : Utils.dpToPx( requireContext(), 80 );
        final int extraBottom     = toolbarVisible && toolbarHeight > 0 ? toolbarHeight : systemInsets.bottom + bottomNavOffset;

        binding.smsList.setPadding(
            basePadLeft   + systemInsets.left,
            basePadTop,
            basePadRight  + systemInsets.right,
            basePadBottom + extraBottom
        );
    }

    private void updateSelectionToolbar( boolean isSelectionMode ) {
        if( isSelectionMode ) {
            // Make the toolbar visible (reset animation state so it isn't stuck off-screen)
            if( binding.selectionToolbar.getVisibility() != VISIBLE ) {
                mainViewModel.post( R.id.action_selection_started );
                binding.selectionToolbar.setTranslationY( 0 );
                binding.selectionToolbar.setAlpha( 1f );
                binding.selectionToolbar.setVisibility( VISIBLE );
            }
            // Post so the toolbar is fully measured before we read its height.
            binding.selectionToolbar.post( this::updateListBottomPadding );
        } else {
            if( binding.selectionToolbar.getVisibility() == VISIBLE ) {
                binding.selectionToolbar.setVisibility( GONE );
                mainViewModel.post( R.id.action_selection_done );
                updateListBottomPadding();
            }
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
