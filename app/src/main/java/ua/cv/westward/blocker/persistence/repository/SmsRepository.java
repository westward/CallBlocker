package ua.cv.westward.blocker.persistence.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import java.util.List;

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

    public Completable insert( @NonNull SmsEntity msg ) {
        return Completable.fromAction( () -> smsDao.insert( msg ));
    }

    public Completable insert( @NonNull List<SmsEntity> messages ) {
        return Completable.fromAction( () -> smsDao.insert( messages ));
    }

    public Completable delete( @NonNull SmsEntity msg ) {
        return Completable.fromAction( () -> smsDao.delete( msg ));
    }

    /** Deletes every message whose sender is in {@code senders}. */
    public Completable deleteAllBySenders( @NonNull List<String> senders ) {
        return Completable.fromAction( () -> smsDao.deleteAllBySenders( senders ));
    }

    /** Returns a live, reactive list of all messages from the given sender. */
    public LiveData<List<SmsEntity>> getBySenderLive( @NonNull String sender ) {
        return smsDao.getBySenderLive( sender );
    }

    /** Returns all messages from any of the given senders. */
    public Single<List<SmsEntity>> getBySenders( @NonNull List<String> senders ) {
        return Single.fromCallable( () -> smsDao.getBySenders( senders ));
    }

    public LiveData<List<SmsGroupSummary>> getGroupedSummaries() {
        return smsDao.getGroupedSummaries();
    }

    public Flowable<Integer> getUnreadCount() {
        return smsDao.getUnreadCount();
    }

    public Completable markAllBySenderAsBlocked( @NonNull String sender, boolean isBlocked ) {
        return Completable.fromAction( () -> smsDao.markAllBySenderAsBlocked( sender, isBlocked ));
    }

    /** Marks all messages from the given sender as read or unread. */
    public Single<Integer> markAllBySenderAsUnread( @NonNull String sender, boolean isUnread ) {
        return Single.fromCallable( () -> smsDao.markAllBySenderAsUnread( sender, isUnread ));
    }
}

