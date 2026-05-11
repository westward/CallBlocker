package ua.cv.westward.blocker.persistence.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import ua.cv.westward.blocker.model.entity.BlacklistEntity;

@Dao
public interface BlacklistDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertOrIgnore( BlacklistEntity entry );

    @Update
    void update( BlacklistEntity entry );

    @Delete
    void delete( BlacklistEntity entry );

    @Query("SELECT * FROM blacklist ORDER BY addedAt DESC")
    LiveData<List<BlacklistEntity>> getAll();

    @Query("SELECT * FROM blacklist WHERE phoneNumber = :number LIMIT 1")
    BlacklistEntity findByNumber( String number );

    @Query("DELETE FROM blacklist WHERE phoneNumber = :number")
    void deleteByNumber( String number );

    @Query("SELECT COUNT(*) FROM blacklist WHERE phoneNumber = :number")
    int countByNumber( String number );

    @Query("SELECT COUNT(*) FROM blacklist")
    int count();
}
