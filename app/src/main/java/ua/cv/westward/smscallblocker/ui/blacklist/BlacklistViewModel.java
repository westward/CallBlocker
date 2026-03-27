package ua.cv.westward.smscallblocker.ui.blacklist;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import ua.cv.westward.smscallblocker.model.entity.BlacklistEntity;
import ua.cv.westward.smscallblocker.persistence.repository.BlockerRepository;

@HiltViewModel
public class BlacklistViewModel extends ViewModel {

    private final BlockerRepository repository;
    public final LiveData<List<BlacklistEntity>> blacklist;

    @Inject
    public BlacklistViewModel(BlockerRepository repository) {
        this.repository = repository;
        this.blacklist  = repository.getBlacklist();
    }

    public void addEntry(String number, boolean blockCalls, boolean blockSms, String note) {
        BlacklistEntity entry = new BlacklistEntity(
                repository.normalizeNumber(number),
                blockCalls, blockSms, note);
        repository.addToBlacklist(entry);
    }

    public void updateEntry( BlacklistEntity entry) {
        repository.updateBlacklist(entry);
    }

    public void removeEntry( BlacklistEntity entry) {
        repository.removeFromBlacklist(entry);
    }
}
