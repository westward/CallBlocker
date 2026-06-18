package ua.cv.westward.blocker.ui.sms.list;

import static ua.cv.westward.blocker.ui.sms.list.SmsListState.Navigation.SHARE_SMS;
import static ua.cv.westward.blocker.ui.sms.list.SmsListState.Navigation.SHOW_DETAIL;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.Completable;
import io.reactivex.Observable;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.entity.RuleEntity;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.model.ui.UIEvent;
import ua.cv.westward.blocker.persistence.repository.RuleRepository;
import ua.cv.westward.blocker.persistence.repository.SmsRepository;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.ui.sms.SmsDisplayItem;
import ua.cv.westward.blocker.ui.sms.SmsEntitySelection;
import ua.cv.westward.blocker.ui.sms.SmsFormatter;
import ua.cv.westward.blocker.utils.PhoneUtils;
import ua.cv.westward.blocker.utils.RxUtils;
import ua.cv.westward.blocker.utils.Utils;

@HiltViewModel
public class SmsListViewModel extends BaseViewModel<SmsListState, SmsListState.Builder> {

    private static final String TAG = SmsListFragment.TAG;

    // ================================================================
    // region ViewModel

    private final SmsRepository smsRepository;
    private final RuleRepository ruleRepository;
    private final MutableLiveData<List<SmsDisplayItem>> smsLiveData;

    @Inject
    public SmsListViewModel( @NonNull SmsRepository smsRepository, @NonNull RuleRepository ruleRepository ) {
        this.smsRepository       = smsRepository;
        this.ruleRepository = ruleRepository;
        this.smsLiveData = new MutableLiveData<>();

        final SmsItemsTransformer transformer = getWithContext( SmsItemsTransformer::new );
        addSubscription( smsRepository.getAllAggregated()
            .map( transformer::fromSmsList )
            .compose( RxUtils.applySchedulers() )
            .doOnNext( smsLiveData::setValue )
            .ignoreElements()
            .onErrorComplete( ex -> {
                // Log the error and show an empty list if the DB query fails for any reason.
                // This is a fallback to prevent the entire screen from breaking; the error will be visible in logs and can be fixed later.
                Utils.logError( getTag(), "Failed to load SMS messages", ex );
                smsLiveData.postValue( new ArrayList<>() );
                setState( stateBuilder()
                    .popupMessage( makeErrorMessage( R.string.sms_load_error ))
                    .build() );
                return true;
            })
            .subscribe() );
    }

    @NonNull
    @Override
    protected SmsListState.Builder buildInitialState() {
        return new SmsListState.Builder();
    }

    @NonNull
    @Override
    protected String getTag() {
        return TAG;
    }

    @NonNull
    public LiveData<List<SmsDisplayItem>> getSmsLiveData() {
        return smsLiveData;
    }

    // endregion

    // ================================================================
    // region UI Events

