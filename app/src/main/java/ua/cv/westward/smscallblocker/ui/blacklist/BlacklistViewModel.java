package ua.cv.westward.smscallblocker.ui.blacklist;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import ua.cv.westward.smscallblocker.model.BlacklistEntry;
import ua.cv.westward.smscallblocker.repository.BlockerRepository;

@HiltViewModel
public class BlacklistViewModel extends ViewModel {

    private final BlockerRepository repository;
    public final LiveData<List<BlacklistEntry>> blacklist;

    @Inject
    public BlacklistViewModel(BlockerRepository repository) {
        this.repository = repository;
        this.blacklist  = repository.getBlacklist();
    }

    public void addEntry(String number, boolean blockCalls, boolean blockSms, String note) {
        BlacklistEntry entry = new BlacklistEntry(
                repository.normalizeNumber(number),
                System.currentTimeMillis(),
                blockCalls, blockSms, note);
        repository.addToBlacklist(entry);
    }

    public void updateEntry(BlacklistEntry entry) {
        repository.updateBlacklist(entry);
    }

    public void removeEntry(BlacklistEntry entry) {
        repository.removeFromBlacklist(entry);
    }
}
