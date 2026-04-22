package ua.cv.westward.blocker.persistence.repository;

import androidx.lifecycle.LiveData;

import org.apache.commons.lang3.ObjectUtils;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import io.reactivex.Completable;
import io.reactivex.Single;
import ua.cv.westward.blocker.model.entity.BlacklistEntity;
import ua.cv.westward.blocker.persistence.dao.BlacklistDao;

@Singleton
public class BlacklistRepository {

    private final BlacklistDao blacklistDao;

    @Inject
    public BlacklistRepository( BlacklistDao blacklistDao ) {
        this.blacklistDao = blacklistDao;
    }

    // ---- Blacklist ----

    public LiveData<List<BlacklistEntity>> getBlacklist() {
        return blacklistDao.getAll();
    }

    public Completable addToBlacklist( BlacklistEntity entry ) {
        return Completable.fromAction( () -> blacklistDao.insertOrIgnore( entry ));
    }

    public Completable updateBlacklist( BlacklistEntity entry ) {
        return Completable.fromAction( () -> blacklistDao.update( entry ));
    }

    public Completable removeFromBlacklist( BlacklistEntity entry ) {
        return Completable.fromAction( () -> blacklistDao.delete( entry ));
    }

    public Completable removeFromBlacklistByNumber( String number ) {
        return Completable.fromAction( () -> blacklistDao.deleteByNumber( number ));
    }

    // ---- Utility ----

    public Single<BlacklistEntity> isNumberBlocked( String number ) {
        return Single.fromCallable( () -> {
            final String normalized = normalizeNumber( number );
            final BlacklistEntity entity = blacklistDao.findByNumber( normalized );
            return ObjectUtils.getIfNull( entity, new BlacklistEntity.Builder()
                .phoneNumber( normalized )
                .blockCalls( false )
                .blockSms( false )
                .note( "Not a blacklisted number" )
                .build() );
            });
    }

    public String normalizeNumber( String number ) {
        if (number == null) return "";
        return number.replaceAll( "[^+0-9]", "" );
    }
}

