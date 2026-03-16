package ua.cv.westward.smscallblocker.ui.calllog;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import ua.cv.westward.smscallblocker.model.BlacklistEntry;
import ua.cv.westward.smscallblocker.model.CallLogEntry;
import ua.cv.westward.smscallblocker.repository.BlockerRepository;

@HiltViewModel
public class CallLogViewModel extends ViewModel {

    private final BlockerRepository repository;
    public final LiveData<List<CallLogEntry>> allCalls;

    @Inject
    public CallLogViewModel(BlockerRepository repository) {
        this.repository = repository;
        this.allCalls   = repository.getAllCalls();
    }

    public void deleteCall(CallLogEntry entry) {
        repository.deleteCall(entry);
    }

    /** Quick-block: adds the caller to the blacklist blocking both calls and SMS. */
    public void blockCaller(String number) {
        BlacklistEntry entry = new BlacklistEntry(
                repository.normalizeNumber(number),
                System.currentTimeMillis(),
                true, true, "");
        repository.addToBlacklist(entry);
    }
}
