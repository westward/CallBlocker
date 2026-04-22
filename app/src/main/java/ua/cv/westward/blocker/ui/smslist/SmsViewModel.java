package ua.cv.westward.blocker.ui.smslist;

import static com.google.android.material.listitem.ListItemLayout.POSITION_FIRST;
import static com.google.android.material.listitem.ListItemLayout.POSITION_LAST;
import static com.google.android.material.listitem.ListItemLayout.POSITION_MIDDLE;
import static com.google.android.material.listitem.ListItemLayout.POSITION_SINGLE;
import static ua.cv.westward.blocker.ui.smslist.SmsListState.Navigation.SHARE_SMS;
import static ua.cv.westward.blocker.ui.smslist.SmsListState.Navigation.SHOW_DETAIL;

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
import ua.cv.westward.blocker.persistence.repository.BlacklistRepository;
import ua.cv.westward.blocker.persistence.repository.SmsRepository;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.utils.DateUtils;
import ua.cv.westward.blocker.utils.RxUtils;
import ua.cv.westward.blocker.utils.Utils;

@HiltViewModel
public class SmsViewModel extends BaseViewModel<SmsListState, SmsListState.Builder> {

    private static final String TAG = SmsListFragment.TAG;

    // ================================================================
    // region ViewModel

    private final SmsRepository smsRepository;
    private final BlacklistRepository blacklistRepository;
    private final LiveData<List<SmsListItem>> smsLiveData;

