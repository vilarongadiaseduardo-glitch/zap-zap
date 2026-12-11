package com.whatsappweekly.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface ContactDao {
    @Query("SELECT * FROM contacts ORDER BY name COLLATE NOCASE")
    LiveData<List<Contact>> observeAll();

    @Query("SELECT COUNT(*) FROM contacts")
    LiveData<Integer> observeCount();

    @Query("SELECT COUNT(*) FROM contacts WHERE selected = 1")
    LiveData<Integer> observeSelectedCount();

    @Query("SELECT COUNT(*) FROM contacts WHERE selected = 1 AND optedIn = 1 AND blocked = 0")
    LiveData<Integer> observeEligibleCount();

    @Query("SELECT COUNT(*) FROM contacts WHERE selected = 1 AND optedIn = 1 AND blocked = 0")
    int countEligibleSync();

    @Query("SELECT COUNT(*) FROM contacts")
    int countSync();

    @Query("SELECT * FROM contacts WHERE selected = 1 AND optedIn = 1 AND blocked = 0 "
            + "ORDER BY name COLLATE NOCASE")
    java.util.List<Contact> eligibleSync();

    @Insert
    long insert(Contact contact);

    @Update
    void update(Contact contact);

    @Delete
    void delete(Contact contact);
}
