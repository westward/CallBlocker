package ua.cv.westward.smscallblocker.persistence.repository;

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
import ua.cv.westward.smscallblocker.model.entity.BlacklistEntity;
import ua.cv.westward.smscallblocker.model.entity.CallLogEntity;
import ua.cv.westward.smscallblocker.model.entity.SmsEntity;
import ua.cv.westward.smscallblocker.persistence.dao.BlacklistDao;
import ua.cv.westward.smscallblocker.persistence.dao.CallLogDao;
import ua.cv.westward.smscallblocker.persistence.dao.SmsDao;
import ua.cv.westward.smscallblocker.utils.RxUtils;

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
    public LiveData<List<SmsEntity>> getReceivedSms() {
        return smsDao.getReceivedSms();
    }

    @Override
    public LiveData<List<SmsEntity>> getAllSms() {
        return smsDao.getAllSms();
    }

    @Override
    public Flowable<Integer> getUnreadSmsCount() {
        return smsDao.getUnreadSmsCount();
    }

    @Override
    public Completable insertSms( @NonNull SmsEntity msg ) {
        return Completable.fromAction( () -> smsDao.insert( msg ))
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    @Override
    public Completable insertSms( @NonNull List<SmsEntity> messages ) {
        return Completable.fromAction( () -> smsDao.insert( messages ))
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    @Override
    public Completable deleteSms( @NonNull SmsEntity msg ) {
        return Completable.fromAction( () -> smsDao.delete( msg ))
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    @Override
    public Completable deleteSelectedSms( @NonNull Set<Long> ids ) {
        return Completable.fromAction( () -> smsDao.deleteSelectedSms( ids ))
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    @Override
    public Single<List<SmsEntity>> getSmsByIds( @NonNull Set<Long> ids ) {
        return Single.fromCallable( () -> smsDao.getSmsByIds( ids ))
            .compose( RxUtils.applySingleSchedulers() );
    }

    @Override
    public Completable markAllSmsAsBlocked( @NonNull String sender, boolean isBlocked ) {
        return Completable.fromAction( () -> smsDao.markAllAsBlocked( sender, isBlocked ))
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    @Override
    public Completable markSmsAsUnread( @NonNull SmsEntity entity, boolean isUnread ) {
        return Completable.fromAction( () -> smsDao.markAsUnread( entity.id, isUnread ))
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    // ---- Call log ----

    @Override
    public LiveData<List<CallLogEntity>> getAllCalls() {
        return callDao.getAllCalls();
    }

    @Override
    public Completable insertCall( CallLogEntity entry ) {
        return Completable.fromAction( () -> callDao.insert( entry ))
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    @Override
    public Completable deleteCall( CallLogEntity entry ) {
        return Completable.fromAction( () -> callDao.delete( entry ))
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    @Override
    public Completable deleteAllCalls() {
        return Completable.fromAction( callDao::deleteAll )
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    // ---- Blacklist ----

    @Override
    public LiveData<List<BlacklistEntity>> getBlacklist() {
        return blacklistDao.getAll();
    }

    @Override
    public Completable addToBlacklist( BlacklistEntity entry ) {
        return Completable.fromAction( () -> blacklistDao.insert( entry ))
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    @Override
    public Completable updateBlacklist( BlacklistEntity entry ) {
        return Completable.fromAction( () -> blacklistDao.update( entry ))
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    @Override
    public Completable removeFromBlacklist( BlacklistEntity entry ) {
        return Completable.fromAction( () -> blacklistDao.delete( entry ))
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    @Override
    public Completable removeFromBlacklistByNumber( String number ) {
        return Completable.fromAction( () -> blacklistDao.deleteByNumber( number ))
            .compose( RxUtils.applyCompletableSchedulers() );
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
            })
            .compose( RxUtils.applySingleSchedulers() );
    }

    @Override
    public String normalizeNumber( String number ) {
        if (number == null) return "";
        return number.replaceAll( "[^+0-9]", "" );
    }
}
