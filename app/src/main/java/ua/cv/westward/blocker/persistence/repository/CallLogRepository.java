package ua.cv.westward.blocker.persistence.repository;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import io.reactivex.Completable;
import io.reactivex.Observable;
import io.reactivex.Single;
import kotlinx.coroutines.flow.Flow;
import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.model.entity.CallLogRecord;
import ua.cv.westward.blocker.persistence.dao.CallLogDao;

@Singleton
public class CallLogRepository {

    private final CallLogDao callDao;

    @Inject
    public CallLogRepository( CallLogDao callDao ) {
        this.callDao = callDao;
    }

    public Observable<List<CallLogEntity>> getAllCalls() {
        return callDao.getAllCalls();
    }

    public Completable insertCall( CallLogEntity entry ) {
        return Completable.fromAction( () -> callDao.insertAndTrim( CallLogRecord.fromEntity( entry )));
    }

    public Completable insertCalls( List<CallLogEntity> entries ) {
        return Completable.fromAction( () -> callDao.insertAndTrim( toRecords( entries )));
    }

    public Completable deleteCalls( List<CallLogEntity> entries ) {
        return Completable.fromAction( () -> callDao.delete( toRecords( entries )));
    }

    public Single<Integer> countCallsOlderThan( long cutoff ) {
        return callDao.countOlderThan( cutoff );
    }

    public Completable deleteCallsOlderThan( long cutoff ) {
        return Completable.fromAction( () -> callDao.deleteOlderThan( cutoff ));
    }

    public Flow<List<CallLogEntity>> allCalls() { return callDao.allCalls(); }

    @NonNull
    private static List<CallLogRecord> toRecords( @NonNull List<CallLogEntity> entries ) {
        List<CallLogRecord> records = new ArrayList<>( entries.size() );
        for( CallLogEntity entry : entries ) {
            records.add( CallLogRecord.fromEntity( entry ));
        }
        return records;
    }
}

