package ua.cv.westward.blocker.ui.sms.list;

import static com.google.android.material.listitem.ListItemLayout.POSITION_FIRST;
import static com.google.android.material.listitem.ListItemLayout.POSITION_LAST;
import static com.google.android.material.listitem.ListItemLayout.POSITION_MIDDLE;
import static com.google.android.material.listitem.ListItemLayout.POSITION_SINGLE;
import static ua.cv.westward.blocker.ui.sms.list.SmsListState.Navigation.SHARE_SMS;
import static ua.cv.westward.blocker.ui.sms.list.SmsListState.Navigation.SHOW_DETAIL;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.Completable;
import io.reactivex.Observable;
import io.reactivex.Single;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.data.SmsGroupSummary;
import ua.cv.westward.blocker.model.entity.BlacklistEntity;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.model.ui.UIEvent;
import ua.cv.westward.blocker.persistence.repository.BlacklistRepository;
import ua.cv.westward.blocker.persistence.repository.SmsRepository;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.ui.sms.DisplayItem;
import ua.cv.westward.blocker.ui.sms.DisplayItem.Header;
import ua.cv.westward.blocker.ui.sms.DisplayItem.Sms;
import ua.cv.westward.blocker.utils.DateUtils;
import ua.cv.westward.blocker.utils.PhoneUtils;
import ua.cv.westward.blocker.utils.RxUtils;
import ua.cv.westward.blocker.utils.Utils;

@HiltViewModel
public class SmsListViewModel extends BaseViewModel<SmsListState, SmsListState.Builder> {

    private static final String TAG = SmsListFragment.TAG;

    // ================================================================
    // region ViewModel

    private final SmsRepository smsRepository;
    private final BlacklistRepository blacklistRepository;
    private final LiveData<List<DisplayItem>> smsLiveData;

