package ua.cv.westward.blocker.persistence.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import ua.cv.westward.blocker.model.entity.RuleEntity;

@Dao
public interface RuleDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertOrIgnore( RuleEntity entry );

    @Update
    void update( RuleEntity entry );

    @Delete
    void delete( RuleEntity entry );

    @Query("SELECT * FROM rules WHERE type = :type ORDER BY addedAt DESC")
    LiveData<List<RuleEntity>> getAllByTypeSortByDate( int type );

    @Query("SELECT * FROM rules WHERE type = :type ORDER BY phoneNumber ASC")
    LiveData<List<RuleEntity>> getAllByTypeSortByNumber( int type );

    @Query("SELECT * FROM rules WHERE phoneNumber = :number LIMIT 1")
    RuleEntity findByNumber( String number );

    @Query("DELETE FROM rules WHERE phoneNumber = :number")
    void deleteByNumber( String number );

    @Query("SELECT COUNT(*) FROM rules WHERE phoneNumber = :number")
    int countByNumber( String number );

    @Query("SELECT COUNT(*) FROM rules WHERE type = :type")
    int countByType( int type );

    @Query("SELECT COUNT(*) FROM rules")
    int count();
}
