package ua.cv.westward.smscallblocker.ui.smslist;

import static ua.cv.westward.smscallblocker.ui.smslist.SmsListFragment.TAG;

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
import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.model.entity.BlacklistEntity;
import ua.cv.westward.smscallblocker.model.entity.SmsMessageEntity;
import ua.cv.westward.smscallblocker.model.ui.UIEvent;
import ua.cv.westward.smscallblocker.persistence.repository.BlockerRepository;
import ua.cv.westward.smscallblocker.ui.BaseViewModel;
import ua.cv.westward.smscallblocker.utils.DateUtils;
import ua.cv.westward.smscallblocker.utils.Utils;

@HiltViewModel
public class SmsViewModel extends BaseViewModel<SmsListState, SmsListState.Builder> {

    private final BlockerRepository repository;
    private final LiveData<List<SmsListItem>> sectionedSms;

    @Inject
    public SmsViewModel( @NonNull BlockerRepository repository ) {
        this.repository  = repository;
        this.sectionedSms = Transformations.map( repository.getAllSms(), SmsViewModel::buildSectionedList );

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
    public LiveData<List<SmsListItem>> getSectionedSms() {
        return sectionedSms;
    }

    /* Internal */

    private Completable handleUIEvent( @NonNull UIEvent uiEvent ) {
        final int id = uiEvent.getId();
        // Delete single SMS message
        if( id == R.id.delete_sms ) {
            final SmsMessageEntity msg = uiEvent.getPayload( SmsMessageEntity.class );
            repository.deleteSms( msg );
        }
        // Quick block: adds the sender to the blacklist blocking both calls and SMS.
        else if( id == R.id.block_sms_sender ) {
            final SmsMessageEntity msg = uiEvent.getPayload( SmsMessageEntity.class );
            final String number = repository.normalizeNumber( msg.sender );
            final BlacklistEntity entry = new BlacklistEntity( number, true, true, "" );
            repository.addToBlacklist(entry);
        }
        // Delete all SMS messages
        else if( id == R.id.delete_all_sms ) {
            repository.deleteAllSms();
        }
        return Completable.complete();
    }

    @NonNull
    private static List<SmsListItem> buildSectionedList( @NonNull List<SmsMessageEntity> smsList ) {
        final List<SmsListItem> result = new ArrayList<>();
        if( smsList.isEmpty() ) return result;

        List<List<SmsMessageEntity>> groups = new ArrayList<>();
        List<String>                 groupDates = new ArrayList<>();
        List<SmsMessageEntity>       current = null;
        String                       currentDate = null;

        for( SmsMessageEntity entry : smsList ) {
            final String date = DateUtils.formatSectionDate( entry.timestamp );
            if( !date.equals( currentDate )) {
                current = new ArrayList<>();
                groups.add( current );
                groupDates.add( date );
                currentDate = date;
            }
            current.add( entry );
        }

        for( int g = 0; g < groups.size(); g++ ) {
            result.add( new SmsListItem.DateHeader( groupDates.get( g )));
            final List<SmsMessageEntity> group = groups.get( g );
            final int count = group.size();
            for( int i = 0; i < count; i++ ) {
                final SmsMessageEntity entity = group.get( i );
                entity.indexInSection = i;
                entity.sectionCount = count;
                result.add( new SmsListItem.SmsItem( entity ));
            }
        }
        return result;
    }
}
