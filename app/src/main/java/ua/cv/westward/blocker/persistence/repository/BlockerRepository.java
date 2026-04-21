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
    /** Deletes every message whose sender equals {@code sender}. */
    Completable deleteAllSmsBySender( @NonNull String sender );
    /** Deletes every message whose sender is in {@code senders}. */
    Completable deleteAllSmsBySenders( @NonNull Set<String> senders );
    Single<List<SmsEntity>> getSmsByIds( @NonNull Set<Long> ids );
    /** Returns all messages from the given sender. */
    Single<List<SmsEntity>> getSmsBySender( @NonNull String sender );
    /** Returns a live, reactive list of all messages from the given sender. */
    LiveData<List<SmsEntity>> getSmsBySenderLive( @NonNull String sender );
    /** Returns all messages from any of the given senders. */
    Single<List<SmsEntity>> getSmsBySenders( @NonNull Set<String> senders );
    Completable markAllSmsAsBlocked( @NonNull String sender, boolean isBlocked );
    Completable markSelectedSmsAsUnread( @NonNull Set<Long> ids, boolean isUnread );
    /** Marks all messages from the given sender as read or unread. */
    Completable markAllSmsBySenderAsUnread( @NonNull String sender, boolean isUnread );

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
