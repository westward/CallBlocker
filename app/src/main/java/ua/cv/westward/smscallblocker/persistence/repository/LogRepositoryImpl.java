package ua.cv.westward.smscallblocker.persistence.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import io.reactivex.Completable;
import ua.cv.westward.smscallblocker.model.entity.LogEntity;
import ua.cv.westward.smscallblocker.persistence.dao.LogDao;
import ua.cv.westward.smscallblocker.utils.RxUtils;

@Singleton
public class LogRepositoryImpl implements LogRepository {

    private final LogDao logDao;

    @Inject
    public LogRepositoryImpl( LogDao logDao ) {
        this.logDao = logDao;
    }

    @Override
    public LiveData<List<LogEntity>> getAllLog() {
        return logDao.getAllLog();
    }

    @Override
    public List<LogEntity> getAllLogSync() {
        return logDao.getAllLogSync();
    }

    @Override
    public Completable insertLog( @NonNull LogEntity msg ) {
        return Completable.fromAction( () -> logDao.insert( msg ))
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    @Override
    public Completable deleteLog() {
        return Completable.fromAction( logDao::deleteAllLog )
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    @Override
    public Completable deleteOldLog( long cutoffTimestamp ) {
        return Completable.fromAction( () -> logDao.deleteOldLog( cutoffTimestamp ))
            .compose( RxUtils.applyCompletableSchedulers() );
    }
}
