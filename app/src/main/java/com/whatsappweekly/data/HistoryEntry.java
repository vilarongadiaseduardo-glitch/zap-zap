package com.whatsappweekly.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "history")
public class HistoryEntry {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String campaignName;
    public String recipientName;
    public String phone;
    public String message;
    public String status;
    public String detail;
    public long createdAt;

    public HistoryEntry(String campaignName, String recipientName, String phone, String message,
                        String status, String detail, long createdAt) {
        this.campaignName = campaignName;
        this.recipientName = recipientName;
        this.phone = phone;
        this.message = message;
        this.status = status;
        this.detail = detail;
        this.createdAt = createdAt;
    }
}
