package ua.cv.westward.blocker.persistence.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import org.apache.commons.lang3.ObjectUtils;

import java.util.List;
import java.util.Set;

import javax.inject.Inject;
import javax.inject.Singleton;

import io.reactivex.Completable;
import io.reactivex.Flowable;
import io.reactivex.Single;
import ua.cv.westward.blocker.model.entity.BlacklistEntity;
import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.model.entity.SmsGroupSummary;
import ua.cv.westward.blocker.persistence.dao.BlacklistDao;
import ua.cv.westward.blocker.persistence.dao.CallLogDao;
import ua.cv.westward.blocker.persistence.dao.SmsDao;

@Singleton
public class BlockerRepositoryImpl implements BlockerRepository {

    private final SmsDao smsDao;
    private final CallLogDao callDao;
    private final BlacklistDao blacklistDao;

    @Inject
    public BlockerRepositoryImpl( SmsDao smsDao, CallLogDao callDao, BlacklistDao blacklistDao ) {
        this.smsDao      = smsDao;
        this.callDao     = callDao;
        this.blacklistDao = blacklistDao;
    }

    // ---- SMS ----

    @Override
    public LiveData<List<SmsEntity>> getAllSms() {
        return smsDao.getAllSms();
    }

    @Override
    public LiveData<List<SmsGroupSummary>> getGroupedSmsSummaries() {
        return smsDao.getGroupedSmsSummaries();
    }

    @Override
    public Flowable<Integer> getUnreadSmsCount() {
        return smsDao.getUnreadSmsCount();
    }

    @Override
    public Completable insertSms( @NonNull SmsEntity msg ) {
        return Completable.fromAction( () -> smsDao.insert( msg ));
    }

    @Override
    public Completable insertSms( @NonNull List<SmsEntity> messages ) {
        return Completable.fromAction( () -> smsDao.insert( messages ));
    }

    @Override
    public Completable deleteSms( @NonNull SmsEntity msg ) {
        return Completable.fromAction( () -> smsDao.delete( msg ));
    }

    @Override
    public Completable deleteSelectedSms( @NonNull Set<Long> ids ) {
        return Completable.fromAction( () -> smsDao.deleteSelectedSms( ids ));
    }

    @Override
    public Completable deleteAllSmsBySender( @NonNull String sender ) {
        return Completable.fromAction( () -> smsDao.deleteAllBySender( sender ));
    }

    @Override
    public Completable deleteAllSmsBySenders( @NonNull Set<String> senders ) {
        return Completable.fromAction( () -> smsDao.deleteAllBySenders( senders ));
    }

    @Override
    public Single<List<SmsEntity>> getSmsByIds( @NonNull Set<Long> ids ) {
        return Single.fromCallable( () -> smsDao.getSmsByIds( ids ));
    }

    @Override
    public Single<List<SmsEntity>> getSmsBySender( @NonNull String sender ) {
        return Single.fromCallable( () -> smsDao.getSmsBySender( sender ));
    }

    @Override
    public LiveData<List<SmsEntity>> getSmsBySenderLive( @NonNull String sender ) {
        return smsDao.getSmsBySenderLive( sender );
    }

    @Override
    public Single<List<SmsEntity>> getSmsBySenders( @NonNull Set<String> senders ) {
        return Single.fromCallable( () -> smsDao.getSmsBySenders( senders ));
    }

    @Override
    public Completable markAllSmsAsBlocked( @NonNull String sender, boolean isBlocked ) {
        return Completable.fromAction( () -> smsDao.markAllAsBlocked( sender, isBlocked ));
    }

    @Override
    public Completable markSelectedSmsAsUnread( @NonNull Set<Long> ids, boolean isUnread ) {
        return Completable.fromAction( () -> smsDao.markSelectedSmsAsUnread( ids, isUnread ));
    }

    @Override
    public Completable markAllSmsBySenderAsUnread( @NonNull String sender, boolean isUnread ) {
        return Completable.fromAction( () -> smsDao.markAllBySenderAsUnread( sender, isUnread ));
    }

    // ---- Call log ----

    @Override
    public LiveData<List<CallLogEntity>> getAllCalls() {
        return callDao.getAllCalls();
    }

    @Override
    public Completable insertCall( CallLogEntity entry ) {
        return Completable.fromAction( () -> callDao.insert( entry ));
    }

    @Override
    public Completable deleteCall( CallLogEntity entry ) {
        return Completable.fromAction( () -> callDao.delete( entry ));
    }

    @Override
    public Completable deleteAllCalls() {
        return Completable.fromAction( callDao::deleteAll );
    }

    // ---- Blacklist ----

    @Override
    public LiveData<List<BlacklistEntity>> getBlacklist() {
        return blacklistDao.getAll();
    }

    @Override
    public Completable addToBlacklist( BlacklistEntity entry ) {
        return Completable.fromAction( () -> blacklistDao.insertOrIgnore( entry ));
    }

    @Override
    public Completable updateBlacklist( BlacklistEntity entry ) {
        return Completable.fromAction( () -> blacklistDao.update( entry ));
    }

    @Override
    public Completable removeFromBlacklist( BlacklistEntity entry ) {
        return Completable.fromAction( () -> blacklistDao.delete( entry ));
    }

    @Override
    public Completable removeFromBlacklistByNumber( String number ) {
        return Completable.fromAction( () -> blacklistDao.deleteByNumber( number ));
    }

    // ---- Utility ----

    @Override
    public Single<BlacklistEntity> isNumberBlocked( String number ) {
        return Single.fromCallable( () -> {
            final String normalized = normalizeNumber( number );
            final BlacklistEntity entity = blacklistDao.findByNumber( normalized );
            return ObjectUtils.getIfNull( entity, new BlacklistEntity.Builder()
                .phoneNumber( normalized )
                .blockCalls( false )
                .blockSms( false )
                .note( "Not a blacklisted number" )
                .build() );
            });
    }

    @Override
    public String normalizeNumber( String number ) {
        if (number == null) return "";
        return number.replaceAll( "[^+0-9]", "" );
    }
}
