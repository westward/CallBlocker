package ua.cv.westward.blocker.persistence.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import java.util.List;
import java.util.Set;

import io.reactivex.Completable;
import io.reactivex.Flowable;
import io.reactivex.Single;
import ua.cv.westward.blocker.model.entity.BlacklistEntity;
import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.model.entity.SmsEntity;

@SuppressWarnings("UnusedReturnValue")
public interface BlockerRepository {

    // ---- SMS ----
    LiveData<List<SmsEntity>> getAllSms();
    Flowable<Integer> getUnreadSmsCount();
    Completable insertSms( @NonNull SmsEntity msg );
    Completable insertSms( @NonNull List<SmsEntity> messages );
    Completable deleteSms( @NonNull SmsEntity msg );
    Completable deleteSelectedSms( @NonNull Set<Long> ids );
    Single<List<SmsEntity>> getSmsByIds( @NonNull Set<Long> ids );
    Completable markAllSmsAsBlocked( @NonNull String sender, boolean isBlocked );
    Completable markSmsAsUnread( @NonNull SmsEntity entity, boolean isUnread );

    // ---- Call log ----
    LiveData<List<CallLogEntity>> getAllCalls();
    Completable insertCallAsync( CallLogEntity entry );
    Completable deleteCallAsync( CallLogEntity entry );
    Completable deleteAllCallsAsync();

    // ---- Blacklist ----
    LiveData<List<BlacklistEntity>> getBlacklist();
    Completable addToBlacklistAsync( BlacklistEntity entry );       //todo remove async
    Completable addToBlacklist( BlacklistEntity entry );
    Completable updateBlacklistAsync( BlacklistEntity entry );      //todo remove async
    Completable removeFromBlacklistAsync( BlacklistEntity entry );  //todo remove async
    Completable removeFromBlacklistByNumber( String number );

    // ---- Utility ----
    Single<BlacklistEntity> isNumberBlockedAsync( String number );
    String normalizeNumber( String number );
}
