package ua.cv.westward.smscallblocker.repository;

import androidx.lifecycle.LiveData;

import java.util.List;

import ua.cv.westward.smscallblocker.model.BlacklistEntry;
import ua.cv.westward.smscallblocker.model.CallLogEntry;
import ua.cv.westward.smscallblocker.model.SmsMessage;

public interface BlockerRepository {

    // ---- SMS ----
    LiveData<List<SmsMessage>> getReceivedSms();
    LiveData<List<SmsMessage>> getAllSms();
    void insertSms(SmsMessage msg);
    void deleteSms(SmsMessage msg);

    // ---- Call log ----
    LiveData<List<CallLogEntry>> getAllCalls();
    void insertCall(CallLogEntry entry);
    void deleteCall(CallLogEntry entry);

    // ---- Blacklist ----
    LiveData<List<BlacklistEntry>> getBlacklist();
    void addToBlacklist(BlacklistEntry entry);
    void updateBlacklist(BlacklistEntry entry);
    void removeFromBlacklist(BlacklistEntry entry);
    void removeFromBlacklistByNumber(String number);

    // ---- Utility ----
    void isNumberBlocked(String number, BlacklistCheckCallback callback);
    String normalizeNumber(String number);

    interface BlacklistCheckCallback {
        void onResult(BlacklistEntry entry);
    }
}
