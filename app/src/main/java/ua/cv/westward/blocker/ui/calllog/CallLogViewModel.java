package ua.cv.westward.blocker.ui.calllog;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.Completable;
import io.reactivex.android.schedulers.AndroidSchedulers;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.entity.BlacklistEntity;
import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.model.ui.UIEvent;
import ua.cv.westward.blocker.persistence.repository.BlacklistRepository;
import ua.cv.westward.blocker.persistence.repository.CallLogRepository;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.utils.DateUtils;
import ua.cv.westward.blocker.utils.PhoneUtils;
import ua.cv.westward.blocker.utils.RxUtils;
import ua.cv.westward.blocker.utils.Utils;

@HiltViewModel
public class CallLogViewModel extends BaseViewModel<CallLogState, CallLogState.Builder> {

    private static final String TAG = CallLogFragment.TAG;

    private final CallLogRepository callLogRepository;
    private final BlacklistRepository blacklistRepository;
    private final LiveData<List<CallLogListItem>> sectionedCalls;

    @Inject
    public CallLogViewModel( @NonNull CallLogRepository callLogRepository,
                             @NonNull BlacklistRepository blacklistRepository ) {
        this.callLogRepository   = callLogRepository;
        this.blacklistRepository = blacklistRepository;
        this.sectionedCalls = Transformations.map( callLogRepository.getAllCalls(), CallLogViewModel::buildSectionedList );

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
    protected CallLogState.Builder buildInitialState() {
        return new CallLogState.Builder();
    }

    @NonNull
    @Override
    protected String getTag() {
        return TAG;
    }

    /**
     * Returns a live list interleaved with {@link CallLogListItem.DateHeader} items that
     * divide calls into day-sections. Each {@link CallLogListItem.CallItem} carries
     * a pre-computed {@code indexInSection} and {@code sectionCount} for use by the adapter.
     */
    @NonNull
    public LiveData<List<CallLogListItem>> getSectionedCalls() {
        return sectionedCalls;
    }

    /* Internal */

    private Completable handleUIEvent( @NonNull UIEvent uiEvent ) {
        final int id = uiEvent.getId();
        // Delete a call log entry.
        if( id == R.id.action_delete_entity ) {
            final CallLogEntity entry = uiEvent.getPayload( CallLogEntity.class );
            return callLogRepository.deleteCall( entry )
                .compose( RxUtils.applyCompletableSchedulers() );
        }
        // Quick block: adds the caller to the blacklist blocking both calls and SMS.
        else if( id == R.id.action_block_phone_number ) {
            final String payload = uiEvent.getPayload( String.class );
            return blacklistRepository.addToBlacklist( new BlacklistEntity.Builder()
                    .phoneNumber( PhoneUtils.normalizeNumber( payload ))
                    .blockCalls( true )
                    .blockSms( true )
                    .note( "Blocked from call log" )
                    .build() )
                .compose( RxUtils.applyCompletableSchedulers() );
        }
        // Delete all call log entries.
        else if( id == R.id.action_delete_all_calls ) {
            return callLogRepository.deleteAllCalls()
                .compose( RxUtils.applyCompletableSchedulers() );
        }
        return Completable.complete();
    }

    @NonNull
    private static List<CallLogListItem> buildSectionedList( @NonNull List<CallLogEntity> calls ) {
        final List<CallLogListItem> result = new ArrayList<>();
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

        // Build the flat list: header → items, filling section-position fields.
        for( int g = 0; g < groups.size(); g++ ) {
            result.add( new CallLogListItem.DateHeader( groupDates.get( g )));
            final List<CallLogEntity> group = groups.get( g );
            final int count = group.size();
            for( int i = 0; i < count; i++ ) {
                final CallLogEntity entity = group.get( i );
                entity.indexInSection = i;
                entity.sectionCount = count;
                result.add( new CallLogListItem.CallItem( entity ));
            }
        }

        return result;
    }
}
