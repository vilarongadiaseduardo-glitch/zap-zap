package com.whatsappweekly.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface CampaignDao {
    @Query("SELECT * FROM campaigns ORDER BY title COLLATE NOCASE")
    LiveData<List<Campaign>> observeAll();

    @Query("SELECT COUNT(*) FROM campaigns WHERE active = 1")
    LiveData<Integer> observeActiveCount();

    @Query("SELECT * FROM campaigns WHERE id = :id LIMIT 1")
    Campaign findById(long id);

    @Query("SELECT * FROM campaigns WHERE active = 1 ORDER BY id LIMIT 1")
    Campaign findFirstActive();

    @Query("SELECT COUNT(*) FROM campaigns")
    int countSync();

    @Query("UPDATE campaigns SET lastQueueYearWeek = :yearWeek WHERE id = :id AND "
            + "(lastQueueYearWeek IS NULL OR lastQueueYearWeek != :yearWeek)")
    int claimQueueForWeek(long id, String yearWeek);

    @Insert
    long insert(Campaign campaign);

    @Update
    void update(Campaign campaign);

    @Delete
    void delete(Campaign campaign);
}