    @Inject
    public SmsViewModel( @NonNull SmsRepository smsRepository,
                         @NonNull BlacklistRepository blacklistRepository ) {
        this.smsRepository       = smsRepository;
        this.blacklistRepository = blacklistRepository;
        this.smsLiveData = Transformations.map( smsRepository.getGroupedSummaries(), SmsViewModel::transformToListItems );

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
        // Delete single SMS group (swipe): removes every message from that sender
        if( id == R.id.action_delete_sms ) {
            return uiEvent.getPayloadSingle( SmsEntity.class )
                .flatMapCompletable( this::deleteSms );
        }
        // Quick block: adds the sender to the blacklist blocking both calls and SMS.
        else if( id == R.id.action_block_sms ) {
            return uiEvent.getPayloadSingle( SmsEntity.class )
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
        // Block selected SMS groups
        else if( id == R.id.action_bulk_block_sms ) {
            return blockSelectedSms();
        }
        // Mark all messages from each selected sender as read
        else if( id == R.id.action_bulk_mark_read_sms ) {
            return markAsReadSelectedSms();
        }
        // Share the most-recent (displayed) message from each selected sender
        else if( id == R.id.action_bulk_share_sms ) {
            return shareSelectedSMS();
        }
        // Delete all messages from each selected sender
        else if( id == R.id.action_bulk_delete_sms ) {
            return deleteSelectedSms();
        }
        // Show SMS details: navigates to a detail screen
        else if( id == R.id.action_open_sms_details ) {
            return uiEvent.getPayloadSingle( SmsEntity.class )
                .flatMapCompletable( this::showSmsDetails );
        }
        // Undo block SMS
        else if( id == R.id.action_undo_block_sms ) {
            return uiEvent.getPayloadSingle( SmsEntity.class )
                .flatMapCompletable( this::unblockSms );
        }
        // Undo block SMS selection
        else if( id == R.id.action_undo_bulk_block_sms ) {
            return uiEvent.getPayloadSingle( SmsEntitySelection.class )
                .flatMapCompletable( this::unblockSmsSelection );
        }
        // Undo delete (both single-group and bulk): re-inserts all previously deleted messages
        else if( id == R.id.action_undo_bulk_delete_sms ) {
            return uiEvent.getPayloadSingle( SmsEntitySelection.class )
                .flatMapCompletable( this::undeleteSmsSelection );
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
        return Single.fromCallable( () -> blacklistRepository.normalizeNumber( entity.sender ))
            .flatMapCompletable( sender -> smsRepository.markAllBySenderAsBlocked( sender, true )
                .flatMap( count -> Single.fromCallable( () -> new BlacklistEntity.Builder()
                    .phoneNumber( sender )
                    .blockSms( true )
                    .blockCalls( true )
                    .note( "Blocked from SMS list" )
                    .build() ))
                .flatMapCompletable( blacklistRepository::addToBlacklist )
                .compose( RxUtils.applyCompletableSchedulers() )
                .andThen( Completable.fromAction( () -> setState( stateBuilder()
                    .popupMessage( makePopupMessage( R.string.sms_senders_blocked, 1 )
                        .setActionText( getString( R.string.undo ))
                        .setActionCallback( () -> post( R.id.action_undo_block_sms, entity )))
                    .build() )))
            );
    }

    /**
     * Deletes ALL messages from the swipe-deleted group's sender, then offers undo.
     * The undo re-inserts every deleted message, not just the displayed one.
     */
    private Completable deleteSms( @NonNull SmsEntity entity ) {
        return smsRepository.getBySender( entity.sender )
            .flatMap( allMessages ->
                smsRepository.deleteAllBySender( entity.sender )
                    .toSingle( () -> allMessages ))
            .compose( RxUtils.applySingleSchedulers() )
            .doOnSuccess( allMessages -> setState( stateBuilder()
                .popupMessage( makePopupMessage( R.string.sms_deleted, allMessages.size() )
                    .setActionText( getString( R.string.undo ))
                    .setActionCallback( () -> post( R.id.action_undo_bulk_delete_sms, new SmsEntitySelection( allMessages ))))
                .build() ))
            .ignoreElement();
    }

    private Completable blockSelectedSms() {
        return Single.fromCallable( this::getSelectedIds )
            .flatMap( smsRepository::getByIds )
            .flatMap( list -> Observable.fromIterable( list )
                // Get unique senders from the selected messages
                .map( entity -> blacklistRepository.normalizeNumber( entity.sender ))
                // For each sender: mark all SMS as blocked and add to the blacklist,
                .flatMapCompletable( sender -> smsRepository.markAllBySenderAsBlocked( sender, true )
                    .flatMapCompletable( count -> Single.fromCallable( () ->
                            new BlacklistEntity.Builder()
                                .phoneNumber( sender )
                                .blockSms( true )
                                .blockCalls( true )
                                .note( "Blocked from SMS list" )
                                .build() )
                        .flatMapCompletable( blacklistRepository::addToBlacklist ) ))
                .toSingle( () -> list ))
            // Scheduler applied to the whole chain — including getByIds — so no DB
            // work ever leaks onto the main thread.
            .compose( RxUtils.applySingleSchedulers() )
            // After all senders are blocked, show a single popup message with the
            // total count of blocked messages and an undo option.
            .doOnSuccess( list -> setState( stateBuilder()
                .selectedIds( Collections.emptySet() )
                .popupMessage( makePopupMessage( R.string.sms_senders_blocked, list.size() )
                    .setActionText( getString( R.string.undo ))
                    .setActionCallback( () -> post( R.id.action_undo_bulk_block_sms, new SmsEntitySelection( list ))))
                .build() ))
            .ignoreElement();
    }

    /**
     * Deletes ALL messages from every selected sender group, then offers undo.
     * The selected IDs identify the representative (most-recent) message per sender;
     * we use their senders to delete the entire conversation thread.
     */
    private Completable deleteSelectedSms() {
        return Single.fromCallable( this::getSelectedIds )
            .flatMap( smsRepository::getByIds )
            .flatMap( representatives -> {
                // Collect the unique senders from the selected group items
                final Set<String> senders = new HashSet<>();
                for( SmsEntity e : representatives ) senders.add( e.sender );
                // Fetch all messages from those senders (needed for undo), then delete them all
                return smsRepository.getBySenders( senders )
                    .flatMap( allMessages -> smsRepository.deleteAllBySenders( senders )
                        .toSingle( () -> allMessages ));
            })
            .compose( RxUtils.applySingleSchedulers() )
            .doOnSuccess( allMessages -> setState( stateBuilder()
                .selectedIds( Collections.emptySet() )
                .popupMessage( makePopupMessage( R.string.sms_deleted, allMessages.size() )
                    .setActionText( getString( R.string.undo ))
                    .setActionCallback( () -> post( R.id.action_undo_bulk_delete_sms, new SmsEntitySelection( allMessages ))))
                .build() ))
            .ignoreElement();
    }

    /**
     * Marks ALL messages from every selected sender as read.
     * The selected IDs are only the representatives (most-recent per sender);
     * we use their senders to reach the full conversation threads.
     */
    private Completable markAsReadSelectedSms() {
        return Single.fromCallable( this::getSelectedIds )
            .flatMap( smsRepository::getByIds )
            .flatMap( representatives ->
                Observable.fromIterable( representatives )
                    .map( e -> e.sender )
                    .distinct()
                    .flatMapCompletable( sender -> smsRepository.markAllBySenderAsUnread( sender, false ))
                    .toSingle( () -> representatives ))
            .compose( RxUtils.applySingleSchedulers() )
            .doOnSuccess( representatives -> setState( stateBuilder()
                .selectedIds( Collections.emptySet() )
                .popupMessage( makePopupMessage( R.string.sms_marked_read, representatives.size() ))
                .build() ))
            .ignoreElement();
    }

    private Completable shareSelectedSMS() {
        return Single.fromCallable( this::getSelectedIds )
            .flatMapCompletable( ids -> smsRepository.getByIds( ids )
            .map( SmsViewModel::formatSmsListAsText )
            .compose( RxUtils.applySingleSchedulers() )
            // Ask UI to share the selected messages as plain text (could be shared via SMS, email, etc.)
            .doOnSuccess( shareText -> setState( stateBuilder()
                .selectedIds( Collections.emptySet() )
                .navigateTo( SHARE_SMS, shareText )
                .build() ))
           .ignoreElement() );
    }

    private Completable showSmsDetails( @NonNull SmsEntity entity ) {
        return Completable.fromAction( () -> setState( stateBuilder()
            .navigateTo( SHOW_DETAIL, entity.sender )
            .build() ));
    }

    private Completable unblockSms( @NonNull SmsEntity entity ) {
        return Single.fromCallable( () -> blacklistRepository.normalizeNumber( entity.sender ))
            .flatMapCompletable( sender -> smsRepository.markAllBySenderAsBlocked( sender, false )
                .flatMapCompletable( count -> blacklistRepository.removeFromBlacklistByNumber( sender )))
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    private Completable unblockSmsSelection( @NonNull SmsEntitySelection selection ) {
        // Unblock each sender from the selection and mark their SMS as unblocked
        return Observable.fromIterable( selection.messages )
            .map( entity -> blacklistRepository.normalizeNumber( entity.sender ))
            .distinct()
            .flatMapCompletable( sender -> smsRepository.markAllBySenderAsBlocked( sender, false )
                .flatMapCompletable( count -> blacklistRepository.removeFromBlacklistByNumber( sender )))
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    private Completable undeleteSmsSelection( @NonNull SmsEntitySelection selection ) {
        return smsRepository.insert( selection.messages )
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
