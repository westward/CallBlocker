package ua.cv.westward.smscallblocker.ui.smslist;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import ua.cv.westward.smscallblocker.database.entity.BlacklistEntity;
import ua.cv.westward.smscallblocker.database.entity.SmsMessageEntity;
import ua.cv.westward.smscallblocker.database.repository.BlockerRepository;

@HiltViewModel
public class SmsViewModel extends ViewModel {

    private final BlockerRepository repository;
    public final LiveData<List<SmsMessageEntity>> receivedSms;

    @Inject
    public SmsViewModel(BlockerRepository repository) {
        this.repository  = repository;
        this.receivedSms = repository.getReceivedSms();
    }

    public void deleteSms( SmsMessageEntity msg) {
        repository.deleteSms(msg);
    }

    /** Quick-block: adds the sender to the blacklist blocking both calls and SMS. */
    public void blockSender(String number) {
        BlacklistEntity entry = new BlacklistEntity(
                repository.normalizeNumber(number),
                true, true, "");
        repository.addToBlacklist(entry);
    }
}
