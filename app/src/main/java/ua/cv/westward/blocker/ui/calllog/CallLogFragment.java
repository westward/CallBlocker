package ua.cv.westward.blocker.ui.calllog;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.MenuCompat;
import androidx.core.view.MenuProvider;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.CallLogFragmentBinding;
import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.ui.base.BaseFragment;
import ua.cv.westward.blocker.ui.base.NavTarget;
import ua.cv.westward.blocker.ui.component.SegmentedListDecoration;
import ua.cv.westward.blocker.utils.Utils;

@AndroidEntryPoint
public class CallLogFragment extends BaseFragment implements CallLogAdapter.OnCallActionListener {

    static final String TAG = "CallLog";

    // ================================================================
    // region MenuProvider

    private class CallLogMenuProvider implements MenuProvider {
        @Override
        public void onCreateMenu( @NonNull Menu menu, @NonNull MenuInflater menuInflater ) {
            menuInflater.inflate( R.menu.menu_call_log, menu );
            MenuCompat.setGroupDividerEnabled( menu, true );
        }

        @Override
        public boolean onMenuItemSelected( @NonNull MenuItem item ) {
            if( item.getItemId() == R.id.action_delete_all ) {
                new MaterialAlertDialogBuilder( requireContext() )
                    .setTitle( R.string.call_log_delete_title )
                    .setMessage( R.string.call_log_delete_all_confirm )
                    .setPositiveButton( R.string.delete, ( d, w ) -> viewModel.post( R.id.action_delete_all_calls ))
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

    private CallLogFragmentBinding binding;
    private CallLogViewModel viewModel;
    private CallLogAdapter adapter;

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
        viewModel.getSectionedCalls().observe( getViewLifecycleOwner(), items -> {
            adapter.submitList( items );
            binding.emptyView.setVisibility( (items == null || items.isEmpty()) ? VISIBLE : GONE );
        });
        viewModel.getUIState().observe( getViewLifecycleOwner(), state -> {
            state.messageTrigger.getMessage().ifPresent( this::showSnackbar );
            state.navigation.getTarget().ifPresent( this::dispatchNavigation );
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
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

    // endregion
}
