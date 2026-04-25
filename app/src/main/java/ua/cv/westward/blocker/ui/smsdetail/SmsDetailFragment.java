package ua.cv.westward.blocker.ui.smsdetail;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.color.MaterialColors;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.databinding.SmsDetailFragmentBinding;
import ua.cv.westward.blocker.ui.base.BaseFragment;
import ua.cv.westward.blocker.ui.component.ContactInitialsDrawable;
import ua.cv.westward.blocker.ui.component.SegmentedListDecoration;

@AndroidEntryPoint
public class SmsDetailFragment extends BaseFragment {

    static final String TAG = "SmsDetailScreen";

    private SmsDetailFragmentBinding binding;
    private SmsDetailViewModel viewModel;
    private SmsDetailAdapter adapter;

    @Nullable
    @Override
    public View onCreateView( @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState ) {
        binding = SmsDetailFragmentBinding.inflate( inflater, container, false );
        return binding.getRoot();
    }

    @Override
    public void onViewCreated( @NonNull View view, @Nullable Bundle savedInstanceState ) {
        super.onViewCreated( view, savedInstanceState );

        final String sender = requireArguments().getString( AppConstants.TAG_SMS_SENDER, "" );
        final AppCompatActivity activity = (AppCompatActivity) requireActivity();
        if( activity.getSupportActionBar() != null ) {
            activity.getSupportActionBar().setTitle( sender );
        }

        // Setup avatar
        final Context context = requireContext();
        final ContactInitialsDrawable drawable = new ContactInitialsDrawable(
            MaterialColors.getColor( binding.avatar, androidx.appcompat.R.attr.colorPrimary ),
            MaterialColors.getColor( binding.avatar, com.google.android.material.R.attr.colorOnPrimary ),
            ContactInitialsDrawable.extractInitials( sender )
        );
        binding.avatar.setImageDrawable( drawable );

        binding.smsList.setLayoutManager( new LinearLayoutManager( context ));
        binding.smsList.addItemDecoration( new SegmentedListDecoration( context ));
        adapter = new SmsDetailAdapter( context );
        binding.smsList.setAdapter( adapter );

        viewModel = new ViewModelProvider( this ).get( SmsDetailViewModel.class );
        viewModel.getSmsLiveData().observe( getViewLifecycleOwner(), list -> {
            adapter.submitList( list );
            binding.emptyView.setVisibility( (list == null || list.isEmpty()) ? View.VISIBLE : View.GONE );
        } );
        viewModel.getUIState().observe( getViewLifecycleOwner(), state ->
            state.messageTrigger.getMessage().ifPresent( this::showSnackbar )
        );
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
