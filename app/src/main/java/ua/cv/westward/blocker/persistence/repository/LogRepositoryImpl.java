package ua.cv.westward.blocker.persistence.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import io.reactivex.Completable;
import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.model.entity.LogEntity;
import ua.cv.westward.blocker.persistence.dao.LogDao;
import ua.cv.westward.blocker.persistence.settings.Metadata;
import ua.cv.westward.blocker.persistence.settings.Settings;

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
    public List<LogEntity> getAllLog() {
        return logDao.getAllLogSync();
    }

    @Override
    public Completable insertLog( @NonNull LogEntity entity ) {
        return Completable.fromAction( () -> {
            logDao.insert( entity );
            // periodic cleanup of old log entries
            final long now = System.currentTimeMillis();
            if( now - lastCleanupTs > AppConstants.LOG_CLEANUP_PERIOD ) {
                lastCleanupTs = now;
                final long ts = now - settings.getLong( Metadata.LOG_CLEANUP_HOURS ) * 60 * 60 * 1000L;
                logDao.deleteOldLog( ts );
            }
        });
    }

    @Override
    public Completable deleteLog() {
        return Completable.fromAction( logDao::deleteAllLog );
    }
}
