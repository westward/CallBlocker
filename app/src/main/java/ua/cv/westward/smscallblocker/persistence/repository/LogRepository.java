package ua.cv.westward.smscallblocker.persistence.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import java.util.List;

import io.reactivex.Completable;
import ua.cv.westward.smscallblocker.model.entity.LogEntity;

public interface LogRepository {

    LiveData<List<LogEntity>> getFilteredLog( int priority );
    List<LogEntity> getAllLogSync();
    void insertLogSync( @NonNull LogEntity entity );
    Completable deleteLog();
    Completable deleteOldLog( long cutoffTimestamp );
}
