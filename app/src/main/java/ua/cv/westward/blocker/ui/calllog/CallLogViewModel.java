package ua.cv.westward.blocker.ui.calllog;

import static ua.cv.westward.blocker.persistence.settings.Metadata.BLOCK_UNKNOWN_CALLERS;
import static ua.cv.westward.blocker.persistence.settings.Metadata.CALL_LOG_FILTER;

import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.Completable;
import io.reactivex.Observable;
import io.reactivex.Single;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;
import io.reactivex.subjects.BehaviorSubject;
import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.model.entity.RuleEntity;
import ua.cv.westward.blocker.model.ui.ListFilter;
import ua.cv.westward.blocker.model.ui.ListFilters;
import ua.cv.westward.blocker.model.ui.UIEvent;
import ua.cv.westward.blocker.persistence.repository.CallLogRepository;
import ua.cv.westward.blocker.persistence.repository.RuleRepository;
import ua.cv.westward.blocker.persistence.settings.Settings;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.ui.base.FilteredList;
import ua.cv.westward.blocker.ui.base.ListFilterMenu;
import ua.cv.westward.blocker.utils.RxUtils;
import ua.cv.westward.blocker.utils.Utils;

@HiltViewModel
public class CallLogViewModel extends BaseViewModel<CallLogState, CallLogState.Builder> {

    private static final String TAG = CallLogFragment.TAG;

    /** How long to wait before resubscribing after the list stream fails. */
    private static final long RETRY_DELAY_MS = 5_000L;

    // ================================================================
    // region ViewModel

    private final CallLogRepository callLogRepository;
    private final RuleRepository ruleRepository;
    private final Settings settings;
    private final MutableLiveData<FilteredList<CallDisplayItem>> sectionedCalls;
    private final BehaviorSubject<ListFilter> filterSubject;

    @Inject
    public CallLogViewModel( @NonNull CallLogRepository callLogRepository,
                             @NonNull RuleRepository ruleRepository,
                             @NonNull Settings settings ) {
        this.callLogRepository = callLogRepository;
        this.ruleRepository = ruleRepository;
        this.settings = settings;
        // Use RxJava to query contacts asynchronously and build sectioned list
        this.sectionedCalls = new MutableLiveData<>();
        this.filterSubject = BehaviorSubject.createDefault( ListFilter.fromName( settings.getString( CALL_LOG_FILTER )));

        final CallLogItemsTransformer transformer = getWithContext( CallLogItemsTransformer::new );
        addSubscription( Observable.combineLatest(
                callLogRepository.getAllCalls(),
                filterSubject,
                CallLogViewModel::applyFilter )
            // The filter subject is pushed from the main thread, so combineLatest would emit
            // there too. observeOn( io ) moves the transformer — which hits the Contacts
            // provider per row — off the main thread; subscribeOn only moves subscription.
            .subscribeOn( Schedulers.io() )
            .observeOn( Schedulers.io() )
            .map( filtered -> new FilteredList<>(
                transformer.fromCallList( filtered.items, ListFilter.ALL ), filtered.emptyDueToFilter ))
            .observeOn( AndroidSchedulers.mainThread() )
            .doOnNext( sectionedCalls::setValue )
            // Runs on the main thread: observeOn delivers onError on its worker as well.
            .doOnError( ex -> {
                Utils.logError( getTag(), "Failed to build sectioned call list", ex );
                sectionedCalls.setValue( FilteredList.empty() );
                setState( stateBuilder()
                    .popupMessage( makeErrorMessage( R.string.call_log_load_error ))
                    .build() );
            })
            // Resubscribe instead of completing: a completed stream would leave the filter
            // control changing the toolbar icon while the list could never change again.
            .retryWhen( errors -> errors.delay( RETRY_DELAY_MS, TimeUnit.MILLISECONDS ))
            .subscribe() );
    }

    @NonNull
    @Override
    protected CallLogState.Builder buildInitialState() {
        return new CallLogState.Builder()
            .filter( ListFilter.fromName( settings.getString( CALL_LOG_FILTER )))
            .blockUnknownCallers( settings.getBoolean( BLOCK_UNKNOWN_CALLERS ));
    }

    @NonNull
    @Override
    protected String getTag() {
        return TAG;
    }

    /**
     * Returns a live list interleaved with {@link CallDisplayItem.Header} items that
     * divide calls into day-sections. Each {@link CallDisplayItem.Call} carries
     * a pre-computed {@code indexInSection} and {@code sectionCount} for use by the adapter.
     * The emitted value also says whether an empty list is empty because of the filter.
     */
    @NonNull
    public LiveData<FilteredList<CallDisplayItem>> getSectionedCalls() {
        return sectionedCalls;
    }

    // endregion

    // ================================================================
    // region UI Events

