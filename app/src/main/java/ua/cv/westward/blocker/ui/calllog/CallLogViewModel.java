package ua.cv.westward.blocker.ui.calllog;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.Completable;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.entity.BlacklistEntity;
import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.model.ui.UIEvent;
import ua.cv.westward.blocker.persistence.repository.BlacklistRepository;
import ua.cv.westward.blocker.persistence.repository.CallLogRepository;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.utils.ContactInfo;
import ua.cv.westward.blocker.utils.ContactsUtils;
import ua.cv.westward.blocker.utils.DateUtils;
import ua.cv.westward.blocker.utils.RxUtils;

@HiltViewModel
public class CallLogViewModel extends BaseViewModel<CallLogState, CallLogState.Builder> {

    private static final String TAG = CallLogFragment.TAG;

    // ================================================================
    // region ViewModel

    private final CallLogRepository callLogRepository;
    private final BlacklistRepository blacklistRepository;
    private final LiveData<List<CallDisplayItem>> sectionedCalls;

    @Inject
    public CallLogViewModel( @NonNull CallLogRepository callLogRepository,
                             @NonNull BlacklistRepository blacklistRepository ) {
        this.callLogRepository   = callLogRepository;
        this.blacklistRepository = blacklistRepository;

        // Use RxJava to query contacts asynchronously and build sectioned list
        this.sectionedCalls = new MutableLiveData<>();
        callLogRepository.getAllCalls()
            .toObservable()
            .subscribeOn( Schedulers.computation() )
            .map( calls -> buildSectionedList( calls ))
            .observeOn( AndroidSchedulers.mainThread() )
            .subscribe(
                sectionedList -> ((MutableLiveData<List<CallDisplayItem>>) sectionedCalls).setValue( sectionedList ),
                throwable -> {
                    logError( "Failed to build sectioned call list", throwable );
                    ((MutableLiveData<List<CallDisplayItem>>) sectionedCalls).setValue( new ArrayList<>() );
                }
            );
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
     * Returns a live list interleaved with {@link CallDisplayItem.Date} items that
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
        // Delete all call log entries.
        else if( id == R.id.action_delete_all_calls ) {
            return callLogRepository.deleteAllCalls()
                .compose( RxUtils.applyCompletableSchedulers() );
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

    /**
     * Builds a sectioned call list with contact information. Returns a list interleaved with
     * {@link CallDisplayItem.Date} items that divide calls into day-sections. Each
     * {@link CallDisplayItem.Call} carries pre-computed {@code indexInSection} and {@code sectionCount},
     * plus resolved {@link ContactInfo} if available.
     */
    @NonNull
    private List<CallDisplayItem> buildSectionedList( @NonNull List<CallLogEntity> calls ) {
        final List<CallDisplayItem> result = new ArrayList<>();
        if( calls.isEmpty() ) return result;

        // Group consecutive entries that share the same calendar day.
        List<List<CallLogEntity>> groups    = new ArrayList<>();
        List<String>              groupDates = new ArrayList<>();
        List<CallLogEntity>       current   = null;
        String                    currentDate = null;

        for( CallLogEntity entry : calls ) {
            final String date = DateUtils.formatSectionDate( entry.timestamp );
            if ( !date.equals( currentDate )) {
                current = new ArrayList<>();
                groups.add( current );
                groupDates.add( date );
                currentDate = date;
            }
            current.add( entry );
        }

        // Build the flat list: header → items, filling section-position fields and querying contact info.
        for( int g = 0; g < groups.size(); g++ ) {
            result.add( new CallDisplayItem.Date( groupDates.get( g )));
            final List<CallLogEntity> group = groups.get( g );
            final int count = group.size();
            for( int i = 0; i < count; i++ ) {
                final CallLogEntity entity = group.get( i );
                entity.indexInSection = i;
                entity.sectionCount = count;

                // Query contact info for this phone number
                final ContactInfo contactInfo = getWithContext( context ->
                    ContactsUtils.getContactInfo( context, entity.phoneNumber ));
                result.add( new CallDisplayItem.Call( entity, contactInfo ));
            }
        }
        return result;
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
            .flatMapSingle( entity -> blacklistRepository.addToBlacklist(
                    new BlacklistEntity.Builder()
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
            .map( entity -> entity.phoneNumber )
            .doOnSuccess( number -> setState( stateBuilder()
                .navigateTo( CallLogState.Navigation.FIND_WITH_BROWSER, number )
                .build() ))
            .ignoreElement();
    }

    private Completable unblockNumber( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( CallLogEntity.class )
            .flatMapCompletable( entity -> blacklistRepository.removeFromBlacklistByNumber( entity.phoneNumber ))
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    private Completable undeleteNumber( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( CallLogEntity.class )
            .flatMapCompletable( callLogRepository::insertCall )
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    // endregion
}
