package ua.cv.westward.blocker.ui.smsdetail;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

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

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;

import java.util.Objects;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.SmsDetailFragmentBinding;
import ua.cv.westward.blocker.model.data.PhoneNumberInfo;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.ui.base.BaseFragment;
import ua.cv.westward.blocker.ui.component.ContactInitialsDrawable;
import ua.cv.westward.blocker.ui.component.SegmentedListDecoration;
import ua.cv.westward.blocker.ui.main.MainActivity;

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

        binding.smsList.setLayoutManager( new LinearLayoutManager( view.getContext() ));
        binding.smsList.addItemDecoration( new SegmentedListDecoration( view.getContext() ));
        adapter = new SmsDetailAdapter( view.getContext() );
        binding.smsList.setAdapter( adapter );

        viewModel = new ViewModelProvider( this ).get( SmsDetailViewModel.class );
        viewModel.getSmsLiveData().observe( getViewLifecycleOwner(), list -> {
            adapter.submitList( list );
            binding.emptyView.setVisibility( (list == null || list.isEmpty()) ? VISIBLE : GONE );
        });

        viewModel.getUIState().observe( getViewLifecycleOwner(), state -> {
            updateTopAppBar( state.entity.sender );
            updateNumberInfo( state.entity, state.numberInfo );
            state.messageTrigger.getMessage().ifPresent( this::showSnackbar );
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    /* Internal */

    @NonNull
    private String formatCarrier( @NonNull String carrier, @NonNull String defValue ) {
        return getString( R.string.carrier_name, Objects.toString( carrier, defValue ));
    }

    @NonNull
    private String formatPhoneType( @NonNull String numberType, @NonNull String defValue ) {
        return getString( R.string.number_type, Objects.toString( numberType, defValue ));
    }

    private void updateTopAppBar( String sender ) {
        final AppCompatActivity activity = (AppCompatActivity) requireActivity();
        if( activity.getSupportActionBar() != null ) {
            activity.getSupportActionBar().setTitle( sender );
        }

        // Set Contact image or Sender initials in toolbar
        final int bgColor = MaterialColors.getColor( binding.getRoot(), com.google.android.material.R.attr.colorPrimaryContainer );
        final int textColor = MaterialColors.getColor( binding.getRoot(), androidx.appcompat.R.attr.colorPrimary );
        final String initials = ContactInitialsDrawable.extractInitials( sender );
        final ContactInitialsDrawable drawable = new ContactInitialsDrawable( textColor, bgColor, initials );
        ((MainActivity) activity).setTrailingImageDrawable( drawable );
        ((MainActivity) activity).setTrailingImageVisibility( VISIBLE );
    }

    private void updateNumberInfo( @NonNull SmsEntity entity, @NonNull PhoneNumberInfo info ) {
        // Phone number info (country, carrier, type)
        final String unknownType = getString( R.string.unknown_type );
        if( StringUtils.isNotEmpty( info.description ) && !Strings.CS.equals( info.countryName, info.description )) {
            binding.countryName.setText( getString( R.string.country_name_region, info.countryName, info.description ));
        } else {
            binding.countryName.setText( getString( R.string.country_name, info.countryName ));
        }
        binding.carrierName.setText( formatCarrier( info.carrier, unknownType ));
        binding.phoneType.setText( formatPhoneType( info.numberType, unknownType ));

        // Sender status (blocked/unblocked)
        binding.status.setVisibility( entity.isBlocked ? VISIBLE : GONE );
    }
}
