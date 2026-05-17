package ua.cv.westward.blocker.ui.stats;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import java.util.Collections;

import dagger.hilt.android.AndroidEntryPoint;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.StatsFragmentBinding;
import ua.cv.westward.blocker.model.stats.StatsData;
import ua.cv.westward.blocker.model.stats.StatsPeriod;
import ua.cv.westward.blocker.ui.base.BaseFragment;

/**
 * Stats screen — shows hero numbers, a bar chart, top offenders, and quick switches.
 * <p>
 * Created by Vladimir Kuts on 11.05.2026.
 */
@AndroidEntryPoint
public class StatsFragment extends BaseFragment {

    private StatsFragmentBinding binding;
    private StatsViewModel       viewModel;
    private TopOffenderAdapter   offenderAdapter;

    // ================================================================
    // region Fragment lifecycle

    @Nullable
    @Override
    public View onCreateView( @NonNull LayoutInflater inflater,@Nullable ViewGroup container, @Nullable Bundle savedInstanceState ) {
        binding = StatsFragmentBinding.inflate( inflater, container, false );
        return binding.getRoot();
    }

    @Override
    public void onViewCreated( @NonNull View view, @Nullable Bundle savedInstanceState ) {
        super.onViewCreated( view, savedInstanceState );

        offenderAdapter = new TopOffenderAdapter( requireContext(),
            number -> viewModel.post( R.id.action_stats_unblock_number, number ));
        binding.topOffendersList.setLayoutManager( new LinearLayoutManager( requireContext() ));
        binding.topOffendersList.setAdapter( offenderAdapter );
        binding.topOffendersList.setNestedScrollingEnabled( false );

        setupChips();

        viewModel = new ViewModelProvider( this ).get( StatsViewModel.class );
        viewModel.getUIState().observe( getViewLifecycleOwner(), state -> {
            renderState( state );
            // Optional snackbar
            state.messageTrigger.getMessage().ifPresent( this::showSnackbar );
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    // endregion

    // ================================================================
    // region Render state

    private void renderState( @NonNull StatsState state ) {
        // Loading indicator
        binding.statsProgressBar.setVisibility( state.isLoading ? VISIBLE : GONE );
        // Period chips — sync without triggering listeners
        updateChipSelection( state.period );
        // Stats data
        if( state.statsData != null ) {
            updateStats( state.statsData );
        }
    }

    private void updateStats( @NonNull StatsData data ) {
        // Hero cards
        binding.heroBlocked.setText( String.valueOf( data.blockedTotal ) );
        binding.heroBlockedSub.setText( getString( R.string.stats_sms_calls_split,
            data.blockedSms, data.blockedCalls ) );

        binding.heroPassed.setText( String.valueOf( data.passedTotal ) );
        binding.heroPassedSub.setText( getString( R.string.stats_sms_calls_split,
            data.passedSms, data.passedCalls ) );

        binding.heroBlockRate.setText( getString( R.string.stats_rate_percent, data.blockRatePercent() ));
        binding.heroBlockRateSub.setText( getString( R.string.stats_block_rate_sub,
            data.blockedTotal + data.passedTotal ) );

        binding.heroBlacklist.setText( String.valueOf( data.blacklistSize ) );
        binding.heroBlacklistSub.setText( getString( R.string.stats_blacklist_sub ) );

        // Bar chart
        binding.barChart.setEntries( data.chartEntries.isEmpty() ? Collections.emptyList() : data.chartEntries );
        binding.chartEmptyLabel.setVisibility( data.chartEntries.isEmpty() ? VISIBLE : GONE );

        // Top offenders
        offenderAdapter.submitList( data.topOffenders );
        binding.topOffendersEmptyLabel.setVisibility( data.topOffenders.isEmpty() ? VISIBLE : GONE );
        binding.topOffendersList.setVisibility( data.topOffenders.isEmpty() ? GONE : VISIBLE );
    }

    // endregion

    // ================================================================
    // region Period chips

    private void setupChips() {
        binding.chipToday.setOnClickListener( v -> selectPeriod( StatsPeriod.TODAY ));
        binding.chip7days.setOnClickListener( v -> selectPeriod( StatsPeriod.WEEK ));
        binding.chip30days.setOnClickListener( v -> selectPeriod( StatsPeriod.MONTH ));
        binding.chipAll.setOnClickListener( v -> selectPeriod( StatsPeriod.ALL ));
    }

    private void selectPeriod( StatsPeriod period ) {
        viewModel.post( R.id.action_stats_select_period, period );
    }

    private void updateChipSelection( @NonNull StatsPeriod period ) {
        binding.chipToday.setChecked( period == StatsPeriod.TODAY );
        binding.chip7days.setChecked( period == StatsPeriod.WEEK );
        binding.chip30days.setChecked( period == StatsPeriod.MONTH );
        binding.chipAll.setChecked( period == StatsPeriod.ALL );
    }

    // endregion
}

