package ua.cv.westward.blocker.persistence.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import java.util.List;

import io.reactivex.Completable;
import ua.cv.westward.blocker.model.entity.LogEntity;

public interface LogRepository {

    LiveData<List<LogEntity>> getFilteredLog( int priority );
    List<LogEntity> getAllLog();
    void insertLog( @NonNull LogEntity entity );
    Completable deleteLog();
}
