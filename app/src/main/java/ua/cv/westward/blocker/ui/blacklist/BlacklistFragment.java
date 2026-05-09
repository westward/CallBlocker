package ua.cv.westward.blocker.ui.blacklist;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewGroup.MarginLayoutParams;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.BlacklistEditBinding;
import ua.cv.westward.blocker.databinding.BlacklistFragmentBinding;
import ua.cv.westward.blocker.model.entity.BlacklistEntity;
import ua.cv.westward.blocker.ui.base.BaseFragment;
import ua.cv.westward.blocker.ui.component.SegmentedListDecoration;
import ua.cv.westward.blocker.utils.Utils;

@AndroidEntryPoint
public class BlacklistFragment extends BaseFragment implements BlacklistAdapter.OnBlacklistActionListener {

    static final String TAG = "Blacklist";

    // ================================================================
    // region Fragment

    private BlacklistFragmentBinding binding;
    private BlacklistViewModel viewModel;
    private BlacklistAdapter adapter;

    @Nullable
    @Override
    public View onCreateView( @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState ) {
        binding = BlacklistFragmentBinding.inflate( inflater, container, false );
        return binding.getRoot();
    }

    @Override
    public void onViewCreated( @NonNull View view, @Nullable Bundle savedInstanceState ) {
        super.onViewCreated( view, savedInstanceState );

        adapter = new BlacklistAdapter( requireContext(), this );
        binding.blackList.setLayoutManager( new LinearLayoutManager( requireContext() ));
        binding.blackList.addItemDecoration( new SegmentedListDecoration( requireContext() ));
        binding.blackList.setAdapter( adapter );

        binding.fab.setOnClickListener( v -> showAddOrEditDialog( null ));

        // Position the FAB above the BottomNavigationView.
        // Material's BottomNavigationView applies the system nav-bar inset as its own
        // internal padding, so getHeight() already reflects the total area it occupies
        // including the gesture / button bar. We query it after layout is complete.
        final View bottomNav = requireActivity().findViewById( R.id.bottom_nav );
        positionFabAboveBottomNav( bottomNav );

        viewModel = new ViewModelProvider( this ).get( BlacklistViewModel.class );
        viewModel.getBlacklistLiveData().observe( getViewLifecycleOwner(), list -> {
            adapter.submitList( list );
            binding.emptyView.setVisibility( (list == null || list.isEmpty()) ? View.VISIBLE : View.GONE );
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
    public void onItemEdit( @NonNull BlacklistEntity entity ) {
        showAddOrEditDialog( entity );
    }

    @Override
    public void onItemRemove( @NonNull BlacklistEntity entity ) {
        new MaterialAlertDialogBuilder( requireContext() )
            .setTitle( R.string.dialog_remove_title )
            .setMessage( getString( R.string.dialog_remove_message, entity.phoneNumber ))
            .setPositiveButton( R.string.remove, ( d, w ) -> {
                viewModel.post( R.id.action_delete_number, entity );
                showSnackbar( R.string.number_removed, 0 );
            })
            .setNegativeButton( R.string.cancel, null )
            .setCancelable( false )
            .show();
    }

    // endregion

    // ================================================================
    // region Internal

    /**
     * Positions the FAB so it floats above the top edge of the BottomNavigationView,
     * and adds matching bottom padding to the RecyclerView so the last item is never
     * obscured. {@code clipToPadding="false"} on the RecyclerView lets content scroll
     * into that padded area.
     * <p>
     * If the BottomNav hasn't been measured yet the call is deferred via {@code post()}.
     */
    private void positionFabAboveBottomNav( @NonNull View bottomNav ) {
        if( binding == null ) return;
        final int bottomNavHeight = bottomNav.getHeight();
        if( bottomNavHeight == 0 ) {
            // BottomNav not yet laid out — defer until it is.
            bottomNav.post( () -> positionFabAboveBottomNav( bottomNav ) );
            return;
        }

        final int fabMarginSide = Utils.dpToPx( bottomNav.getContext(), 16 );
        final int fabMarginBottom = fabMarginSide + bottomNavHeight;

        // Apply new bottom margin to FAB, keeping the end margin from XML untouched.
        final MarginLayoutParams lp = (MarginLayoutParams) binding.fab.getLayoutParams();
        lp.bottomMargin = fabMarginBottom;
        binding.fab.setLayoutParams( lp );

        // Pad the RecyclerView so its last item clears the FAB.
        // base (8 dp) + FAB height + FAB bottom margin
        final int base  = binding.blackList.getPaddingTop();
        final int fabSz = binding.fab.getHeight() > 0
            ? binding.fab.getHeight()
            : Utils.dpToPx( bottomNav.getContext(), 56 ); // fallback: 56 dp FAB size
        binding.blackList.setPaddingRelative( base, base, base, base + fabSz + fabMarginBottom );
    }

    private void showAddOrEditDialog( @Nullable BlacklistEntity entity ) {
        BlacklistEditBinding dlgBinding = BlacklistEditBinding.inflate( LayoutInflater.from( requireContext() ));

        if( entity != null ) {
            dlgBinding.number.setText( entity.phoneNumber );
            dlgBinding.note.setText( entity.note );
            dlgBinding.blockCalls.setChecked( entity.blockCalls );
            dlgBinding.blockSms.setChecked( entity.blockSms );
        } else {
            dlgBinding.blockCalls.setChecked( true );
            dlgBinding.blockSms.setChecked( true );
        }

        int titleRes = entity == null ? R.string.add_to_blacklist : R.string.edit_blacklist_entry;
        int confirmRes = entity == null ? R.string.add : R.string.save;

        new MaterialAlertDialogBuilder( requireContext() )
            .setTitle( titleRes )
            .setView( dlgBinding.getRoot() )
            .setPositiveButton( confirmRes, ( d, w ) -> {
                final String number = Utils.getValue( dlgBinding.number );
                if( TextUtils.isEmpty( number )) {
                    showSnackbar( R.string.error_number_empty, R.color.snackbar_error );
                    return;
                }
                final String note = Utils.getValue( dlgBinding.note );
                final boolean blockCalls = dlgBinding.blockCalls.isChecked();
                final boolean blockSms = dlgBinding.blockSms.isChecked();

                if( entity == null ) {
                    viewModel.post( R.id.action_add_number, new BlacklistEntity.Builder()
                        .phoneNumber( number )
                        .blockCalls( blockCalls )
                        .blockSms( blockSms )
                        .note( note )
                        .build() );
                    showSnackbar( getString( R.string.number_blocked, number ));                        //fixme
                } else {
                    viewModel.post( R.id.action_update_number, entity.newBuilder()
                        .phoneNumber( number )
                        .blockCalls( blockCalls )
                        .blockSms( blockSms )
                        .note( note )
                        .build() );
                    showSnackbar( R.string.blacklist_updated, 0 );      //fixme
                }
            } )
            .setNegativeButton( R.string.cancel, null )
            .setCancelable( false )
            .show();
    }

    // endregion
}
