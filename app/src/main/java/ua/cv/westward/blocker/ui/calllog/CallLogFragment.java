package ua.cv.westward.blocker.ui.calllog;

import static android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE;
import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static com.google.android.material.R.attr.colorOnSurfaceVariant;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.MenuCompat;
import androidx.core.view.MenuProvider;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;
import java.util.Objects;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.CallLogFragmentBinding;
import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.model.ui.ListFilter;
import ua.cv.westward.blocker.ui.base.BaseFragment;
import ua.cv.westward.blocker.ui.base.ListFilterMenu;
import ua.cv.westward.blocker.ui.base.NavTarget;
import ua.cv.westward.blocker.ui.base.ToolbarIcons;
import ua.cv.westward.blocker.ui.component.SegmentedListDecoration;
import ua.cv.westward.blocker.utils.ContactsUtils;
import ua.cv.westward.blocker.utils.Utils;

@AndroidEntryPoint
public class CallLogFragment extends BaseFragment implements CallLogAdapter.OnCallActionListener {

    static final String TAG = "CallLog";

    // ================================================================
    // region MenuProvider

    private class CallLogMenuProvider implements MenuProvider {

        private MenuItem blockUnknownItem;
        private MenuItem filterItem;

        @Override
        public void onCreateMenu( @NonNull Menu menu, @NonNull MenuInflater menuInflater ) {
            menuInflater.inflate( R.menu.menu_call_log, menu );
            MenuCompat.setGroupDividerEnabled( menu, true );
            blockUnknownItem = menu.findItem( R.id.action_toggle_block_unknown );
            filterItem = menu.findItem( R.id.action_filter );
        }

        @Override
        public void onPrepareMenu( @NonNull Menu menu ) {
            final CallLogState state = viewModel.getUIState().getValue();
            if( state == null || filterItem == null || blockUnknownItem == null ) return;

            // Off is the state to notice: non-contacts get through. A different shape and a
            // red tint make it readable at a glance; the title doubles as the long-press hint.
            if( state.blockUnknownCallers ) {
                ToolbarIcons.apply( requireContext(), blockUnknownItem, R.drawable.outline_shield_person_24 );
                blockUnknownItem.setTitle( R.string.call_log_block_unknown_state_on );
            } else {
                ToolbarIcons.apply( requireContext(), blockUnknownItem, R.drawable.outline_remove_moderator_24,
                    ContextCompat.getColor( requireContext(), R.color.toolbar_icon_alert ));
                blockUnknownItem.setTitle( R.string.call_log_block_unknown_state_off );
            }
            blockUnknownItem.setChecked( state.blockUnknownCallers );

            ListFilterMenu.applyIcon( requireContext(), filterItem, state.filter );
            final MenuItem checked = menu.findItem( ListFilterMenu.menuItemIdOf( state.filter ));
            if( checked != null ) checked.setChecked( true );
        }

        @Override
        public boolean onMenuItemSelected( @NonNull MenuItem item ) {
            if( item.getItemId() == R.id.action_toggle_block_unknown ) {
                toggleBlockUnknownCallers();
                return true;
            }
            if( ListFilterMenu.fromMenuItemId( item.getItemId() ) != null ) {
                viewModel.post( item.getItemId() );
                return true;
            }
            if( item.getItemId() == R.id.action_delete_calls ) {
                viewModel.post( R.id.action_delete_calls_prompt );
                return true;
            }
            return false;
        }
    }

    // endregion

    // ================================================================
    // region Fragment

    private CallLogFragmentBinding binding;
    private CallLogViewModel viewModel;
    private CallLogAdapter adapter;
    /** The filter the toolbar was last built for; the menu is rebuilt only when it changes. */
    @Nullable private ListFilter lastFilter;
    /** The block-unknown state the toolbar was last built for, as with {@link #lastFilter}. */
    @Nullable private Boolean lastBlockUnknown;

