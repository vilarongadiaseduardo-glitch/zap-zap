package com.whatsappweekly.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "contacts")
public class Contact {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String name;
    public String phone;
    public boolean optedIn;
    public boolean blocked;
    public boolean selected;

    public Contact(String name, String phone, boolean optedIn, boolean blocked, boolean selected) {
        this.name = name;
        this.phone = phone;
        this.optedIn = optedIn;
        this.blocked = blocked;
        this.selected = selected;
    }
}
