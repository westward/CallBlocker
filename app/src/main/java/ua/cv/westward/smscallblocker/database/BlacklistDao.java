package ua.cv.westward.smscallblocker.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import ua.cv.westward.smscallblocker.model.BlacklistEntry;

@Dao
public interface BlacklistDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(BlacklistEntry entry);

    @Update
    void update(BlacklistEntry entry);

    @Delete
    void delete(BlacklistEntry entry);

    @Query("SELECT * FROM blacklist ORDER BY addedAt DESC")
    LiveData<List<BlacklistEntry>> getAll();

    @Query("SELECT * FROM blacklist WHERE phoneNumber = :number LIMIT 1")
    BlacklistEntry findByNumber(String number);

    @Query("DELETE FROM blacklist WHERE phoneNumber = :number")
    void deleteByNumber(String number);

    @Query("SELECT COUNT(*) FROM blacklist WHERE phoneNumber = :number")
    int countByNumber(String number);
}
