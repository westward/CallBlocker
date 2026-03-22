package ua.cv.westward.smscallblocker.ui.calllog;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import ua.cv.westward.smscallblocker.database.repository.BlockerRepository;
import ua.cv.westward.smscallblocker.model.entity.BlacklistEntity;
import ua.cv.westward.smscallblocker.model.entity.CallLogEntity;
import ua.cv.westward.smscallblocker.utils.DateUtils;

@HiltViewModel
public class CallLogViewModel extends ViewModel {

    private final BlockerRepository repository;
    private final LiveData<List<CallLogEntity>> allCalls;
    private final LiveData<List<CallLogListItem>> sectionedCalls;

    @Inject
    public CallLogViewModel( @NonNull BlockerRepository repository ) {
        this.repository    = repository;
        this.allCalls      = repository.getAllCalls();
        this.sectionedCalls = Transformations.map( allCalls, CallLogViewModel::buildSectionedList );
    }

    public LiveData<List<CallLogEntity>> getAllCalls() {
        return allCalls;
    }

    /**
     * Returns a live list interleaved with {@link CallLogListItem.DateHeader} items that
     * divide calls into day-sections. Each {@link CallLogListItem.CallItem} carries
     * a pre-computed {@code indexInSection} and {@code sectionCount} for use by the adapter.
     */
    public LiveData<List<CallLogListItem>> getSectionedCalls() {
        return sectionedCalls;
    }

    public void deleteCall( CallLogEntity entry ) {
        repository.deleteCall( entry );
    }

    /** Quick-block: adds the caller to the blacklist blocking both calls and SMS. */
    public void blockCaller( String number ) {
        BlacklistEntity entry = new BlacklistEntity(
                repository.normalizeNumber( number ),
                true, true, "" );
        repository.addToBlacklist( entry );
    }

    /* ---- private helpers ---- */

    private static List<CallLogListItem> buildSectionedList( List<CallLogEntity> calls ) {
        List<CallLogListItem> result = new ArrayList<>();
        if ( calls == null || calls.isEmpty() ) return result;

        // Group consecutive entries that share the same calendar day.
        List<List<CallLogEntity>> groups    = new ArrayList<>();
        List<String>              groupDates = new ArrayList<>();
        List<CallLogEntity>       current   = null;
        String                    currentDate = null;

        for ( CallLogEntity entry : calls ) {
            String date = DateUtils.formatSectionDate( entry.getTimestamp() );
            if ( !date.equals( currentDate ) ) {
                current = new ArrayList<>();
                groups.add( current );
                groupDates.add( date );
                currentDate = date;
            }
            //noinspection DataFlowIssue – current is always non-null here
            current.add( entry );
        }

        // Build the flat list: header → items, filling section-position fields.
        for ( int g = 0; g < groups.size(); g++ ) {
            result.add( new CallLogListItem.DateHeader( groupDates.get( g ) ) );
            List<CallLogEntity> group = groups.get( g );
            int count = group.size();
            for ( int i = 0; i < count; i++ ) {
                CallLogEntity entity = group.get( i );
                entity.indexInSection = i;
                entity.sectionCount   = count;
                result.add( new CallLogListItem.CallItem( entity ) );
            }
        }

        return result;
    }
}
