package com.whatsappweekly.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "campaigns")
public class Campaign {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String title;
    public String message;
    public int dayOfWeek;
    public int hour;
    public int minute;
    public boolean active;
    public String lastQueueYearWeek;

    public Campaign(String title, String message, int dayOfWeek, int hour, int minute, boolean active) {
        this.title = title;
        this.message = message;
        this.dayOfWeek = dayOfWeek;
        this.hour = hour;
        this.minute = minute;
        this.active = active;
    }
}