    /**
     * Blocking non-contacts needs READ_CONTACTS: without it every caller looks unknown.
     * The setting is turned on only once the permission is granted, as in Settings.
     */
    private final ActivityResultLauncher<String> contactsPermissionLauncher =
        registerForActivityResult( new ActivityResultContracts.RequestPermission(), granted -> {
            if( granted ) {
                viewModel.post( R.id.action_toggle_block_unknown, true );
            } else {
                showSnackbar( R.string.stats_contacts_permission_denied, R.color.snackbar_error );
            }
        });

    /* Fragment lifecycle */

    @Nullable
    @Override
    public View onCreateView( @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState ) {
        binding = CallLogFragmentBinding.inflate( inflater, container, false );
        return binding.getRoot();
    }

    @Override
    public void onViewCreated( @NonNull View view, @Nullable Bundle savedInstanceState ) {
        super.onViewCreated( view, savedInstanceState );

        // Add MenuProvider for options menu
        requireActivity().addMenuProvider( new CallLogMenuProvider(), getViewLifecycleOwner(), Lifecycle.State.RESUMED );

        // Setup RecyclerView with spacing between items
        binding.callLog.setLayoutManager( new LinearLayoutManager( requireContext() ));
        binding.callLog.addItemDecoration( new SegmentedListDecoration( requireContext() ));
        adapter = new CallLogAdapter( requireContext(), this );
        binding.callLog.setAdapter( adapter );

        // Apply navigation bar insets so list content is never clipped by the system
        // navigation bar — portrait: bottom; landscape: left or right depending on rotation.
        // Base paddings are captured once from the XML values before the listener fires.
        final int basePadLeft   = binding.callLog.getPaddingLeft();
        final int basePadTop    = binding.callLog.getPaddingTop();
        final int basePadRight  = binding.callLog.getPaddingRight();
        final int basePadBottom = binding.callLog.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener( binding.callLog, ( v, insets ) -> {
            final Insets nav = insets.getInsets( WindowInsetsCompat.Type.systemBars() );
            // Pad for the bottom navigation bar (approx 80dp) so it can hide on scroll
            final int extraBottom = nav.bottom + Utils.dpToPx( requireContext(), 80 );
            v.setPadding(
                basePadLeft   + nav.left,
                basePadTop,
                basePadRight  + nav.right,
                basePadBottom + extraBottom
            );
            return insets;
        });

        // Connect to ViewModel, observe sectioned list and screen state
        viewModel = new ViewModelProvider( this ).get( CallLogViewModel.class );
        // The view is recreated on return from Settings, where the setting may have changed.
        viewModel.post( R.id.action_reload_block_unknown );
        viewModel.getSectionedCalls().observe( getViewLifecycleOwner(), filtered -> {
            adapter.submitList( filtered.items );
            binding.emptyView.setVisibility( filtered.items.isEmpty() ? VISIBLE : GONE );
            binding.emptyView.setText( filtered.emptyDueToFilter
                ? R.string.call_log_empty_filtered
                : R.string.no_call_logs );
        });
        viewModel.getUIState().observe( getViewLifecycleOwner(), state -> {
            // Only the filter and the block-unknown toggle affect this toolbar, and
            // rebuilding it allocates and tints Drawables, so leave the menu alone while
            // neither has changed.
            if( state.filter != lastFilter || !Objects.equals( state.blockUnknownCallers, lastBlockUnknown )) {
                lastFilter = state.filter;
                lastBlockUnknown = state.blockUnknownCallers;
                requireActivity().invalidateMenu();
            }
            state.messageTrigger.getMessage().ifPresent( this::showSnackbar );
            state.navigation.getTarget().ifPresent( this::dispatchNavigation );
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        // The next view gets a fresh menu, so the filter must be re-applied to it.
        lastFilter = null;
        lastBlockUnknown = null;
    }

    /* CallLogAdapter.OnCallActionListener */

    @Override
    public void onItemAction( int actionId, @NonNull CallLogEntity entry ) {
        viewModel.post( actionId, entry );
    }

    private void dispatchNavigation( @NonNull NavTarget<CallLogState.Navigation> target ) {
        // Find phone number with browser
        if( target.where() == CallLogState.Navigation.FIND_WITH_BROWSER ) {
            target.payload().ifPresent( payload -> {
                final Intent intent = new Intent( Intent.ACTION_VIEW, (Uri) payload );
                intent.addFlags( Intent.FLAG_ACTIVITY_NEW_TASK );
                safeStartActivity( Intent.createChooser( intent, getString( R.string.sms_detail_find_number )));
            });
        }
        // Choose which range of calls to delete
        else if( target.where() == CallLogState.Navigation.CONFIRM_DELETE ) {
            target.payload().ifPresent( payload -> {
                //noinspection unchecked
                showDeleteRangeDialog( (List<DeleteOption>) payload );
            });
        }
        // Copy SMS content to clipboard
        else if( target.where() == CallLogState.Navigation.COPY_NUMBER ) {
            target.payload().ifPresent( payload -> copyToClipboard( (String) payload ));
        }
        // Call back phone number
        else if( target.where() == CallLogState.Navigation.CALL_BACK ) {
            target.payload().ifPresent( payload -> {
                final String number = (String) payload;
                final Intent intent = new Intent( Intent.ACTION_DIAL );
                intent.setData( Uri.parse( "tel:" + number ));
                safeStartActivity( intent );
            });
        }
        // Add number to contacts
        else if( target.where() == CallLogState.Navigation.ADD_CONTACT ) {
            target.payload().ifPresent( payload -> {
                final String number = (String) payload;
                final Intent intent = new Intent( Intent.ACTION_INSERT_OR_EDIT );
                intent.setType( ContactsContract.Contacts.CONTENT_ITEM_TYPE );
                intent.putExtra( ContactsContract.Intents.Insert.PHONE, number );
                intent.putExtra( ContactsContract.Intents.Insert.PHONE_TYPE,
                                 ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE );
                safeStartActivity( intent );
            });
        }
    }

    /**
     * Builds a two-line label for one delete option: the range name, then its call count
     * as smaller secondary text. A single spanned string keeps the plain
     * {@code setSingleChoiceItems} adapter, whose CheckedTextView rows render it directly —
     * the count never has to share a line with a range name long enough to wrap.
     */
    @NonNull
    private CharSequence makeDeleteRangeLabel( @NonNull DeleteOption option ) {
        final String title = getString( option.range.labelRes );
        final String count = getResources().getQuantityString(
            R.plurals.call_log_delete_range_count, option.count, option.count );

        final SpannableString label = new SpannableString( title + "\n" + count );
        final int from = title.length() + 1;
        final int to   = label.length();
        label.setSpan( new RelativeSizeSpan( 0.85f ), from, to, SPAN_EXCLUSIVE_EXCLUSIVE );
        label.setSpan( new ForegroundColorSpan( Utils.resolveColor( requireContext(), colorOnSurfaceVariant )),
                       from, to, SPAN_EXCLUSIVE_EXCLUSIVE );
        return label;
    }

    /**
     * Shows the delete-range chooser. Options arrive already filtered and ordered
     * least-destructive-first, so index 0 is the safe default selection.
     */
    private void showDeleteRangeDialog( @NonNull List<DeleteOption> options ) {
        final CharSequence[] labels = new CharSequence[ options.size() ];
        for( int i = 0; i < options.size(); i++ ) {
            labels[i] = makeDeleteRangeLabel( options.get( i ));
        }
        final int[] selected = { 0 };
        new MaterialAlertDialogBuilder( requireContext() )
            .setTitle( R.string.call_log_delete_title )
            .setSingleChoiceItems( labels, selected[0], ( d, which ) -> selected[0] = which )
            .setPositiveButton( R.string.delete, ( d, w ) ->
                viewModel.post( R.id.action_delete_calls_range, options.get( selected[0] )))
            .setNegativeButton( R.string.cancel, null )
            .setCancelable( false )
            .show();
    }

    @SuppressWarnings( "java:S3398" )
    private void toggleBlockUnknownCallers() {
        final boolean enable = !viewModel.getUIStateValue().blockUnknownCallers;
        if( enable && !ContactsUtils.hasContactsPermission( requireContext() )) {
            contactsPermissionLauncher.launch( Manifest.permission.READ_CONTACTS );
        } else {
            viewModel.post( R.id.action_toggle_block_unknown, enable );
        }
    }

    // endregion
}
