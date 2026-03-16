package ua.cv.westward.smscallblocker.ui.smslist;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import ua.cv.westward.smscallblocker.model.BlacklistEntry;
import ua.cv.westward.smscallblocker.model.SmsMessage;
import ua.cv.westward.smscallblocker.repository.BlockerRepository;

@HiltViewModel
public class SmsViewModel extends ViewModel {

    private final BlockerRepository repository;
    public final LiveData<List<SmsMessage>> receivedSms;

    @Inject
    public SmsViewModel(BlockerRepository repository) {
        this.repository  = repository;
        this.receivedSms = repository.getReceivedSms();
    }

    public void deleteSms(SmsMessage msg) {
        repository.deleteSms(msg);
    }

    /** Quick-block: adds the sender to the blacklist blocking both calls and SMS. */
    public void blockSender(String number) {
        BlacklistEntry entry = new BlacklistEntry(
                repository.normalizeNumber(number),
                System.currentTimeMillis(),
                true, true, "");
        repository.addToBlacklist(entry);
    }
}
