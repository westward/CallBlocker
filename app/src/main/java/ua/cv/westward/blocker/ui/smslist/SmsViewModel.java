package ua.cv.westward.blocker.ui.smslist;

import static com.google.android.material.listitem.ListItemLayout.POSITION_FIRST;
import static com.google.android.material.listitem.ListItemLayout.POSITION_LAST;
import static com.google.android.material.listitem.ListItemLayout.POSITION_MIDDLE;
import static com.google.android.material.listitem.ListItemLayout.POSITION_SINGLE;
import static ua.cv.westward.blocker.ui.smslist.SmsListState.Navigation.SHARE_SMS;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.Completable;
import io.reactivex.Observable;
import io.reactivex.Single;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.entity.BlacklistEntity;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.model.entity.SmsGroupSummary;
import ua.cv.westward.blocker.model.ui.UIEvent;
import ua.cv.westward.blocker.persistence.repository.BlockerRepository;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.utils.DateUtils;
import ua.cv.westward.blocker.utils.RxUtils;
import ua.cv.westward.blocker.utils.Utils;

@HiltViewModel
public class SmsViewModel extends BaseViewModel<SmsListState, SmsListState.Builder> {

    private static final String TAG = SmsListFragment.TAG;

    // ================================================================
    // region ViewModel

    private final BlockerRepository repository;
    private final LiveData<List<SmsListItem>> smsLiveData;

