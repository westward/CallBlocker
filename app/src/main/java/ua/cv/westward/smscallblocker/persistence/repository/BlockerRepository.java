package ua.cv.westward.smscallblocker.persistence.repository;

import androidx.lifecycle.LiveData;

import java.util.List;

import ua.cv.westward.smscallblocker.model.entity.BlacklistEntity;
import ua.cv.westward.smscallblocker.model.entity.CallLogEntity;
import ua.cv.westward.smscallblocker.model.entity.SmsMessageEntity;

public interface BlockerRepository {

    // ---- SMS ----
    LiveData<List<SmsMessageEntity>> getReceivedSms();
    LiveData<List<SmsMessageEntity>> getAllSms();
    void insertSms( SmsMessageEntity msg );
    void deleteSms( SmsMessageEntity msg );
    void deleteAllSms();

    // ---- Call log ----
    LiveData<List<CallLogEntity>> getAllCalls();
    void insertCall( CallLogEntity entry );
    void deleteCall( CallLogEntity entry );
    void deleteAllCalls();

    // ---- Blacklist ----
    LiveData<List<BlacklistEntity>> getBlacklist();
    void addToBlacklist( BlacklistEntity entry );
    void updateBlacklist( BlacklistEntity entry );
    void removeFromBlacklist( BlacklistEntity entry );
    void removeFromBlacklistByNumber( String number );

    // ---- Utility ----
    void isNumberBlocked( String number, BlacklistCheckCallback callback );
    String normalizeNumber( String number );

    interface BlacklistCheckCallback {
        void onResult( BlacklistEntity entry );
    }
}
