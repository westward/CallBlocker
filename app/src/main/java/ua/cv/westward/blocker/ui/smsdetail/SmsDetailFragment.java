package ua.cv.westward.blocker.ui.smsdetail;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.databinding.SmsDetailFragmentBinding;
import ua.cv.westward.blocker.ui.base.BaseFragment;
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

        binding.smsList.setLayoutManager( new LinearLayoutManager( requireContext() ));
        binding.smsList.addItemDecoration( new SegmentedListDecoration( requireContext() ));
        adapter = new SmsDetailAdapter( requireContext() );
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
