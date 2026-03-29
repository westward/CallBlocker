package ua.cv.westward.smscallblocker.ui.blacklist;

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
import ua.cv.westward.smscallblocker.model.ui.UIEvent;
import ua.cv.westward.smscallblocker.persistence.repository.BlockerRepository;
import ua.cv.westward.smscallblocker.ui.BaseViewModel;
import ua.cv.westward.smscallblocker.utils.Utils;

@HiltViewModel
public class BlacklistViewModel extends BaseViewModel<BlacklistState, BlacklistState.Builder> {

    private static final String TAG = "Blacklist";

    private final BlockerRepository repository;
    private final LiveData<List<BlacklistEntity>> blacklist;

    @Inject
    public BlacklistViewModel( @NonNull BlockerRepository repository) {
        this.repository = repository;
        this.blacklist  = repository.getBlacklist();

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
    protected BlacklistState.Builder getInitialStateBuilder() {
        return new BlacklistState.Builder();
    }

    public LiveData<List<BlacklistEntity>> getBlacklist() {
        return blacklist;
    }

    /* Internal */

    private Completable handleUIEvent( @NonNull UIEvent uiEvent ) {
        final int id = uiEvent.getId();
        // Add new entry
        if( id == R.id.add_entity ) {
            final BlacklistEntity entity = uiEvent.getPayload( BlacklistEntity.class );
            final String number = repository.normalizeNumber( entity.phoneNumber );
            repository.addToBlacklist( new BlacklistEntity( entity.id, number,
                entity.addedAt, entity.blockCalls, entity.blockSms, entity.note ));
        }
        // Remove entry
        else if( id == R.id.remove_entity ) {
            final BlacklistEntity entry = uiEvent.getPayload( BlacklistEntity.class );
            repository.removeFromBlacklist( entry );
        }
        // Update entry
        else if( id == R.id.update_entity ) {
            final BlacklistEntity entry = uiEvent.getPayload( BlacklistEntity.class );
            repository.updateBlacklist( entry );
        }
        return Completable.complete();
    }
}
