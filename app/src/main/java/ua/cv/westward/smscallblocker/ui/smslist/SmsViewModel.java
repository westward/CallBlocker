package ua.cv.westward.smscallblocker.ui.smslist;

import static com.google.android.material.listitem.ListItemLayout.POSITION_FIRST;
import static com.google.android.material.listitem.ListItemLayout.POSITION_LAST;
import static com.google.android.material.listitem.ListItemLayout.POSITION_MIDDLE;
import static com.google.android.material.listitem.ListItemLayout.POSITION_SINGLE;
import static ua.cv.westward.smscallblocker.ui.smslist.SmsListFragment.TAG;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.Completable;
import io.reactivex.android.schedulers.AndroidSchedulers;
import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.model.entity.BlacklistEntity;
import ua.cv.westward.smscallblocker.model.entity.SmsMessageEntity;
import ua.cv.westward.smscallblocker.model.ui.UIEvent;
import ua.cv.westward.smscallblocker.persistence.repository.BlockerRepository;
import ua.cv.westward.smscallblocker.ui.BaseViewModel;
import ua.cv.westward.smscallblocker.utils.Utils;

@HiltViewModel
public class SmsViewModel extends BaseViewModel<SmsListState, SmsListState.Builder> {

    private final BlockerRepository repository;
    private final LiveData<List<SmsListItem>> smsLiveData;

    @Inject
    public SmsViewModel( @NonNull BlockerRepository repository ) {
        this.repository  = repository;
        this.smsLiveData = Transformations.map( repository.getAllSms(), SmsViewModel::transformToListItems );

        addSubscription( getUIEvents()
            .throttleFirst( 100, TimeUnit.MILLISECONDS )
            .observeOn( AndroidSchedulers.mainThread() )
            .concatMapCompletable( uiEvent -> handleUIEvent( uiEvent )
                .onErrorComplete( ex -> {
                    Utils.logError( TAG, "Failed to handle UIEvent", ex );
                    return true;
                })
            )
            .subscribe() );
    }

    @NonNull
    @Override
    protected SmsListState.Builder getInitialStateBuilder() {
        return new SmsListState.Builder();
    }

    @NonNull
    public LiveData<List<SmsListItem>> getSmsLiveData() {
        return smsLiveData;
    }

    /* Internal */

    private Completable handleUIEvent( @NonNull UIEvent uiEvent ) {
        final int id = uiEvent.getId();
        // Delete single SMS message
        if( id == R.id.delete_sms ) {
            final SmsMessageEntity msg = uiEvent.getPayload( SmsMessageEntity.class );
            return repository.deleteSms( msg );
        }
        // Quick block: adds the sender to the blacklist blocking both calls and SMS.
        else if( id == R.id.block_sms_sender ) {
            final SmsMessageEntity msg = uiEvent.getPayload( SmsMessageEntity.class );
            final BlacklistEntity entry = new BlacklistEntity.Builder()
                .phoneNumber( repository.normalizeNumber( msg.sender ))
                .blockSms( true )
                .blockCalls( true )
                .note( "Blocked from SMS list" )
                .build();
            return repository.addToBlacklist(entry);
        }
        // Toggle items selection
        else if( id == R.id.selection_toggle ) {
            return Completable.fromAction( () -> {
                final long itemId = uiEvent.getPayload( Long.class );
                toggleSelection( itemId );
            });
        }
        // Clear selection — posted by the fragment after share/copy-text actions
        else if( id == R.id.selection_clear ) {
            return Completable.fromAction( this::clearSelection );
        }
        // Delete all SMS messages
        else if( id == R.id.delete_all_sms ) {
            return repository.deleteAllSms()
                .observeOn( AndroidSchedulers.mainThread() )
                .doOnComplete( this::clearSelection );
        }
        // Delete selected SMS messages (triggered from the selection bottom bar)
        else if( id == R.id.selection_delete_sms ) {
            final SmsListState state = getUIState().getValue();
            if( state == null || state.selectedIds.isEmpty() ) return Completable.complete();
            final Set<Long> idsToDelete = state.selectedIds;
            final List<SmsListItem> items = smsLiveData.getValue();
            if( items == null ) return Completable.complete();
            final List<Completable> deletions = new ArrayList<>();
            for( SmsListItem item : items ) {
                if( idsToDelete.contains( item.entity.id )) {
                    deletions.add( repository.deleteSms( item.entity ));
                }
            }
            if( deletions.isEmpty() ) return Completable.complete();
            return Completable.merge( deletions )
                .observeOn( AndroidSchedulers.mainThread() )
                .doOnComplete( this::clearSelection );
        }
        // Mark selected SMS messages as read (triggered from the selection bottom bar)
        else if( id == R.id.selection_mark_read ) {
            // TODO: implement mark-as-read once repository supports it
            return Completable.fromAction( this::clearSelection )
                .subscribeOn( AndroidSchedulers.mainThread() );
        }
        // Share SMS selection
        else if( id == R.id.selection_share_sms ) {
            // TODO:
        }
        // Copy SMS text selection
        else if( id == R.id.selection_copy_text ) {
            // TODO:
        }
        return Completable.complete();
    }

    /**
     * Clears all selected items, exiting selection mode. Must be called on the main thread.
     */
    private void clearSelection() {
        updateState( builder -> builder.selectedIds( Collections.emptySet() ));
    }

    @NonNull
    private Set<Long> getCurrentSelection() {
        final SmsListState state = getUIState().getValue();
        return new HashSet<>( state != null ? state.selectedIds : Collections.emptySet() );
    }

    /**
     * Toggles selection for the given SMS message ID.
     * If not currently selected, it is added to the selection set.
     * If already selected, it is removed. Must be called on the main thread.
     */
    private void toggleSelection( long id ) {
        updateState( builder -> {
            final Set<Long> ids = getCurrentSelection();
            if( ids.contains( id )) {
                ids.remove( id );
            } else {
                ids.add( id );
            }
            builder.selectedIds( ids );
        });
    }

    @NonNull
    private static List<SmsListItem> transformToListItems( @NonNull List<SmsMessageEntity> messages ) {
        final int size = messages.size();
        final List<SmsListItem> result = new ArrayList<>( size );
        for( int i = 0; i < size; i++ ) {
            final SmsMessageEntity entity = messages.get(i);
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
            result.add( new SmsListItem( entity, position ));
        }
        return result;
    }
}
