package ua.cv.westward.smscallblocker.ui.smslist;

import static ua.cv.westward.smscallblocker.ui.smslist.SmsListFragment.TAG;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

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
import ua.cv.westward.smscallblocker.utils.Utils;

@HiltViewModel
public class SmsViewModel extends BaseViewModel<SmsListState, SmsListState.Builder> {

    private final BlockerRepository repository;
    private final LiveData<List<SmsMessageEntity>> allSms;

    @Inject
    public SmsViewModel( @NonNull BlockerRepository repository ) {
        this.repository  = repository;
        this.allSms = repository.getAllSms();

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
    public LiveData<List<SmsMessageEntity>> getAllSms() {
        return allSms;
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
        // Delete all SMS messages
        else if( id == R.id.delete_all_sms ) {
            return repository.deleteAllSms();
        }
        return Completable.complete();
    }
}
