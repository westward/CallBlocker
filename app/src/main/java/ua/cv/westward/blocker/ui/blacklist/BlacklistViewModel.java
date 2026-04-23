package ua.cv.westward.blocker.ui.blacklist;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.Completable;
import io.reactivex.android.schedulers.AndroidSchedulers;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.entity.BlacklistEntity;
import ua.cv.westward.blocker.model.ui.UIEvent;
import ua.cv.westward.blocker.persistence.repository.BlacklistRepository;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.utils.PhoneUtils;
import ua.cv.westward.blocker.utils.RxUtils;
import ua.cv.westward.blocker.utils.Utils;

@HiltViewModel
public class BlacklistViewModel extends BaseViewModel<BlacklistState, BlacklistState.Builder> {

    private static final String TAG = BlacklistFragment.TAG;

    private final BlacklistRepository repository;
    private final LiveData<List<BlacklistEntity>> blacklist;

    @Inject
    public BlacklistViewModel( @NonNull BlacklistRepository repository ) {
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
                    .phoneNumber( PhoneUtils.normalizeNumber( entity.phoneNumber ))
                    .build() )
                .compose( RxUtils.applyCompletableSchedulers() );
        }
        // Remove entry
        else if( id == R.id.action_remove_entity ) {
            final BlacklistEntity entry = uiEvent.getPayload( BlacklistEntity.class );
            return repository.removeFromBlacklist( entry )
                .compose( RxUtils.applyCompletableSchedulers() );
        }
        // Update entry
        else if( id == R.id.action_update_entity ) {
            final BlacklistEntity entry = uiEvent.getPayload( BlacklistEntity.class );
            return repository.updateBlacklist( entry )
                .compose( RxUtils.applyCompletableSchedulers() );
        }
        return Completable.complete();
    }
}
