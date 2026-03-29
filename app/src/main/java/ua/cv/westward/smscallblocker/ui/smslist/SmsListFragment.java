package ua.cv.westward.smscallblocker.ui.smslist;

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
import androidx.core.view.MenuProvider;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.databinding.FragmentSmsListBinding;
import ua.cv.westward.smscallblocker.model.entity.SmsMessageEntity;
import ua.cv.westward.smscallblocker.ui.BaseFragment;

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
                    .show();
                return true;
            }
            return false;
        }
    }

    // endregion

    // ================================================================
    // region Fragment

    private FragmentSmsListBinding binding;
    private SmsViewModel viewModel;
    private SmsAdapter adapter;

    @Nullable
    @Override
    public View onCreateView( @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState ) {
        binding = FragmentSmsListBinding.inflate( inflater, container, false );
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Add MeuProvider for options menu
        requireActivity().addMenuProvider( new SmsMenuProvider(), getViewLifecycleOwner() );
        // Setup RecyclerView with spacing between items
        binding.smsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.smsList.addItemDecoration( new RecyclerView.ItemDecoration() {
            private final int spacing = getResources().getDimensionPixelSize( R.dimen.list_item_padding );
            @Override
            public void getItemOffsets( @NonNull Rect outRect, @NonNull View view,
                                        @NonNull RecyclerView parent, @NonNull RecyclerView.State state ) {
                if( parent.getChildAdapterPosition( view ) > 0 ) {
                    outRect.top = spacing;
                }
            }
        });
        adapter = new SmsAdapter(requireContext(), this );
        binding.smsList.setAdapter( adapter );
        // Connect to ViewModel, observe sectioned list and screen state
        viewModel = new ViewModelProvider( this ).get( SmsViewModel.class );
        viewModel.getSectionedSms().observe( getViewLifecycleOwner(), list -> {
            adapter.submitList( list );
            binding.emptyView.setVisibility( (list == null || list.isEmpty()) ? View.VISIBLE : View.GONE );
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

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
            .show();
    }

    @Override
    public void onDelete( @NonNull SmsMessageEntity msg ) {
        new MaterialAlertDialogBuilder( requireContext() )
            .setTitle( R.string.dialog_delete_title )
            .setMessage( R.string.dialog_delete_sms_message )
            .setPositiveButton( R.string.delete, ( d, w ) -> {
                viewModel.post( R.id.delete_sms, msg, SmsMessageEntity.class );
                showSnackbar( R.string.sms_deleted );
            })
            .setNegativeButton( R.string.cancel, null )
            .show();
    }

    @Override
    public void onSwipe( @NonNull SmsMessageEntity msg, int newState ) {
        // Post the close event to 'reset' the throttleFirst logic in the ViewModel
        viewModel.post( R.id.swipe_close, msg, SmsMessageEntity.class );
    }

    // endregion
}
