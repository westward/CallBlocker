package ua.cv.westward.smscallblocker.persistence.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import java.util.List;

import io.reactivex.Completable;
import ua.cv.westward.smscallblocker.model.entity.LogEntity;

public interface LogRepository {

    LiveData<List<LogEntity>> getAllLog();
    List<LogEntity> getAllLogSync();
    Completable insertLog( @NonNull LogEntity msg );
    Completable deleteLog();
    Completable deleteOldLog( long cutoffTimestamp );
}