    @Override
    protected Completable handleUIEvent( @NonNull UIEvent uiEvent ) {
        final int id = uiEvent.getId();
        final ListFilter picked = ListFilterMenu.fromMenuItemId( id );
        if( picked != null ) {
            return selectFilter( picked );
        }
        // Delete a call log entry.
        else if( id == R.id.action_delete_number ) {
            return deleteNumber( uiEvent );
        }
        // Quick block: adds the caller to the blacklist blocking both calls and SMS.
        else if( id == R.id.action_block_number ) {
            return blockNumber( uiEvent );
        }
        else if( id == R.id.action_whitelist_number ) {
            return whitelistNumber( uiEvent );
        }
        // Ask which range of call log entries to delete.
        else if( id == R.id.action_delete_calls_prompt ) {
            return promptDeleteRange();
        }
        // Delete the call log entries in the chosen range.
        else if( id == R.id.action_delete_calls_range ) {
            return deleteRange( uiEvent );
        }
        // Call back
        else if( id == R.id.action_call_back ) {
            return callBackNumber( uiEvent );
        }
        // Copy phone number to clipboard
        else if( id == R.id.action_copy_number ) {
            return copyNumber( uiEvent );
        }
        // Add number to contacts
        else if( id == R.id.action_add_contact ) {
            return addContact( uiEvent );
        }
        // Find phone number
        else if( id == R.id.action_find_number ) {
            return findWithBrowser( uiEvent );
        }
        else if( id == R.id.action_unblock_number ) {
            return unblockNumber( uiEvent );
        }
        else if( id == R.id.action_undelete_number ) {
            return undeleteNumber( uiEvent );
        }
        // Re-read the "block all except contacts" setting; it may have changed in Settings.
        else if( id == R.id.action_reload_block_unknown ) {
            return reloadBlockUnknown();
        }
        // Toolbar shortcut for the "block all except contacts" setting.
        else if( id == R.id.action_toggle_block_unknown ) {
            return setBlockUnknown( uiEvent );
        }
        return Completable.complete();
    }

    // endregion

    // ================================================================
    // region Business logic


    @NonNull
    private static FilteredList<CallLogEntity> applyFilter( @NonNull List<CallLogEntity> calls,
                                                            @NonNull ListFilter filter ) {
        if( filter == ListFilter.ALL ) return new FilteredList<>( calls, false );
        final List<CallLogEntity> result = new ArrayList<>();
        for( CallLogEntity call : calls ) {
            if( ListFilters.matchesCall( call.callType == CallLogEntity.TYPE_BLOCKED, filter )) {
                result.add( call );
            }
        }
        return new FilteredList<>( result, !calls.isEmpty() && result.isEmpty() );
    }

    private Completable selectFilter( @NonNull ListFilter filter ) {
        return Completable.fromAction( () -> {
            settings.setString( CALL_LOG_FILTER, filter.name() );
            setState( stateBuilder().filter( filter ).build() );
            filterSubject.onNext( filter );
        });
    }

    private Completable addContact( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( CallLogEntity.class )
            .map( entity -> entity.phoneNumber )
            .doOnSuccess( number -> setState( stateBuilder()
                .navigateTo( CallLogState.Navigation.ADD_CONTACT, number )
                .build() ))
            .ignoreElement();
    }

    private Completable blockNumber( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( CallLogEntity.class )
            .flatMapSingle( entity -> ruleRepository.addRule(
                    new RuleEntity.Builder()
                        .type( RuleEntity.TYPE_BLACKLIST )
                        .phoneNumber( entity.phoneNumber )
                        .blockCalls( true )
                        .blockSms( true )
                        .note( "Blocked from call log" )
                        .build() )
                .toSingle( () -> entity ))
            .compose( RxUtils.applySingleSchedulers() )
            .doOnSuccess( entity -> setState( stateBuilder()
                .popupMessage( makePopupMessage( R.string.number_blocked, entity.phoneNumber )
                    .setActionText( getString( R.string.undo ))
                    .setActionCallback( () -> post( R.id.action_unblock_number, entity )))
                .build() ))
            .ignoreElement();
    }

    private Completable whitelistNumber( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( CallLogEntity.class )
            .flatMapSingle( entity -> ruleRepository.addRule(
                    new RuleEntity.Builder()
                        .type( RuleEntity.TYPE_WHITELIST )
                        .phoneNumber( entity.phoneNumber )
                        .blockCalls( false )
                        .blockSms( false )
                        .note( "Whitelisted from call log" )
                        .build() )
                .toSingle( () -> entity ))
            .compose( RxUtils.applySingleSchedulers() )
            .doOnSuccess( entity -> setState( stateBuilder()
                .popupMessage( makePopupMessage( R.string.number_whitelisted, entity.phoneNumber )
                    .setActionText( getString( R.string.undo ))
                    .setActionCallback( () -> post( R.id.action_unblock_number, entity )))
                .build() ))
            .ignoreElement();
    }

    private Completable callBackNumber( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( CallLogEntity.class )
            .map( entity -> entity.phoneNumber )
            .doOnSuccess( number -> setState( stateBuilder()
                .navigateTo( CallLogState.Navigation.CALL_BACK, number )
                .build() ))
            .ignoreElement();
    }

    private Completable copyNumber( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( CallLogEntity.class )
            .map( entity -> entity.phoneNumber )
            .doOnSuccess( number -> setState( stateBuilder()
                .navigateTo( CallLogState.Navigation.COPY_NUMBER, number )
                .build() ))
            .ignoreElement();
    }

