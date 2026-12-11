package com.whatsappweekly.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY createdAt DESC LIMIT 50")
    LiveData<List<HistoryEntry>> observeRecent();

    @Insert
    void insert(HistoryEntry entry);

    @Query("DELETE FROM history")
    void clear();
}
