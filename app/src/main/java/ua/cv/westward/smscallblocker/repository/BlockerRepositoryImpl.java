package ua.cv.westward.smscallblocker.repository;

import androidx.lifecycle.LiveData;

import java.util.List;
import java.util.concurrent.ExecutorService;

import javax.inject.Inject;
import javax.inject.Singleton;

import ua.cv.westward.smscallblocker.database.BlacklistDao;
import ua.cv.westward.smscallblocker.database.CallLogDao;
import ua.cv.westward.smscallblocker.database.SmsMessageDao;
import ua.cv.westward.smscallblocker.model.BlacklistEntry;
import ua.cv.westward.smscallblocker.model.CallLogEntry;
import ua.cv.westward.smscallblocker.model.SmsMessage;

@Singleton
public class BlockerRepositoryImpl implements BlockerRepository {

    private final SmsMessageDao smsDao;
    private final CallLogDao callDao;
    private final BlacklistDao blacklistDao;
    private final ExecutorService executor;

    @Inject
    public BlockerRepositoryImpl(SmsMessageDao smsDao,
                                 CallLogDao callDao,
                                 BlacklistDao blacklistDao,
                                 ExecutorService executor) {
        this.smsDao      = smsDao;
        this.callDao     = callDao;
        this.blacklistDao = blacklistDao;
        this.executor    = executor;
    }

    // ---- SMS ----

    @Override
    public LiveData<List<SmsMessage>> getReceivedSms() {
        return smsDao.getReceivedSms();
    }

    @Override
    public LiveData<List<SmsMessage>> getAllSms() {
        return smsDao.getAllSms();
    }

    @Override
    public void insertSms(SmsMessage msg) {
        executor.execute(() -> smsDao.insert(msg));
    }

    @Override
    public void deleteSms(SmsMessage msg) {
        executor.execute(() -> smsDao.delete(msg));
    }

    // ---- Call log ----

    @Override
    public LiveData<List<CallLogEntry>> getAllCalls() {
        return callDao.getAllCalls();
    }

    @Override
    public void insertCall(CallLogEntry entry) {
        executor.execute(() -> callDao.insert(entry));
    }

    @Override
    public void deleteCall(CallLogEntry entry) {
        executor.execute(() -> callDao.delete(entry));
    }

    // ---- Blacklist ----

    @Override
    public LiveData<List<BlacklistEntry>> getBlacklist() {
        return blacklistDao.getAll();
    }

    @Override
    public void addToBlacklist(BlacklistEntry entry) {
        executor.execute(() -> blacklistDao.insert(entry));
    }

    @Override
    public void updateBlacklist(BlacklistEntry entry) {
        executor.execute(() -> blacklistDao.update(entry));
    }

    @Override
    public void removeFromBlacklist(BlacklistEntry entry) {
        executor.execute(() -> blacklistDao.delete(entry));
    }

    @Override
    public void removeFromBlacklistByNumber(String number) {
        executor.execute(() -> blacklistDao.deleteByNumber(number));
    }

    // ---- Utility ----

    @Override
    public void isNumberBlocked(String number, BlacklistCheckCallback callback) {
        executor.execute(() -> {
            BlacklistEntry entry = blacklistDao.findByNumber(normalizeNumber(number));
            callback.onResult(entry);
        });
    }

    @Override
    public String normalizeNumber(String number) {
        if (number == null) return "";
        return number.replaceAll("[^+0-9]", "");
    }
}
