package ua.cv.westward.smscallblocker.ui.calllog;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

import android.graphics.Rect;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.databinding.CallLogFragmentBinding;
import ua.cv.westward.smscallblocker.model.entity.CallLogEntity;

@AndroidEntryPoint
public class CallLogFragment extends Fragment implements CallLogAdapter.OnCallActionListener {

    static final String TAG = "CallLog";

    // ================================================================
    // region MenuProvider

    private class CallLogMenuProvider implements androidx.core.view.MenuProvider {
        @Override
        public void onCreateMenu( @NonNull Menu menu, @NonNull MenuInflater menuInflater ) {
            menuInflater.inflate( R.menu.menu_call_log, menu );
        }

        @Override
        public boolean onMenuItemSelected( @NonNull MenuItem item ) {
            if( item.getItemId() == R.id.action_delete_all ) {
                new MaterialAlertDialogBuilder( requireContext() )
                    .setTitle( R.string.dialog_delete_title )
                    .setMessage( R.string.call_log_delete_all_confirm )
                    .setPositiveButton( R.string.delete, ( d, w ) -> {
                        viewModel.post( R.id.delete_all_calls );
                    })
                    .setNegativeButton( R.string.cancel, null )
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

        // MenuProvider for options menu
        requireActivity().addMenuProvider( new CallLogMenuProvider(), getViewLifecycleOwner());

        binding.callLog.setLayoutManager( new LinearLayoutManager( requireContext() ));
        binding.callLog.addItemDecoration( new RecyclerView.ItemDecoration() {
            private final int spacing = getResources().getDimensionPixelSize( R.dimen.list_item_padding );
            @Override
            public void getItemOffsets( @NonNull Rect outRect, @NonNull View view,
                                        @NonNull RecyclerView parent, @NonNull RecyclerView.State state ) {
                if( parent.getChildAdapterPosition( view ) > 0 ) {
                    outRect.top = spacing;
                }
            }
        });
        adapter = new CallLogAdapter( requireContext(), this );
        binding.callLog.setAdapter( adapter );

        viewModel = new ViewModelProvider( this ).get( CallLogViewModel.class );
        viewModel.getSectionedCalls().observe( getViewLifecycleOwner(), items -> {
            adapter.submitList( items );
            binding.emptyView.setVisibility( (items == null || items.isEmpty()) ? VISIBLE : GONE );
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    /* CallLogAdapter.OnCallActionListener */

    @Override
    public void onBlock( @NonNull CallLogEntity entry ) {
        new MaterialAlertDialogBuilder( requireContext() )
            .setTitle( R.string.dialog_block_title )
            .setMessage( getString( R.string.dialog_block_message, entry.getPhoneNumber() ))
            .setPositiveButton( R.string.block, ( d, w ) -> {
                viewModel.post( R.id.block_phone_number, entry.getPhoneNumber(), String.class );
                Snackbar.make( binding.getRoot(),
                    getString( R.string.number_blocked, entry.getPhoneNumber() ),
                    Snackbar.LENGTH_SHORT ).show();
            } )
            .setNegativeButton( R.string.cancel, null )
            .show();
    }

    @Override
    public void onDelete( @NonNull CallLogEntity entry ) {
        new MaterialAlertDialogBuilder( requireContext() )
            .setTitle( R.string.dialog_delete_title )
            .setMessage( R.string.dialog_delete_call_message )
            .setPositiveButton( R.string.delete, ( d, w ) -> {
                viewModel.post( R.id.delete_entity, entry, CallLogEntity.class );
                Snackbar.make( binding.getRoot(),
                    R.string.call_deleted,
                    Snackbar.LENGTH_SHORT ).show();
            })
            .setNegativeButton( R.string.cancel, null )
            .show();
    }

    @Override
    public void onSwipe( @NonNull CallLogEntity entry, int newState ) {
        viewModel.post( R.id.swipe_close, entry, CallLogEntity.class );
    }

    // endregion
}
