package ua.cv.westward.smscallblocker.persistence.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import java.util.List;

import io.reactivex.Completable;
import ua.cv.westward.smscallblocker.model.entity.LogEntity;

public interface LogRepository {

    LiveData<List<LogEntity>> getAllLog();
    Completable insertLog( @NonNull LogEntity msg );
    Completable deleteLog();
}