    @Override
    protected Completable handleUIEvent( @NonNull UIEvent uiEvent ) {
        final int id = uiEvent.getId();
        // Delete all messages from each selected sender
        if( id == R.id.action_delete_sms ) {
            return uiEvent.getRxPayload( SmsEntitySelection.class )
                .flatMapCompletable( selection -> delete( selection.messages ));
        }
        // Block all messages from each selected sender
        else if( id == R.id.action_block_sms ) {
            return uiEvent.getRxPayload( SmsEntitySelection.class )
                .flatMapCompletable( selection -> block( selection.messages ));
        }
        // Mark all messages from each selected sender as read
        else if( id == R.id.action_mark_read_sms ) {
            return uiEvent.getRxPayload( SmsEntitySelection.class )
                .flatMapCompletable( selection -> markAsRead( selection.messages ));
        }
        // Mark as read all SMS
        else if( id == R.id.action_mark_read_all ) {
            return markAsReadAll();
        }
        // Show SMS details: navigates to a detail screen
        else if( id == R.id.action_open_sms_details ) {
            return uiEvent.getRxPayload( SmsDisplayItem.Sms.class )
                .flatMapCompletable( this::showDetail );
        }
        // Clear selection — posted by the fragment after share/copy-text actions
        else if( id == R.id.action_selection_clear ) {
            return Completable.fromAction( () -> setState( stateBuilder()
                .selectionClear()
                .build() ));
        }
        // Toggle items selection
        else if( id == R.id.action_selection_toggle ) {
            return uiEvent.getRxPayload( SmsEntity.class )
                .doOnSuccess( entity -> setState( stateBuilder()
                    .selectionToggle( entity )
                    .build() ))
                .ignoreElement();
        }
        // Share the most-recent (displayed) message from each selected sender
        else if( id == R.id.action_share_sms ) {
            return uiEvent.getRxPayload( SmsEntitySelection.class )
                .flatMapCompletable( selection -> share( selection.messages ));
        }
        // Undo block SMS
        else if( id == R.id.action_unblock_sms ) {
            return uiEvent.getRxPayload( SmsEntitySelection.class )
                .flatMapCompletable( selection -> unblock( selection.messages ));
        }
        // Whitelist all messages from each selected sender
        else if( id == R.id.action_whitelist_sms ) {
            return uiEvent.getRxPayload( SmsEntitySelection.class )
                .flatMapCompletable( selection -> whitelist( selection.messages ));
        }
        // Undo delete SMS: re-inserts all previously deleted messages
        else if( id == R.id.action_undelete_sms ) {
            return uiEvent.getRxPayload( SmsEntitySelection.class )
                .flatMapCompletable( selection -> undelete( selection.messages ));
        }
        return Completable.complete();
    }

    // endregion

    // ================================================================
    // region Business logic

    private Completable block( @NonNull List<SmsEntity> items ) {
        return Observable.fromIterable( items )
            .map( entity -> PhoneUtils.normalizeNumber( entity.sender ))
            // For each sender, mark all their messages as blocked and add them to the blacklist.
            .flatMapCompletable( sender -> smsRepository.markAllBySenderAsBlocked( sender, true )
                .flatMapCompletable( count ->  ruleRepository.addRule( new RuleEntity.Builder()
                    .type( RuleEntity.TYPE_BLACKLIST )
                    .phoneNumber( sender )
                    .blockSms( true )
                    .blockCalls( true )
                    .note( "Blocked from SMS list" )
                    .build() )))
            .compose( RxUtils.applyCompletableSchedulers() )
            // After all senders are blocked, show a single popup message with the
            // total count of blocked senders and an undo option.
            .doOnComplete( () -> setState( stateBuilder()
                .selectionRemove( items )
                .popupMessage( makePopupMessage( R.string.sms_senders_blocked, items.size() )
                    .setActionText( getString( R.string.undo ) )
                    .setActionCallback( () -> post( R.id.action_unblock_sms, new SmsEntitySelection( items ))))
                .build() ));
    }

    /**
     * Deletes ALL messages from every selected sender group, then offers undo.
     * The selected items are only the representatives (most-recent) message per sender;
     * we use their senders to delete the entire conversation thread.
     */
    private Completable delete( @NonNull List<SmsEntity> items ) {
        return Observable.fromIterable( items )
            .map( entity -> PhoneUtils.normalizeNumber( entity.sender ))
            // Collect the unique senders from the selected group items.
            .reduce( new ArrayList<>(), SmsListViewModel::accumulateSenders )
            // Fetch all messages from those senders (needed for undo), then delete them all.
            .flatMap( senders -> smsRepository.getBySenders( senders )
                .flatMap( messages -> smsRepository.deleteAllBySenders( senders )
                    .toSingle( () -> messages )))
            .compose( RxUtils.applySingleSchedulers() )
            // Show a single popup message with the total count of deleted messages and an undo option.
            .doOnSuccess( messages -> setState( stateBuilder()
                .selectionRemove( items )
                .popupMessage( makePopupMessage( R.string.sms_deleted, messages.size() )
                    .setActionText( getString( R.string.undo ))
                    .setActionCallback( () -> post( R.id.action_undelete_sms, new SmsEntitySelection( messages ))))
                .build() ))
            .ignoreElement();
    }

