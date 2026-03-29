package ua.cv.westward.smscallblocker.persistence.repository;

import androidx.lifecycle.LiveData;

import java.util.List;
import java.util.concurrent.ExecutorService;

import javax.inject.Inject;
import javax.inject.Singleton;

import ua.cv.westward.smscallblocker.model.entity.BlacklistEntity;
import ua.cv.westward.smscallblocker.model.entity.CallLogEntity;
import ua.cv.westward.smscallblocker.model.entity.SmsMessageEntity;
import ua.cv.westward.smscallblocker.persistence.dao.BlacklistDao;
import ua.cv.westward.smscallblocker.persistence.dao.CallLogDao;
import ua.cv.westward.smscallblocker.persistence.dao.SmsMessageDao;

@Singleton
public class BlockerRepositoryImpl implements BlockerRepository {

    private final SmsMessageDao smsDao;
    private final CallLogDao callDao;
    private final BlacklistDao blacklistDao;
    private final ExecutorService executor;

    @Inject
    public BlockerRepositoryImpl( SmsMessageDao smsDao, CallLogDao callDao, BlacklistDao blacklistDao,
                                  ExecutorService executor ) {
        this.smsDao      = smsDao;
        this.callDao     = callDao;
        this.blacklistDao = blacklistDao;
        this.executor    = executor;
    }

    // ---- SMS ----

    @Override
    public LiveData<List<SmsMessageEntity>> getReceivedSms() {
        return smsDao.getReceivedSms();
    }

    @Override
    public LiveData<List<SmsMessageEntity>> getAllSms() {
        return smsDao.getAllSms();
    }

    @Override
    public void insertSms( SmsMessageEntity msg ) {
        executor.execute( () -> smsDao.insert( msg ));
    }

    @Override
    public void deleteSms( SmsMessageEntity msg ) {
        executor.execute( () -> smsDao.delete( msg ));
    }

    @Override
    public void deleteAllSms() {
        executor.execute( smsDao::deleteAll );
    }

    // ---- Call log ----

    @Override
    public LiveData<List<CallLogEntity>> getAllCalls() {
        return callDao.getAllCalls();
    }

    @Override
    public void insertCall( CallLogEntity entry ) {
        executor.execute(() -> callDao.insert( entry ));
    }

    @Override
    public void deleteCall( CallLogEntity entry ) {
        executor.execute(() -> callDao.delete( entry ));
    }

    @Override
    public void deleteAllCalls() {
        executor.execute( callDao::deleteAll );
    }

    // ---- Blacklist ----

    @Override
    public LiveData<List<BlacklistEntity>> getBlacklist() {
        return blacklistDao.getAll();
    }

    @Override
    public void addToBlacklist( BlacklistEntity entry ) {
        executor.execute( () -> blacklistDao.insert( entry ));
    }

    @Override
    public void updateBlacklist( BlacklistEntity entry ) {
        executor.execute( () -> blacklistDao.update( entry ));
    }

    @Override
    public void removeFromBlacklist( BlacklistEntity entry ) {
        executor.execute( () -> blacklistDao.delete( entry ));
    }

    @Override
    public void removeFromBlacklistByNumber( String number ) {
        executor.execute( () -> blacklistDao.deleteByNumber( number ));
    }

    // ---- Utility ----

    @Override
    public void isNumberBlocked( String number, BlacklistCheckCallback callback ) {
        executor.execute(() -> {
            BlacklistEntity entry = blacklistDao.findByNumber( normalizeNumber( number ));
            callback.onResult( entry );
        });
    }

    @Override
    public String normalizeNumber( String number ) {
        if (number == null) return "";
        return number.replaceAll( "[^+0-9]", "" );
    }
}