    @Inject
    public SmsListViewModel( @NonNull SmsRepository smsRepository, @NonNull BlacklistRepository blacklistRepository ) {
        this.smsRepository       = smsRepository;
        this.blacklistRepository = blacklistRepository;
        this.smsLiveData = Transformations.map( smsRepository.getGroupedSummaries(), this::transformToListItems );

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
    public LiveData<List<DisplayItem>> getSmsLiveData() {
        return smsLiveData;
    }

    // endregion

    // ================================================================
    // region UI Events

    private Completable handleUIEvent( @NonNull UIEvent uiEvent ) {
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
        // Show SMS details: navigates to a detail screen
        else if( id == R.id.action_open_sms_details ) {
            return uiEvent.getRxPayload( SmsEntity.class )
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
        else if( id == R.id.action_undo_block_sms ) {
            return uiEvent.getRxPayload( SmsEntitySelection.class )
                .flatMapCompletable( selection -> unblock( selection.messages ));
        }
        // Undo delete SMS: re-inserts all previously deleted messages
        else if( id == R.id.action_undo_delete_sms ) {
            return uiEvent.getRxPayload( SmsEntitySelection.class )
                .flatMapCompletable( selection -> undelete( selection.messages ));
        }
        return Completable.complete();
    }

    private boolean handleUIError( @NonNull UIEvent event, @NonNull Throwable ex ) {
        Utils.logError( TAG, "Failed to handle %s", ex, getActionName( event.getId() ));
        setState( stateBuilder()
            .popupMessage( makePopupMessage( R.string.ui_event_failed ))
            .build() );
        return true;
    }

    // endregion

    // ================================================================
    // region Business logic

    private Completable block( @NonNull List<SmsEntity> items ) {
        return Observable.fromIterable( items )
            .map( entity -> PhoneUtils.normalizeNumber( entity.sender ))
            // For each sender, mark all their messages as blocked and add them to the blacklist.
            .flatMapCompletable( sender -> smsRepository.markAllBySenderAsBlocked( sender, true )
                .andThen( Single.fromCallable( () ->
                    new BlacklistEntity.Builder()
                        .phoneNumber( sender )
                        .blockSms( true )
                        .blockCalls( true )
                        .note( "Blocked from SMS list" )
                        .build() )
                    .flatMapCompletable( blacklistRepository::addToBlacklist )))
            .compose( RxUtils.applyCompletableSchedulers() )
            // After all senders are blocked, show a single popup message with the
            // total count of blocked senders and an undo option.
            .doOnComplete( () -> setState( stateBuilder()
                .selectionRemove( items )
                .popupMessage( makePopupMessage( R.string.sms_senders_blocked, items.size() )
                    .setActionText( getString( R.string.undo ) )
                    .setActionCallback( () -> post( R.id.action_undo_block_sms, new SmsEntitySelection( items ))))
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
                    .setActionCallback( () -> post( R.id.action_undo_delete_sms, new SmsEntitySelection( messages ))))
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

    private Completable share( @NonNull List<SmsEntity> items ) {
        return Single.fromCallable( () -> formatSmsListAsText( items ))
            .compose( RxUtils.applySingleSchedulers() )
            // Ask UI to share the selected messages as plain text (could be shared via SMS, email, etc.)
            .doOnSuccess( shareText -> setState( stateBuilder()
                .selectionClear()
                .navigateTo( SHARE_SMS, shareText )
                .build() ))
           .ignoreElement();
    }

    private Completable showDetail( @NonNull SmsEntity entity ) {
        return Completable.fromAction( () -> setState( stateBuilder()
            .navigateTo( SHOW_DETAIL, entity )
            .build() ));
    }

    /**
     * Unblock each sender from the selection and mark their SMS as unblocked
     */
    private Completable unblock( @NonNull List<SmsEntity> items ) {
        return Observable.fromIterable( items )
            .map( entity -> PhoneUtils.normalizeNumber( entity.sender ))
            .flatMapCompletable( sender -> smsRepository.markAllBySenderAsBlocked( sender, false )
                .andThen( blacklistRepository.removeFromBlacklistByNumber( sender )))
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    private Completable undelete( @NonNull List<SmsEntity> items ) {
        return smsRepository.insert( items )
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    // endregion

    // ================================================================
    // region Mappers

    @NonNull
    private static ArrayList<String> accumulateSenders( @NonNull ArrayList<String> list, @NonNull String sender ) {
        list.add( sender );
        return list;
    }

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

    // ----------------------------------------------------------------
    //  Section indices — must match sectionTitles order below
    private static final int SECTION_TODAY      = 0;
    private static final int SECTION_YESTERDAY  = 1;
    private static final int SECTION_THIS_MONTH = 2;
    private static final int SECTION_THIS_YEAR  = 3;
    private static final int SECTION_OLDER      = 4;

    // Section header titles, in the same index order
    private final String[] sectionTitles = {
        getString( R.string.sms_section_today ),
        getString( R.string.sms_section_yesterday ),
        getString( R.string.sms_section_this_month ),
        getString( R.string.sms_section_this_year ),
        getString( R.string.sms_section_older ),
    };

    @NonNull
    private List<DisplayItem> transformToListItems( @NonNull List<SmsGroupSummary> messages ) {
        return new DisplayItemsBuilder( messages.size() ).build( messages );
    }

    /**
     * Helper class to transform a flat list of SmsGroupSummary items into a list of DisplayItem with section headers.
     */
    private class DisplayItemsBuilder {

        private final List<DisplayItem> result;
        final Calendar now;
        final Calendar yesterday;

        public DisplayItemsBuilder( int capacity ) {
            result = new ArrayList<>( capacity );
            // Snapshot of "now" used consistently across the whole transformation
            now = Calendar.getInstance();
            yesterday = (Calendar) now.clone();
            yesterday.add( Calendar.DAY_OF_YEAR, -1 );
        }

        /**
         * Transforms a flat list of SmsGroupSummary items into a list of DisplayItem with section headers.
         * The input list is expected to be sorted by timestamp descending (most recent first).
         */
        @NonNull
        public List<DisplayItem> build( @NonNull List<SmsGroupSummary> messages ) {
            if( messages.isEmpty() ) return Collections.emptyList();

            List<SmsGroupSummary> accumulator = new ArrayList<>();
            int sectionIndex = -1;

            for( SmsGroupSummary item : messages ) {
                final int section = getSectionIndex( item.timestamp );
                if( sectionIndex == -1 ) sectionIndex = section;    // First item, just start accumulating
                if( section != sectionIndex ) {                     // New section
                    appendSection( sectionIndex, accumulator );
                    accumulator.clear();
                    sectionIndex = section;
                }
                accumulator.add( item );
            }
            appendSection( sectionIndex, accumulator );             // Append the last accumulated section
            return result;

        }

        /**
         * Appends a section header and its items to the result list.
         * The items are annotated with their segmented position (first/middle/last/single) for proper Material 3 styling.
         */
        private void appendSection( int sectionIndex, @NonNull List<SmsGroupSummary> items ) {
            final int size = items.size();
            result.add( new Header( sectionTitles[ sectionIndex ] ));
            for( int i = 0; i < size; i++ ) {
                result.add( new Sms( items.get( i ), getSegmentedPosition( i, size )));
            }
        }

        /**
         * Returns the Material 3 segmented position (first/middle/last/single)
         * for an item at the given index within a section of the given total count.
         */
        private int getSegmentedPosition( int itemIndex, int totalCount ) {
            if( totalCount == 1 ) {
                return POSITION_SINGLE;
            } else if( itemIndex == 0 ) {
                return POSITION_FIRST;
            } else if( itemIndex == totalCount - 1 ) {
                return POSITION_LAST;
            } else {
                return POSITION_MIDDLE;
            }
        }

        /**
         * Returns the section index for the given timestamp relative to 'now' and 'yesterday'.
         */
        private int getSectionIndex( long timestamp ) {
            final Calendar ts = Calendar.getInstance();
            ts.setTimeInMillis( timestamp );

            final int tsYear  = ts.get( Calendar.YEAR );
            final int nowYear = now.get( Calendar.YEAR );

            if( tsYear == nowYear
                && ts.get( Calendar.DAY_OF_YEAR ) == now.get( Calendar.DAY_OF_YEAR ) ) {
                return SECTION_TODAY;
            }
            if( tsYear == yesterday.get( Calendar.YEAR )
                && ts.get( Calendar.DAY_OF_YEAR ) == yesterday.get( Calendar.DAY_OF_YEAR ) ) {
                return SECTION_YESTERDAY;
            }
            if( tsYear == nowYear && ts.get( Calendar.MONTH ) == now.get( Calendar.MONTH ) ) {
                return SECTION_THIS_MONTH;
            }
            if( tsYear == nowYear ) {
                return SECTION_THIS_YEAR;
            }
            return SECTION_OLDER;
        }
    }

    // endregion
}