    /**
     * Marks ALL messages from every selected sender as read.
     * The (selected) items are only the representatives (most-recent per sender);
     * we use their senders to reach the full conversation threads.
     */
    private Completable markAsRead( @NonNull List<SmsEntity> items ) {
        return Observable.fromIterable( items )
            .map( entity -> PhoneUtils.normalizeNumber( entity.sender ))
            .flatMapSingle( sender -> smsRepository.markAllBySenderAsUnread( sender, false ))
            // Sum up the total number of messages across all senders
            .reduce( 0, Integer::sum )
            .compose( RxUtils.applySingleSchedulers() )
            .doOnSuccess( count -> setState( stateBuilder()
                .selectionClear()
                .popupMessage( makePopupMessage( R.string.sms_marked_read, count ))
                .build() ))
            .ignoreElement();
    }

    private Completable markAsReadAll() {
        return smsRepository.markAllAsUnread( false )
            .compose( RxUtils.applySingleSchedulers() )
            .doOnSuccess( count -> setState( stateBuilder()
                .popupMessage( makePopupMessage( R.string.sms_list_marked_as_read, count ))
                .build() ))
            .ignoreElement();
    }

    private Completable share( @NonNull List<SmsEntity> items ) {
        return Observable.fromIterable( items )
            .map( entity -> PhoneUtils.normalizeNumber( entity.sender ))
            .reduce( new ArrayList<>(), SmsListViewModel::accumulateSenders )
            .flatMap( smsRepository::getBySenders )
            .map( messages -> new SmsFormatter().asText( messages ))
            .compose( RxUtils.applySingleSchedulers() )
            // Ask UI to share the selected messages as plain text (could be shared via SMS, email, etc.)
            .doOnSuccess( shareText -> setState( stateBuilder()
                .selectionClear()
                .navigateTo( SHARE_SMS, shareText )
                .build() ))
            .ignoreElement();
    }

    private Completable showDetail( @NonNull SmsDisplayItem.Sms item ) {
        return Completable.fromAction( () -> setState( stateBuilder()
            .navigateTo( SHOW_DETAIL, item )
            .build() ));
    }

    /**
     * Unblock each sender from the selection and mark their SMS as unblocked
     */
    private Completable unblock( @NonNull List<SmsEntity> items ) {
        return Observable.fromIterable( items )
            .map( entity -> PhoneUtils.normalizeNumber( entity.sender ))
            .flatMapCompletable( sender -> smsRepository.markAllBySenderAsBlocked( sender, false )
                .flatMapCompletable( count -> ruleRepository.deleteRuleByNumber( sender )))
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    private Completable undelete( @NonNull List<SmsEntity> items ) {
        return smsRepository.insert( items )
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    private Completable whitelist( @NonNull List<SmsEntity> items ) {
        return Observable.fromIterable( items )
            .map( entity -> PhoneUtils.normalizeNumber( entity.sender ))
            // For each sender, add them to the whitelist.
            .flatMapCompletable( sender -> ruleRepository.addRule( new RuleEntity.Builder()
                .type( RuleEntity.TYPE_WHITELIST )
                .phoneNumber( sender )
                .blockSms( false )
                .blockCalls( false )
                .note( "Whitelisted from SMS list" )
                .build() ))
            .compose( RxUtils.applyCompletableSchedulers() )
            .doOnComplete( () -> setState( stateBuilder()
                .selectionRemove( items )
                .popupMessage( makePopupMessage( R.string.number_whitelisted, items.get( 0 ).sender ))
                .build() ));
    }

    // endregion

    // ================================================================
    // region Mappers

    @NonNull
    private static ArrayList<String> accumulateSenders( @NonNull ArrayList<String> list, @NonNull String sender ) {
        list.add( sender );
        return list;
    }

    // endregion
}
