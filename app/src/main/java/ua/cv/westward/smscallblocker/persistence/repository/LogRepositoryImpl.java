package ua.cv.westward.smscallblocker.persistence.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import io.reactivex.Completable;
import ua.cv.westward.smscallblocker.AppConstants;
import ua.cv.westward.smscallblocker.model.entity.LogEntity;
import ua.cv.westward.smscallblocker.persistence.dao.LogDao;
import ua.cv.westward.smscallblocker.persistence.settings.Metadata;
import ua.cv.westward.smscallblocker.persistence.settings.Settings;
import ua.cv.westward.smscallblocker.utils.RxUtils;

@Singleton
public class LogRepositoryImpl implements LogRepository {

    private final LogDao logDao;
    private final Settings settings;
    private long lastCleanupTs;

    @Inject
    public LogRepositoryImpl( LogDao logDao, Settings settings ) {
        this.logDao = logDao;
        this.settings = settings;
    }

    @Override
    public LiveData<List<LogEntity>> getFilteredLog( int priority ) {
        return logDao.getFilteredLog( priority );
    }

    @Override
    public List<LogEntity> getAllLogSync() {
        return logDao.getAllLogSync();
    }

    @Override
    public void insertLogSync( @NonNull LogEntity entity ) {
        logDao.insert( entity );
        // periodic old entries cleanup
        final long now = System.currentTimeMillis();
        if( now - lastCleanupTs > AppConstants.LOG_CLEANUP_PERIOD ) {
            lastCleanupTs = now;
            final long ts = now - settings.getLong( Metadata.LOG_CLEANUP_HOURS ) * 60 * 60 * 1000L;
            logDao.deleteOldLog( ts );
        }
    }

    @Override
    public Completable deleteLog() {
        return Completable.fromAction( logDao::deleteAllLog )
            .compose( RxUtils.applyCompletableSchedulers() );
    }
}
