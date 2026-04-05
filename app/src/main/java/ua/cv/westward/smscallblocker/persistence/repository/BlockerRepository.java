package ua.cv.westward.smscallblocker.persistence.repository;

import androidx.lifecycle.LiveData;

import java.util.List;

import io.reactivex.Completable;
import io.reactivex.Flowable;
import io.reactivex.Single;
import ua.cv.westward.smscallblocker.model.entity.BlacklistEntity;
import ua.cv.westward.smscallblocker.model.entity.CallLogEntity;
import ua.cv.westward.smscallblocker.model.entity.SmsMessageEntity;

@SuppressWarnings("UnusedReturnValue")
public interface BlockerRepository {

    // ---- SMS ----
    LiveData<List<SmsMessageEntity>> getReceivedSms();
    LiveData<List<SmsMessageEntity>> getAllSms();
    Flowable<Integer> getUnreadSmsCount();
    Completable insertSms( SmsMessageEntity msg );
    Completable deleteSms( SmsMessageEntity msg );
    Completable deleteAllSms();

    // ---- Call log ----
    LiveData<List<CallLogEntity>> getAllCalls();
    Completable insertCall( CallLogEntity entry );
    Completable deleteCall( CallLogEntity entry );
    Completable deleteAllCalls();

    // ---- Blacklist ----
    LiveData<List<BlacklistEntity>> getBlacklist();
    Completable addToBlacklist( BlacklistEntity entry );
    Completable updateBlacklist( BlacklistEntity entry );
    Completable removeFromBlacklist( BlacklistEntity entry );
    Completable removeFromBlacklistByNumber( String number );

    // ---- Utility ----
    Single<BlacklistEntity> isNumberBlocked( String number );
    String normalizeNumber( String number );
}
