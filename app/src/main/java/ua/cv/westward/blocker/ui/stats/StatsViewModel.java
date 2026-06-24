package ua.cv.westward.blocker.ui.stats;

import androidx.annotation.NonNull;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.Completable;
import io.reactivex.Single;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.stats.StatsPeriod;
import ua.cv.westward.blocker.model.ui.UIEvent;
import ua.cv.westward.blocker.persistence.repository.RuleRepository;
import ua.cv.westward.blocker.persistence.repository.StatsRepository;
import ua.cv.westward.blocker.persistence.settings.Metadata;
import ua.cv.westward.blocker.persistence.settings.Settings;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.utils.RxUtils;

@HiltViewModel
public class StatsViewModel extends BaseViewModel<StatsState, StatsState.Builder> {

    static final String TAG = "Stats";

    /* StatsViewModel */

    private final StatsRepository statsRepository;
    private final RuleRepository ruleRepository;
    private final Settings settings;

    @Inject
    public StatsViewModel( @NonNull StatsRepository statsRepository,
                           @NonNull RuleRepository ruleRepository,
                           @NonNull Settings settings ) {
        this.statsRepository     = statsRepository;
        this.ruleRepository = ruleRepository;
        this.settings = settings;

        post( R.id.action_stats_reload );
    }

    @Override
    protected StatsState.Builder buildInitialState() {
        StatsPeriod period;
        try {
            period = StatsPeriod.valueOf( settings.getString( Metadata.STATS_PERIOD ));
        } catch ( Exception e ) {
            period = StatsPeriod.TODAY;
        }

        return new StatsState.Builder()
            .period( period );
    }

    @NonNull
    @Override
    protected String getTag() { return TAG; }

    /* UI Events */

    @Override
    protected Completable handleUIEvent( @NonNull UIEvent uiEvent ) {
        final int id = uiEvent.getId();
        if( id == R.id.action_stats_select_period ) {
            return selectPeriod( uiEvent );
        }
        if( id == R.id.action_stats_reload ) {
            return reloadStats();
        }
        if( id == R.id.action_stats_unblock_number ) {
            return unblockNumber( uiEvent );
        }
        return Completable.complete();
    }

    /* Business logic */

    private Completable loadStatsForPeriod( @NonNull StatsPeriod period ) {
        return statsRepository.loadStats( period )
            .compose( RxUtils.applySingleSchedulers() )
            .doOnSuccess( data -> setState( stateBuilder()
                .statsData( data )
                .isLoading( false )
                .build() ))
            .ignoreElement();
    }

    private Completable reloadStats() {
        return Single.fromCallable( () -> requireState().period )
            .doOnSuccess( period -> setState( stateBuilder()
                .isLoading( true )
                .build() ) )
            .flatMapCompletable( this::loadStatsForPeriod );
    }

    private Completable selectPeriod( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( StatsPeriod.class )
            .doOnSuccess( period -> {
                settings.setString( Metadata.STATS_PERIOD, period.name() );
                setState( stateBuilder()
                    .period( period )
                    .isLoading( true )
                    .build() );
            } )
            .flatMapCompletable( this::loadStatsForPeriod );
    }

    private Completable unblockNumber( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( String.class )
            .flatMapCompletable( number -> ruleRepository.deleteRuleByNumber( number )
                .compose( RxUtils.applyCompletableSchedulers() )
                .doOnComplete( () -> {
                    setState( stateBuilder()
                        .popupMessage( makePopupMessage( R.string.number_removed, number ) )
                        .isLoading( true )
                        .build() );
                    post( R.id.action_stats_reload );
                } ));
    }
}

