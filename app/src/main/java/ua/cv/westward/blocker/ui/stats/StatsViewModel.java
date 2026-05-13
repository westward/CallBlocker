package ua.cv.westward.blocker.ui.stats;

import androidx.annotation.NonNull;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.Completable;
import io.reactivex.Single;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.stats.StatsPeriod;
import ua.cv.westward.blocker.model.ui.UIEvent;
import ua.cv.westward.blocker.persistence.repository.BlacklistRepository;
import ua.cv.westward.blocker.persistence.repository.StatsRepository;
import ua.cv.westward.blocker.persistence.settings.Metadata;
import ua.cv.westward.blocker.persistence.settings.Settings;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.utils.RxUtils;

@HiltViewModel
public class StatsViewModel extends BaseViewModel<StatsState, StatsState.Builder> {

    static final String TAG = "Stats";

    /* StatsViewModel */

    private final StatsRepository     statsRepository;
    private final BlacklistRepository blacklistRepository;
    private final Settings            settings;

    @Inject
    public StatsViewModel( @NonNull StatsRepository statsRepository,
                           @NonNull BlacklistRepository blacklistRepository,
                           @NonNull Settings settings ) {
        this.statsRepository     = statsRepository;
        this.blacklistRepository = blacklistRepository;
        this.settings            = settings;

        post( R.id.action_stats_reload );
    }

    @Override
    protected StatsState.Builder buildInitialState() {
        return new StatsState.Builder()
            .period( StatsPeriod.TODAY )
            .blockCalls( settings.getBoolean( Metadata.BLOCK_CALLS ))
            .blockSms( settings.getBoolean( Metadata.BLOCK_SMS ))
            .blockUnknown( settings.getBoolean( Metadata.BLOCK_UNKNOWN_CALLERS ));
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
        if( id == R.id.action_toggle_block_calls ) {
            return toggleBlockCalls( uiEvent );
        }
        if( id == R.id.action_toggle_block_sms ) {
            return toggleBlockSms( uiEvent );
        }
        if( id == R.id.action_toggle_block_unknown ) {
            return toggleBlockUnknown( uiEvent );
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
            .doOnSuccess( period -> setState( stateBuilder()
                .period( period )
                .isLoading( true )
                .build() ) )
            .flatMapCompletable( this::loadStatsForPeriod );
    }

    private Completable toggleBlockCalls( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( Boolean.class )
            .doOnSuccess( value -> {
                settings.setBoolean( Metadata.BLOCK_CALLS, value );
                setState( stateBuilder()
                    .blockCalls( value )
                    .popupMessage( makePopupMessage( value
                        ? R.string.stats_block_calls_on
                        : R.string.stats_block_calls_off ) )
                    .build() );
            } )
            .ignoreElement();
    }

    private Completable toggleBlockSms( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( Boolean.class )
            .doOnSuccess( value -> {
                settings.setBoolean( Metadata.BLOCK_SMS, value );
                setState( stateBuilder()
                    .blockSms( value )
                    .popupMessage( makePopupMessage( value
                        ? R.string.stats_block_sms_on
                        : R.string.stats_block_sms_off ) )
                    .build() );
            } )
            .ignoreElement();
    }

    private Completable toggleBlockUnknown( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( Boolean.class )
            .doOnSuccess( value -> {
                settings.setBoolean( Metadata.BLOCK_UNKNOWN_CALLERS, value );
                setState( stateBuilder()
                    .blockUnknown( value )
                    .popupMessage( makePopupMessage( value
                        ? R.string.stats_block_unknown_on
                        : R.string.stats_block_unknown_off ) )
                    .build() );
            } )
            .ignoreElement();
    }

    private Completable unblockNumber( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( String.class )
            .flatMapCompletable( number -> blacklistRepository.removeFromBlacklistByNumber( number )
                .compose( RxUtils.applyCompletableSchedulers() )
                .doOnComplete( () -> {
                    setState( stateBuilder()
                        .popupMessage( makePopupMessage( R.string.number_removed, number ) )
                        .isLoading( true )
                        .build() );
                    post( R.id.action_stats_reload );
                } ) );
    }
}

