package ua.cv.westward.blocker.persistence.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import java.util.List;
import java.util.Set;

import javax.inject.Inject;
import javax.inject.Singleton;

import io.reactivex.Completable;
import io.reactivex.Flowable;
import io.reactivex.Single;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.model.entity.SmsGroupSummary;
import ua.cv.westward.blocker.persistence.dao.SmsDao;

@Singleton
public class SmsRepository {

    private final SmsDao smsDao;

    @Inject
    public SmsRepository( SmsDao smsDao ) {
        this.smsDao = smsDao;
    }

    public LiveData<List<SmsEntity>> getAllSms() {
        return smsDao.getAllSms();
    }

    public LiveData<List<SmsGroupSummary>> getGroupedSmsSummaries() {
        return smsDao.getGroupedSmsSummaries();
    }

    public Flowable<Integer> getUnreadSmsCount() {
        return smsDao.getUnreadSmsCount();
    }

    public Completable insertSms( @NonNull SmsEntity msg ) {
        return Completable.fromAction( () -> smsDao.insert( msg ));
    }

    public Completable insertSms( @NonNull List<SmsEntity> messages ) {
        return Completable.fromAction( () -> smsDao.insert( messages ));
    }

    public Completable deleteSms( @NonNull SmsEntity msg ) {
        return Completable.fromAction( () -> smsDao.delete( msg ));
    }

    public Completable deleteSelectedSms( @NonNull Set<Long> ids ) {
        return Completable.fromAction( () -> smsDao.deleteSelectedSms( ids ));
    }

    /** Deletes every message whose sender equals {@code sender}. */
    public Completable deleteAllSmsBySender( @NonNull String sender ) {
        return Completable.fromAction( () -> smsDao.deleteAllBySender( sender ));
    }

    /** Deletes every message whose sender is in {@code senders}. */
    public Completable deleteAllSmsBySenders( @NonNull Set<String> senders ) {
        return Completable.fromAction( () -> smsDao.deleteAllBySenders( senders ));
    }

    public Single<List<SmsEntity>> getSmsByIds( @NonNull Set<Long> ids ) {
        return Single.fromCallable( () -> smsDao.getSmsByIds( ids ));
    }

    /** Returns all messages from the given sender. */
    public Single<List<SmsEntity>> getSmsBySender( @NonNull String sender ) {
        return Single.fromCallable( () -> smsDao.getSmsBySender( sender ));
    }

    /** Returns a live, reactive list of all messages from the given sender. */
    public LiveData<List<SmsEntity>> getSmsBySenderLive( @NonNull String sender ) {
        return smsDao.getSmsBySenderLive( sender );
    }

    /** Returns all messages from any of the given senders. */
    public Single<List<SmsEntity>> getSmsBySenders( @NonNull Set<String> senders ) {
        return Single.fromCallable( () -> smsDao.getSmsBySenders( senders ));
    }

    public Completable markAllSmsAsBlocked( @NonNull String sender, boolean isBlocked ) {
        return Completable.fromAction( () -> smsDao.markAllAsBlocked( sender, isBlocked ));
    }

    public Completable markSelectedSmsAsUnread( @NonNull Set<Long> ids, boolean isUnread ) {
        return Completable.fromAction( () -> smsDao.markSelectedSmsAsUnread( ids, isUnread ));
    }

    /** Marks all messages from the given sender as read or unread. */
    public Completable markAllSmsBySenderAsUnread( @NonNull String sender, boolean isUnread ) {
        return Completable.fromAction( () -> smsDao.markAllBySenderAsUnread( sender, isUnread ));
    }
}