    private Single<DeleteOption> countFor( @NonNull DeleteRange range, long now ) {
        final long cutoff = range.cutoff( now );
        return callLogRepository.countCallsOlderThan( cutoff )
            .map( count -> new DeleteOption( range, cutoff, count ));
    }

    private Completable deleteRange( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( DeleteOption.class )
            .flatMapSingle( option -> callLogRepository.deleteCallsOlderThan( option.cutoff )
                .toSingle( () -> option ))
            .compose( RxUtils.applySingleSchedulers() )
            .doOnSuccess( option -> setState( stateBuilder()
                .popupMessage( makePluralMessage( R.plurals.call_log_deleted, option.count, option.count ))
                .build() ))
            .ignoreElement();
    }

    private Completable deleteNumber( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( CallLogEntity.class )
            .flatMapSingle( entity -> callLogRepository.deleteCall( entity )
                .toSingle( () -> entity ))
            .compose( RxUtils.applySingleSchedulers() )
            .doOnSuccess( entity -> setState( stateBuilder()
                .popupMessage( makePopupMessage( R.string.number_deleted, entity.phoneNumber )
                    .setActionText( getString( R.string.undo ))
                    .setActionCallback( () -> post( R.id.action_undelete_number, entity )))
                .build() ))
            .ignoreElement();
    }

    private Completable findWithBrowser( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( CallLogEntity.class )
            .map( entity -> Uri.parse( AppConstants.GOOGLE_SEARCH_URL + Uri.encode( entity.phoneNumber )))
            .doOnSuccess( number -> setState( stateBuilder()
                .navigateTo( CallLogState.Navigation.FIND_WITH_BROWSER, number )
                .build() ))
            .ignoreElement();
    }

    /**
     * Counts each delete range against a single {@code now}, then hands the surviving
     * options to the UI.
     * <p>
     * The ranges are not always nested: in January "older than previous month" reaches
     * further back than "older than this year", and in February the two coincide. Sorting
     * by cutoff and dropping duplicates keeps the dialog ordered least-destructive-first
     * and free of identical rows in every month.
     */
    private Completable promptDeleteRange() {
        final long now = System.currentTimeMillis();
        return Single.zip(
                countFor( DeleteRange.ALL, now ),
                countFor( DeleteRange.BEFORE_PREV_MONTH, now ),
                countFor( DeleteRange.BEFORE_THIS_YEAR, now ),
                ( all, prevMonth, thisYear ) -> {
                    final List<DeleteOption> candidates =
                        new ArrayList<>( Arrays.asList( thisYear, prevMonth, all ));
                    candidates.sort( Comparator.comparingLong( option -> option.cutoff ));

                    final ArrayList<DeleteOption> options = new ArrayList<>();
                    long previousCutoff = Long.MIN_VALUE;
                    for( DeleteOption option : candidates ) {
                        if( option.count == 0 ) continue;                // nothing in this range
                        if( option.cutoff == previousCutoff ) continue;  // same range under another name
                        options.add( option );
                        previousCutoff = option.cutoff;
                    }
                    return options;
                })
            .compose( RxUtils.applySingleSchedulers() )
            .doOnSuccess( options -> {
                if( options.isEmpty() ) {
                    setState( stateBuilder()
                        .popupMessage( makePopupMessage( R.string.call_log_delete_nothing ))
                        .build() );
                } else {
                    setState( stateBuilder()
                        .navigateTo( CallLogState.Navigation.CONFIRM_DELETE, options )
                        .build() );
                }
            })
            .ignoreElement();
    }

    private Completable reloadBlockUnknown() {
        return Completable.fromAction( () -> setState( stateBuilder()
            .blockUnknownCallers( settings.getBoolean( BLOCK_UNKNOWN_CALLERS ))
            .build() ));
    }

    /**
     * Stores the value the event carries rather than flipping the current one, so the
     * fragment can ask for READ_CONTACTS before turning it on, and undo posts the opposite.
     * Both actions are listed in {@code repeatable_actions}: the setting can also change in
     * Settings, so a repeat of the last posted value is not a duplicate.
     */
    private Completable setBlockUnknown( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( Boolean.class )
            .doOnSuccess( enabled -> {
                settings.setBoolean( BLOCK_UNKNOWN_CALLERS, enabled );
                setState( stateBuilder()
                    .blockUnknownCallers( enabled )
                    .popupMessage( makePopupMessage( enabled
                            ? R.string.call_log_block_unknown_on
                            : R.string.call_log_block_unknown_off )
                        .setActionText( getString( R.string.undo ))
                        .setActionCallback( () -> post( R.id.action_toggle_block_unknown, !enabled )))
                    .build() );
            })
            .ignoreElement();
    }

    private Completable unblockNumber( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( CallLogEntity.class )
            .flatMapCompletable( entity -> ruleRepository.deleteRuleByNumber( entity.phoneNumber ))
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    private Completable undeleteNumber( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( CallLogEntity.class )
            .flatMapCompletable( callLogRepository::insertCall )
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    // endregion
}
