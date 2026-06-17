package ua.cv.westward.blocker.persistence.repository;

import androidx.lifecycle.LiveData;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import io.reactivex.Completable;
import io.reactivex.Single;
import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.model.entity.RuleEntity;
import ua.cv.westward.blocker.persistence.dao.RuleDao;
import ua.cv.westward.blocker.utils.PhoneUtils;

@Singleton
public class RuleRepository {

    private final RuleDao ruleDao;

    @Inject
    public RuleRepository( RuleDao ruleDao ) {
        this.ruleDao = ruleDao;
    }

    public LiveData<List<RuleEntity>> getRules( int type, String sortOrder ) {
        return AppConstants.SORT_BY_DATE.equals( sortOrder )
            ? ruleDao.getAllByTypeSortByDate( type )
            : ruleDao.getAllByTypeSortByNumber( type );
    }

    public Completable addRule( RuleEntity rule ) {
        return Completable.fromAction( () -> ruleDao.insertOrIgnore( rule ));
    }

    public Completable updateRule( RuleEntity rule ) {
        return Completable.fromAction( () -> ruleDao.update( rule ));
    }

    public Completable deleteRule( RuleEntity rule ) {
        return Completable.fromAction( () -> ruleDao.delete( rule ));
    }

    public Completable deleteRuleByNumber( String number ) {
        return Completable.fromAction( () -> ruleDao.deleteByNumber( number ));
    }

    public Single<RuleEntity> findRule( String number ) {
        return Single.fromCallable( () -> {
            final String normalized = PhoneUtils.normalizeNumber( number );
            RuleEntity rule = ruleDao.findByNumber( normalized );
            if (rule == null) {
                // Return a "neutral" rule if not found
                return new RuleEntity.Builder()
                    .phoneNumber( normalized )
                    .build();
            }
            return rule;
        });
    }
}