    @Inject
    public SmsViewModel( @NonNull BlockerRepository repository ) {
        this.repository  = repository;
        this.smsLiveData = Transformations.map( repository.getGroupedSmsSummaries(), SmsViewModel::transformToListItems );

        addSubscription( getUIEvents()
            .distinctUntilChanged()
            .concatMapCompletable( uiEvent -> handleUIEvent( uiEvent )
                .onErrorComplete( ex -> handleUIError( uiEvent, ex )))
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
    public LiveData<List<SmsListItem>> getSmsLiveData() {
        return smsLiveData;
    }

    // endregion

    // ================================================================
    // region UI Events

    private Completable handleUIEvent( @NonNull UIEvent uiEvent ) {
        final int id = uiEvent.getId();
        // Delete single SMS message
        if( id == R.id.action_delete_sms ) {
            return Single.fromCallable( () -> uiEvent.getPayload( SmsEntity.class ))
                .flatMapCompletable( this::deleteSms );
        }
        // Quick block: adds the sender to the blacklist blocking both calls and SMS.
        else if( id == R.id.action_block_sms ) {
            return Single.fromCallable( () -> uiEvent.getPayload( SmsEntity.class ))
                .flatMapCompletable( this::blockSms );
        }
        // Toggle items selection
        else if( id == R.id.action_selection_toggle ) {
            return Completable.fromAction( () -> {
                final long itemId = uiEvent.getPayload( Long.class );
                toggleSelection( itemId );
            });
        }
        // Clear selection — posted by the fragment after share/copy-text actions
        else if( id == R.id.action_selection_clear ) {
            return Completable.fromAction( this::clearSelection );
        }
        // Block selected SMS messages
        else if( id == R.id.action_bulk_block_sms ) {
            return blockSelectedSms();
        }
        // Mark selected SMS messages as read
        else if( id == R.id.action_bulk_mark_read_sms ) {
            return markAsReadSelectedSms();
        }
        // Share SMS selection
        else if( id == R.id.action_bulk_share_sms ) {
            return shareSelectedSMS();
        }
        // Delete selected SMS messages
        else if( id == R.id.action_bulk_delete_sms ) {
            return deleteSelectedSms();
        }
        // Undo block SMS
        else if( id == R.id.action_undo_block_sms ) {
            return Single.fromCallable( () -> uiEvent.getPayload( SmsEntity.class ))
                .flatMapCompletable( this::unblockSms );
        }
        // Undo delete single SMS
        else if( id == R.id.action_undo_delete_sms ) {
            return Single.fromCallable( () -> uiEvent.getPayload( SmsEntity.class ))
                .flatMapCompletable( repository::insertSms )
                .compose( RxUtils.applyCompletableSchedulers() );
        }
        // Undo block SMS selection
        else if( id == R.id.action_undo_bulk_block_sms ) {
            return Single.fromCallable( () -> uiEvent.getPayload( SmsEntitySelection.class ))
                .flatMapCompletable( this::unblockSmsSelection );
        }
        // Undo delete SMS selection
        else if( id == R.id.action_undo_bulk_delete_sms ) {
            return Single.fromCallable( () -> uiEvent.getPayload( SmsEntitySelection.class ))
                .flatMapCompletable( selection -> repository.insertSms( selection.messages ))
                .compose( RxUtils.applyCompletableSchedulers() );
        }
        return Completable.complete();
    }

    private boolean handleUIError( @NonNull UIEvent event, @NonNull Throwable ex ) {
        Utils.logError( TAG, "Failed to handle UIEvent %s", ex, event.getId() );
        setState( stateBuilder()
            .popupMessage( makePopupMessage( R.string.ui_event_failed ))
            .build() );
        return true;
    }

    // endregion

    // ================================================================
    // region Selection

    /**
     * Clears all selected items, exiting selection mode. Must be called on the main thread.
     */
    private void clearSelection() {
        setState( stateBuilder()
            .selectedIds( Collections.emptySet() )
            .build() );
    }

    @NonNull
    private Set<Long> getSelectedIds() {
        final SmsListState state = getUIState().getValue();
        return new HashSet<>( state != null ? state.selectedIds : Collections.emptySet() );
    }

    @NonNull
    private Set<Long> toggleSelectedId( long id ) {
        final Set<Long> ids = getSelectedIds();
        if( ids.contains( id )) {
            ids.remove( id );
        } else {
            ids.add( id );
        }
        return ids;
    }

    /**
     * Toggles selection for the given SMS message ID.
     * If not currently selected, it is added to the selection set.
     * If already selected, it is removed. Must be called on the main thread.
     */
    private void toggleSelection( long id ) {
        setState( stateBuilder()
            .selectedIds( toggleSelectedId( id ))
            .build() );
    }

    // endregion

    // ================================================================
    // region Business logic

    private Completable blockSms( @NonNull SmsEntity entity ) {
        return Single.fromCallable( () -> repository.normalizeNumber( entity.sender ))
            .flatMapCompletable( sender -> repository.markAllSmsAsBlocked( sender, true )
                .andThen( Single.fromCallable( () -> new BlacklistEntity.Builder()
                    .phoneNumber( sender )
                    .blockSms( true )
                    .blockCalls( true )
                    .note( "Blocked from SMS list" )
                    .build() ))
                .flatMapCompletable( repository::addToBlacklist )
                .compose( RxUtils.applyCompletableSchedulers() )
                .andThen( Completable.fromAction( () -> setState( stateBuilder()
                    .popupMessage( makePopupMessage( R.string.sms_blocked, 1 )
                        .setActionText( getString( R.string.undo ))
                        .setActionCallback( () -> post( R.id.action_undo_block_sms, entity )))
                    .build() )))
            );
    }

    private Completable deleteSms( @NonNull SmsEntity entity ) {
        return repository.deleteSms( entity )
            .compose( RxUtils.applyCompletableSchedulers() )
            .andThen( Completable.fromAction( () -> {
                setState( stateBuilder()
                    .popupMessage( makePopupMessage( R.string.sms_deleted, 1 )
                        .setActionText( getString( R.string.undo ))
                        .setActionCallback( () -> post( R.id.action_undo_delete_sms, entity )))
                    .build() );
            } ));

        //fixme
/*
                // If the deleted SMS was selected, also remove it from the selection set.
                final Set<Long> selectedIds = getSelectedIds();
                if( selectedIds.contains( entity.id )) {
                    selectedIds.remove( entity.id );
                    builder.selectedIds( selectedIds );
                }
            }));
*/
    }

    private Completable blockSelectedSms() {
        return Single.fromCallable( this::getSelectedIds )
            .flatMap( repository::getSmsByIds )
            .flatMap( messages ->
                Observable.fromIterable( messages )
                    // Get unique senders from the selected messages
                    .map( entity -> repository.normalizeNumber( entity.sender ))
                    .distinct()
                    // Mark all SMS from these senders as blocked
                    .flatMapCompletable( sender -> repository.markAllSmsAsBlocked( sender, true )
                        .andThen( Single.fromCallable( () -> new BlacklistEntity.Builder()
                            .phoneNumber( sender )
                            .blockSms( true )
                            .blockCalls( true )
                            .note( "Blocked from SMS list" )
                            .build() ))
                        .flatMapCompletable( repository::addToBlacklist ))
                    .toSingle( () -> messages ))
            .compose( RxUtils.applySingleSchedulers() )
            // After all senders are blocked, show a single popup message with the
            // total count of blocked messages and an undo option.
            .doOnSuccess( messages -> setState( stateBuilder()
                .selectedIds( Collections.emptySet() )
                .popupMessage( makePopupMessage( R.string.sms_blocked, messages.size() )
                    .setActionText( getString( R.string.undo ))
                    .setActionCallback( () -> post( R.id.action_undo_bulk_block_sms, new SmsEntitySelection( messages ))))
                .build() ))
            .ignoreElement();
    }

    private Completable deleteSelectedSms() {
        return Single.fromCallable( this::getSelectedIds )
            .flatMap( ids -> repository.getSmsByIds( ids )
                .flatMap( messages -> repository.deleteSelectedSms( ids )
                    // Pass the deleted messages downstream for the undo action
                    .toSingle( () -> messages )))
            .compose( RxUtils.applySingleSchedulers() )
            // After deletion, show a single popup message with the total count
            // of deleted messages and an undo option.
            .doOnSuccess( messages -> setState( stateBuilder()
                .selectedIds( Collections.emptySet() )
                .popupMessage( makePopupMessage( R.string.sms_deleted, messages.size() )
                    .setActionText( getString( R.string.undo ))
                    .setActionCallback( () -> post( R.id.action_undo_bulk_delete_sms, new SmsEntitySelection( messages ))))
                    .build() ))
            .ignoreElement();
    }

    private Completable markAsReadSelectedSms() {
        return Single.fromCallable( this::getSelectedIds )
            .flatMapCompletable( ids -> repository.markSelectedSmsAsUnread( ids, false ))
            .compose( RxUtils.applyCompletableSchedulers() )
            .andThen( Completable.fromAction( () -> setState( stateBuilder()
                .selectedIds( Collections.emptySet() )
                .popupMessage( makePopupMessage( R.string.sms_marked_read, getSelectedIds().size() ))
                .build() )));
    }

    private Completable shareSelectedSMS() {
        return Single.fromCallable( this::getSelectedIds )
            .flatMapCompletable( ids -> repository.getSmsByIds( ids )
            .map( SmsViewModel::formatSmsListAsText )
            .compose( RxUtils.applySingleSchedulers() )
            // Ask UI to share the selected messages as plain text (could be shared via SMS, email, etc.)
            .doOnSuccess( shareText -> setState( stateBuilder()
                .selectedIds( Collections.emptySet() )
                .navigateTo( SHARE_SMS, shareText )
                .build() ))
           .ignoreElement() );
    }

    private Completable unblockSms( @NonNull SmsEntity entity ) {
        return Single.fromCallable( () -> repository.normalizeNumber( entity.sender ))
            .flatMapCompletable( sender -> repository.markAllSmsAsBlocked( sender, false )
                .andThen( repository.removeFromBlacklistByNumber( sender )))
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    private Completable unblockSmsSelection( @NonNull SmsEntitySelection selection ) {
        // Unblock each sender from the selection and mark their SMS as unblocked
        return Observable.fromIterable( selection.messages )
            .map( entity -> repository.normalizeNumber( entity.sender ))
            .distinct()
            .flatMapCompletable( sender -> repository.markAllSmsAsBlocked( sender, false )
                .andThen( repository.removeFromBlacklistByNumber( sender )))
            .compose( RxUtils.applyCompletableSchedulers() );
    }


    // endregion

    // ================================================================
    // region Mappers

    @NonNull
    private static String formatSmsListAsText( @NonNull List<SmsEntity> list ) {
        final StringBuilder sb = new StringBuilder();
        for( int i = 0; i < list.size(); i++ ) {
            if (i > 0) sb.append( "\n\n---\n\n" );      // clear separator between messages
            sb.append( formatSmsAsText( list.get( i )));
        }
        return sb.toString();
    }

    @NonNull
    private static String formatSmsAsText( @NonNull SmsEntity sms ) {
        return "From: "    + sms.sender + "\n"
            +  "Date: "    + DateUtils.formatDateTime( sms.timestamp ) + "\n"
            +  "Message: " + sms.body;
    }

    @NonNull
    private static List<SmsListItem> transformToListItems( @NonNull List<SmsGroupSummary> messages ) {
        final int size = messages.size();
        final List<SmsListItem> result = new ArrayList<>( size );
        for( int i = 0; i < size; i++ ) {
            final SmsGroupSummary summary = messages.get(i);
            final int position;
            if( size == 1 ) {
                position = POSITION_SINGLE;
            } else if( i == 0 ) {
                position = POSITION_FIRST;
            } else if( i == size - 1 ) {
                position = POSITION_LAST;
            } else {
                position = POSITION_MIDDLE;
            }
            result.add( new SmsListItem( summary, position ));
        }
        return result;
    }

    // endregion
}
