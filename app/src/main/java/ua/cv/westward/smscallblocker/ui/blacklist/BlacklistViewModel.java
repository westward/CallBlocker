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
import ua.cv.westward.smscallblocker.ui.base.BaseViewModel;
import ua.cv.westward.smscallblocker.utils.Utils;

@HiltViewModel
public class BlacklistViewModel extends BaseViewModel<BlacklistState, BlacklistState.Builder> {

    private static final String TAG = BlacklistFragment.TAG;

    private final BlockerRepository repository;
    private final LiveData<List<BlacklistEntity>> blacklist;

    @Inject
    public BlacklistViewModel( @NonNull BlockerRepository repository ) {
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

    @Override
    protected BlacklistState.Builder buildInitialState() {
        return new BlacklistState.Builder();
    }

    @NonNull
    @Override
    protected String getTag() {
        return TAG;
    }

    public LiveData<List<BlacklistEntity>> getBlacklist() {
        return blacklist;
    }

    /* Internal */

    private Completable handleUIEvent( @NonNull UIEvent uiEvent ) {
        final int id = uiEvent.getId();
        // Add new entry
        if( id == R.id.action_add_entity ) {
            final BlacklistEntity entity = uiEvent.getPayload( BlacklistEntity.class );
            return repository.addToBlacklist( entity.newBuilder()
                .phoneNumber( repository.normalizeNumber( entity.phoneNumber ))
                .build() );
        }
        // Remove entry
        else if( id == R.id.action_remove_entity ) {
            final BlacklistEntity entry = uiEvent.getPayload( BlacklistEntity.class );
            return repository.removeFromBlacklist( entry );
        }
        // Update entry
        else if( id == R.id.action_update_entity ) {
            final BlacklistEntity entry = uiEvent.getPayload( BlacklistEntity.class );
            return repository.updateBlacklist( entry );
        }
        return Completable.complete();
    }
}
