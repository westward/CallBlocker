package ua.cv.westward.blocker.ui.stats;

import android.Manifest;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.chip.Chip;

import java.util.Collections;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.FragmentStatsBinding;
import ua.cv.westward.blocker.model.stats.StatsData;
import ua.cv.westward.blocker.model.stats.StatsPeriod;
import ua.cv.westward.blocker.ui.base.BaseFragment;
import ua.cv.westward.blocker.utils.ContactsUtils;

/**
 * Stats screen — shows hero numbers, a bar chart, top offenders, and quick switches.
 * <p>
 * Created by Vladimir Kuts on 11.05.2026.
 */
@AndroidEntryPoint
public class StatsFragment extends BaseFragment {

    private FragmentStatsBinding binding;
    private StatsViewModel       viewModel;
    private TopOffenderAdapter   offenderAdapter;

    // Launcher for READ_CONTACTS permission (needed for "block unknown callers" switch)
    private final ActivityResultLauncher<String> contactsPermissionLauncher =
        registerForActivityResult( new ActivityResultContracts.RequestPermission(), granted -> {
            if( granted ) {
                viewModel.post( R.id.action_stats_toggle_block_unknown, true );
            } else {
                // Keep switch OFF and inform user
                binding.switchBlockUnknown.setChecked( false );
                showSnackbar( R.string.stats_contacts_permission_denied, R.color.snackbar_error );
            }
        });

    // ================================================================
    // region Fragment lifecycle

    @Nullable
    @Override
    public View onCreateView( @NonNull LayoutInflater inflater,
                              @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState ) {
        binding = FragmentStatsBinding.inflate( inflater, container, false );
        return binding.getRoot();
    }

    @Override
    public void onViewCreated( @NonNull View view, @Nullable Bundle savedInstanceState ) {
        super.onViewCreated( view, savedInstanceState );

        offenderAdapter = new TopOffenderAdapter(
            number -> viewModel.post( R.id.action_stats_unblock_number, number ) );
        binding.topOffendersList.setLayoutManager( new LinearLayoutManager( requireContext() ) );
        binding.topOffendersList.setAdapter( offenderAdapter );
        binding.topOffendersList.setNestedScrollingEnabled( false );

        viewModel = new ViewModelProvider( this ).get( StatsViewModel.class );
        viewModel.getUIState().observe( getViewLifecycleOwner(), this::render );

        setupChips();
        setupSwitches();

        viewModel.loadStats();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    // endregion

    // ================================================================
    // region Render state

    private void render( @NonNull StatsState state ) {
        // Snackbar
        state.messageTrigger.getMessage().ifPresent( this::showSnackbar );

        // Loading indicator
        binding.statsProgressBar.setVisibility( state.isLoading ? View.VISIBLE : View.GONE );

        // Period chips — sync without triggering listeners
        updateChipSelection( state.period );

        // Switches — sync without triggering listeners (temporarily block them)
        binding.switchBlockCalls.setOnCheckedChangeListener( null );
        binding.switchBlockSms.setOnCheckedChangeListener( null );
        binding.switchBlockUnknown.setOnCheckedChangeListener( null );
        binding.switchBlockCalls.setChecked( state.blockCalls );
        binding.switchBlockSms.setChecked( state.blockSms );
        binding.switchBlockUnknown.setChecked( state.blockUnknown );
        setupSwitches();   // re-attach listeners

        // Stats data
        if( state.statsData != null ) {
            bindStats( state.statsData );
        }
    }

    private void bindStats( @NonNull StatsData data ) {
        // Hero cards
        binding.heroBlocked.setText( String.valueOf( data.blockedTotal ) );
        binding.heroBlockedSub.setText( getString( R.string.stats_sms_calls_split,
            data.blockedSms, data.blockedCalls ) );

        binding.heroPassed.setText( String.valueOf( data.passedTotal ) );
        binding.heroPassedSub.setText( getString( R.string.stats_sms_calls_split,
            data.passedSms, data.passedCalls ) );

        binding.heroBlockRate.setText( data.blockRatePercent() + "%" );
        binding.heroBlockRateSub.setText( getString( R.string.stats_block_rate_sub,
            data.blockedTotal + data.passedTotal ) );

        binding.heroBlacklist.setText( String.valueOf( data.blacklistSize ) );
        binding.heroBlacklistSub.setText( getString( R.string.stats_blacklist_sub ) );

        // Bar chart
        binding.barChart.setEntries( data.chartEntries.isEmpty()
            ? Collections.emptyList()
            : data.chartEntries );
        binding.chartEmptyLabel.setVisibility(
            data.chartEntries.isEmpty() ? View.VISIBLE : View.GONE );

        // Top offenders
        offenderAdapter.submitList( data.topOffenders );
        binding.topOffendersEmptyLabel.setVisibility(
            data.topOffenders.isEmpty() ? View.VISIBLE : View.GONE );
        binding.topOffendersList.setVisibility(
            data.topOffenders.isEmpty() ? View.GONE : View.VISIBLE );
    }

    // endregion

    // ================================================================
    // region Period chips

    private void setupChips() {
        binding.chipToday.setOnClickListener( v -> selectPeriod( StatsPeriod.TODAY ) );
        binding.chip7days.setOnClickListener( v -> selectPeriod( StatsPeriod.WEEK ) );
        binding.chip30days.setOnClickListener( v -> selectPeriod( StatsPeriod.MONTH ) );
        binding.chipAll.setOnClickListener( v -> selectPeriod( StatsPeriod.ALL ) );
    }

    private void selectPeriod( StatsPeriod period ) {
        viewModel.post( R.id.action_stats_select_period, period );
    }

    private void updateChipSelection( @NonNull StatsPeriod period ) {
        ((Chip) binding.chipToday).setChecked( period == StatsPeriod.TODAY );
        ((Chip) binding.chip7days).setChecked( period == StatsPeriod.WEEK );
        ((Chip) binding.chip30days).setChecked( period == StatsPeriod.MONTH );
        ((Chip) binding.chipAll).setChecked( period == StatsPeriod.ALL );
    }

    // endregion

    // ================================================================
    // region Quick switches

    private void setupSwitches() {
        binding.switchBlockCalls.setOnCheckedChangeListener( ( btn, checked ) ->
            viewModel.post( R.id.action_stats_toggle_block_calls, checked ) );

        binding.switchBlockSms.setOnCheckedChangeListener( ( btn, checked ) ->
            viewModel.post( R.id.action_stats_toggle_block_sms, checked ) );

        binding.switchBlockUnknown.setOnCheckedChangeListener( ( btn, checked ) -> {
            if( checked ) {
                if( ContactsUtils.hasContactsPermission( requireContext() ) ) {
                    viewModel.post( R.id.action_stats_toggle_block_unknown, true );
                } else {
                    // Don't persist yet — wait for permission result
                    binding.switchBlockUnknown.setChecked( false );
                    contactsPermissionLauncher.launch( Manifest.permission.READ_CONTACTS );
                }
            } else {
                viewModel.post( R.id.action_stats_toggle_block_unknown, false );
            }
        });
    }

    // endregion
}

