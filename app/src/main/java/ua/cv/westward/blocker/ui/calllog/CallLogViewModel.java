package ua.cv.westward.blocker.ui.calllog;

import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.Completable;
import io.reactivex.Single;
import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.model.entity.RuleEntity;
import ua.cv.westward.blocker.model.ui.UIEvent;
import ua.cv.westward.blocker.persistence.repository.CallLogRepository;
import ua.cv.westward.blocker.persistence.repository.RuleRepository;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.utils.RxUtils;
import ua.cv.westward.blocker.utils.Utils;

@HiltViewModel
public class CallLogViewModel extends BaseViewModel<CallLogState, CallLogState.Builder> {

    private static final String TAG = CallLogFragment.TAG;

    // ================================================================
    // region ViewModel

    private final CallLogRepository callLogRepository;
    private final RuleRepository ruleRepository;
    private final MutableLiveData<List<CallDisplayItem>> sectionedCalls;

    @Inject
    public CallLogViewModel( @NonNull CallLogRepository callLogRepository,
                             @NonNull RuleRepository ruleRepository ) {
        this.callLogRepository   = callLogRepository;
        this.ruleRepository = ruleRepository;

        // Use RxJava to query contacts asynchronously and build sectioned list
        this.sectionedCalls = new MutableLiveData<>();
        final CallLogItemsTransformer transformer = getWithContext( CallLogItemsTransformer::new );
        addSubscription( callLogRepository.getAllCalls()
            .map( transformer::fromCallList )
            .compose( RxUtils.applySchedulers() )
            .doOnNext( sectionedCalls::setValue )
            .ignoreElements()
            .onErrorComplete( ex -> {
                Utils.logError( getTag(), "Failed to build sectioned call list", ex );
                setState( stateBuilder()
                    .popupMessage( makeErrorMessage( R.string.call_log_load_error ))
                    .build() );
                return true; // Prevent error from crashing the stream
            })
            .subscribe() );
    }

    @NonNull
    @Override
    protected CallLogState.Builder buildInitialState() {
        return new CallLogState.Builder();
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
     */
    @NonNull
    public LiveData<List<CallDisplayItem>> getSectionedCalls() {
        return sectionedCalls;
    }

    // endregion

    // ================================================================
    // region UI Events

    @Override
    protected Completable handleUIEvent( @NonNull UIEvent uiEvent ) {
        final int id = uiEvent.getId();
        // Delete a call log entry.
        if( id == R.id.action_delete_number ) {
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
        return Completable.complete();
    }

    // endregion

    // ================================================================
    // region Business logic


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
