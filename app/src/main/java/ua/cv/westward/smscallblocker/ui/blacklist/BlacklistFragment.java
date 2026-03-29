package ua.cv.westward.smscallblocker.ui.blacklist;

import android.graphics.Rect;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.databinding.BlacklistFragmentBinding;
import ua.cv.westward.smscallblocker.model.entity.BlacklistEntity;
import ua.cv.westward.smscallblocker.ui.BaseFragment;

@AndroidEntryPoint
public class BlacklistFragment extends BaseFragment implements BlacklistAdapter.OnBlacklistActionListener {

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
        binding.blackList.addItemDecoration( new RecyclerView.ItemDecoration() {
            private final int spacing = getResources().getDimensionPixelSize( R.dimen.list_item_padding );
            @Override
            public void getItemOffsets( @NonNull Rect outRect, @NonNull View view,
                                        @NonNull RecyclerView parent, @NonNull RecyclerView.State state ) {
                if( parent.getChildAdapterPosition( view ) > 0 ) {
                    outRect.top = spacing;
                }
            }
        });
        binding.blackList.setAdapter( adapter );

        binding.fab.setOnClickListener( v -> showAddOrEditDialog( null ));

        viewModel = new ViewModelProvider( this ).get( BlacklistViewModel.class );
        viewModel.getBlacklist().observe( getViewLifecycleOwner(), list -> {
            adapter.submitList( list );
            binding.emptyView.setVisibility( (list == null || list.isEmpty()) ? View.VISIBLE : View.GONE );
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    /* Internal */

    private void showAddOrEditDialog( @Nullable BlacklistEntity existing ) {
        View dialogView = LayoutInflater.from( requireContext() )
            .inflate( R.layout.dialog_add_blacklist, null );

        EditText etNumber = dialogView.findViewById( R.id.etBlacklistNumber );
        EditText etNote = dialogView.findViewById( R.id.etBlacklistNote );
        MaterialCheckBox cbCalls = dialogView.findViewById( R.id.cbBlockCalls );
        MaterialCheckBox cbSms = dialogView.findViewById( R.id.cbBlockSms );

        if( existing != null ) {
            etNumber.setText( existing.phoneNumber );
            etNote.setText( existing.note );
            cbCalls.setChecked( existing.blockCalls );
            cbSms.setChecked( existing.blockSms );
        } else {
            cbCalls.setChecked( true );
            cbSms.setChecked( true );
        }

        int titleRes = existing == null ? R.string.add_to_blacklist : R.string.edit_blacklist_entry;
        int confirmRes = existing == null ? R.string.add : R.string.save;

        new MaterialAlertDialogBuilder( requireContext() )
            .setTitle( titleRes )
            .setView( dialogView )
            .setPositiveButton( confirmRes, ( d, w ) -> {
                String number = etNumber.getText().toString().trim();
                if( TextUtils.isEmpty( number ) ) {
                    showSnackbar( R.string.error_number_empty );
                    return;
                }
                String note = etNote.getText().toString().trim();
                boolean blockCalls = cbCalls.isChecked();
                boolean blockSms = cbSms.isChecked();

                if( existing == null ) {
                    final BlacklistEntity entity = new BlacklistEntity( number, blockCalls, blockSms, note );
                    viewModel.post( R.id.add_entity, entity, BlacklistEntity.class );
                    showSnackbar( getString( R.string.number_blocked, number ));
                } else {
                    final BlacklistEntity updated = new BlacklistEntity( existing.id, number,
                        existing.addedAt, blockCalls, blockSms, note );
                    viewModel.post( R.id.update_entity, updated, BlacklistEntity.class );
                    showSnackbar( R.string.blacklist_updated );
                }
            } )
            .setNegativeButton( R.string.cancel, null )
            .show();
    }

    @Override
    public void onEdit( BlacklistEntity entity ) {
        showAddOrEditDialog( entity );
    }

    @Override
    public void onRemove( @NonNull BlacklistEntity entity ) {
        new MaterialAlertDialogBuilder( requireContext() )
            .setTitle( R.string.dialog_remove_title )
            .setMessage( getString( R.string.dialog_remove_message, entity.phoneNumber ))
            .setPositiveButton( R.string.remove, ( d, w ) -> {
                viewModel.post( R.id.remove_entity, entity, BlacklistEntity.class );
                showSnackbar( R.string.number_removed );
            })
            .setNegativeButton( R.string.cancel, null )
            .show();
    }
}
