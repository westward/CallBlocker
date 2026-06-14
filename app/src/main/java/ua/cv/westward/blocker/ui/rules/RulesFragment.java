package ua.cv.westward.blocker.ui.rules;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewGroup.MarginLayoutParams;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayoutMediator;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.RuleEditBinding;
import ua.cv.westward.blocker.databinding.RulesFragmentBinding;
import ua.cv.westward.blocker.model.entity.RuleEntity;
import ua.cv.westward.blocker.ui.base.BaseFragment;
import ua.cv.westward.blocker.utils.PhoneUtils;
import ua.cv.westward.blocker.utils.Utils;

@AndroidEntryPoint
public class RulesFragment extends BaseFragment {

    static final String TAG = "Rules";

    private RulesFragmentBinding binding;
    private RulesViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView( @NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState ) {
        binding = RulesFragmentBinding.inflate( inflater, container, false );
        return binding.getRoot();
    }

    @Override
    public void onViewCreated( @NonNull View view, @Nullable Bundle savedInstanceState ) {
        super.onViewCreated( view, savedInstanceState );

        binding.viewPager.setAdapter( new RulesPagerAdapter( this ));

        new TabLayoutMediator( binding.tabs, binding.viewPager, ( tab, position ) -> {
            tab.setText( position == 0 ? R.string.blacklist : R.string.whitelist );
        }).attach();

        binding.fab.setOnClickListener( v -> {
            int currentTab = binding.viewPager.getCurrentItem();
            showAddOrEditDialog( currentTab == 0 ? RuleEntity.TYPE_BLACKLIST : RuleEntity.TYPE_WHITELIST );
        });

        final View bottomNav = requireActivity().findViewById( R.id.bottom_nav );
        positionFabAboveBottomNav( bottomNav );

        viewModel = new ViewModelProvider( this ).get( RulesViewModel.class );
        viewModel.getUIState().observe( getViewLifecycleOwner(), state -> {
            state.messageTrigger.getMessage().ifPresent( this::showSnackbar );
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void positionFabAboveBottomNav( @NonNull View bottomNav ) {
        if( binding == null ) return;
        final int bottomNavHeight = bottomNav.getHeight();
        if( bottomNavHeight == 0 ) {
            bottomNav.post( () -> positionFabAboveBottomNav( bottomNav ) );
            return;
        }

        final int fabMarginSide = Utils.dpToPx( bottomNav.getContext(), 16 );
        final int fabMarginBottom = fabMarginSide + bottomNavHeight;

        final MarginLayoutParams lp = (MarginLayoutParams) binding.fab.getLayoutParams();
        lp.bottomMargin = fabMarginBottom;
        binding.fab.setLayoutParams( lp );
    }

    public void showAddOrEditDialog( int type ) {
        showAddOrEditDialog( new RuleEntity.Builder().type( type ).build(), true );
    }

    public void showAddOrEditDialog( @NonNull RuleEntity rule ) {
        showAddOrEditDialog( rule, false );
    }

    private void showAddOrEditDialog( @NonNull RuleEntity rule, boolean isNew ) {
        RuleEditBinding dlgBinding = RuleEditBinding.inflate( LayoutInflater.from( requireContext() ));

        if( !isNew ) {
            dlgBinding.number.setText( rule.phoneNumber );
            dlgBinding.note.setText( rule.note );
            dlgBinding.blockCalls.setChecked( rule.blockCalls );
            dlgBinding.blockSms.setChecked( rule.blockSms );
            dlgBinding.autoDelete.setChecked( rule.autoDelete );
        } else {
            dlgBinding.blockCalls.setChecked( true );
            dlgBinding.blockSms.setChecked( true );
            dlgBinding.autoDelete.setChecked( false );
        }

        dlgBinding.blacklistOptions.setVisibility( rule.type == RuleEntity.TYPE_BLACKLIST ? View.VISIBLE : View.GONE );

        int titleRes;
        if (rule.type == RuleEntity.TYPE_BLACKLIST) {
            titleRes = isNew ? R.string.add_to_blacklist : R.string.edit_blacklist_entry;
        } else {
            titleRes = isNew ? R.string.add : R.string.save; // Should probably have "Add to Whitelist"
        }
        
        int confirmRes = isNew ? R.string.add : R.string.save;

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
                final boolean autoDelete = dlgBinding.autoDelete.isChecked();

                if( isNew ) {
                    viewModel.post( R.id.action_add_number, new RuleEntity.Builder()
                        .type( rule.type )
                        .phoneNumber( PhoneUtils.normalizeNumber( number ))
                        .blockCalls( rule.type == RuleEntity.TYPE_BLACKLIST && blockCalls )
                        .blockSms( rule.type == RuleEntity.TYPE_BLACKLIST && blockSms )
                        .autoDelete( rule.type == RuleEntity.TYPE_BLACKLIST && autoDelete )
                        .note( note )
                        .build() );
                } else {
                    viewModel.post( R.id.action_update_number, rule.newBuilder()
                        .phoneNumber( PhoneUtils.normalizeNumber( number ))
                        .blockCalls( rule.type == RuleEntity.TYPE_BLACKLIST && blockCalls )
                        .blockSms( rule.type == RuleEntity.TYPE_BLACKLIST && blockSms )
                        .autoDelete( rule.type == RuleEntity.TYPE_BLACKLIST && autoDelete )
                        .note( note )
                        .build() );
                }
            })
            .setNegativeButton( R.string.cancel, null )
            .setCancelable( false )
            .show();
    }
}
