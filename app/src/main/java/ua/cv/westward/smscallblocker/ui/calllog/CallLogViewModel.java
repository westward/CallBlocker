package ua.cv.westward.smscallblocker.ui.calllog;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import ua.cv.westward.smscallblocker.model.entity.BlacklistEntity;
import ua.cv.westward.smscallblocker.model.entity.CallLogEntity;
import ua.cv.westward.smscallblocker.database.repository.BlockerRepository;

@HiltViewModel
public class CallLogViewModel extends ViewModel {

    private final BlockerRepository repository;
    private final LiveData<List<CallLogEntity>> allCalls;

    @Inject
    public CallLogViewModel( @NonNull BlockerRepository repository ) {
        this.repository = repository;
        this.allCalls   = repository.getAllCalls();
    }

    public LiveData<List<CallLogEntity>> getAllCalls() {
        return allCalls;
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
}
