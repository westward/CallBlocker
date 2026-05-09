package ua.cv.westward.blocker.ui.blacklist;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.Completable;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.entity.BlacklistEntity;
import ua.cv.westward.blocker.model.ui.UIEvent;
import ua.cv.westward.blocker.persistence.repository.BlacklistRepository;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.utils.PhoneUtils;
import ua.cv.westward.blocker.utils.RxUtils;

@HiltViewModel
public class BlacklistViewModel extends BaseViewModel<BlacklistState, BlacklistState.Builder> {

    private static final String TAG = BlacklistFragment.TAG;

    private final BlacklistRepository repository;
    private final LiveData<List<BlacklistEntity>> blacklistLiveData;

    @Inject
    public BlacklistViewModel( @NonNull BlacklistRepository repository ) {
        this.repository = repository;
        this.blacklistLiveData = repository.getBlacklist();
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

    public LiveData<List<BlacklistEntity>> getBlacklistLiveData() {
        return blacklistLiveData;
    }

    /* Internal */

    @Override
    protected Completable handleUIEvent( @NonNull UIEvent uiEvent ) {
        final int id = uiEvent.getId();
        // Add new entry
        if( id == R.id.action_add_number ) {
            final BlacklistEntity entity = uiEvent.getPayload( BlacklistEntity.class );
            return repository.addToBlacklist( entity.newBuilder()
                    .phoneNumber( PhoneUtils.normalizeNumber( entity.phoneNumber ))
                    .build() )
                .compose( RxUtils.applyCompletableSchedulers() );
        }
        // Remove entry
        else if( id == R.id.action_delete_number ) {
            final BlacklistEntity entry = uiEvent.getPayload( BlacklistEntity.class );
            return repository.removeFromBlacklist( entry )
                .compose( RxUtils.applyCompletableSchedulers() );
        }
        // Update entry
        else if( id == R.id.action_update_number ) {
            final BlacklistEntity entry = uiEvent.getPayload( BlacklistEntity.class );
            return repository.updateBlacklist( entry )
                .compose( RxUtils.applyCompletableSchedulers() );
        }
        return Completable.complete();
    }
}
