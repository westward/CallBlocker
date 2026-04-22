package ua.cv.westward.blocker.persistence.repository;

import androidx.lifecycle.LiveData;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import io.reactivex.Completable;
import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.persistence.dao.CallLogDao;

@Singleton
public class CallLogRepository {

    private final CallLogDao callDao;

    @Inject
    public CallLogRepository( CallLogDao callDao ) {
        this.callDao = callDao;
    }

    public LiveData<List<CallLogEntity>> getAllCalls() {
        return callDao.getAllCalls();
    }

    public Completable insertCall( CallLogEntity entry ) {
        return Completable.fromAction( () -> callDao.insert( entry ));
    }

    public Completable deleteCall( CallLogEntity entry ) {
        return Completable.fromAction( () -> callDao.delete( entry ));
    }

    public Completable deleteAllCalls() {
        return Completable.fromAction( callDao::deleteAll );
    }
}

