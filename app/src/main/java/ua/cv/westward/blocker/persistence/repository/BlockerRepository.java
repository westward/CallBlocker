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
import ua.cv.westward.blocker.model.entity.SmsGroupSummary;

@SuppressWarnings("UnusedReturnValue")
public interface BlockerRepository {

    // ---- SMS ----
    LiveData<List<SmsEntity>> getAllSms();
    LiveData<List<SmsGroupSummary>> getGroupedSmsSummaries();
    Flowable<Integer> getUnreadSmsCount();
    Completable insertSms( @NonNull SmsEntity msg );
    Completable insertSms( @NonNull List<SmsEntity> messages );
    Completable deleteSms( @NonNull SmsEntity msg );
    Completable deleteSelectedSms( @NonNull Set<Long> ids );
    Single<List<SmsEntity>> getSmsByIds( @NonNull Set<Long> ids );
    Completable markAllSmsAsBlocked( @NonNull String sender, boolean isBlocked );
    Completable markSelectedSmsAsUnread( @NonNull Set<Long> ids, boolean isUnread );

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
