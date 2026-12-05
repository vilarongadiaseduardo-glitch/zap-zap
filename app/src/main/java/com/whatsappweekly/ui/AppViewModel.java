package com.whatsappweekly.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.whatsappweekly.data.Campaign;
import com.whatsappweekly.data.Contact;
import com.whatsappweekly.data.HistoryEntry;
import com.whatsappweekly.data.WhatsAppRepository;

import java.util.List;
import java.util.function.Consumer;

public class AppViewModel extends AndroidViewModel {
    private final WhatsAppRepository repository;

    public AppViewModel(@NonNull Application application) {
        super(application);
        repository = new WhatsAppRepository(application);
    }

    public LiveData<List<Contact>> getContacts() {
        return repository.getContacts();
    }

    public LiveData<Integer> getContactCount() {
        return repository.getContactCount();
    }

    public LiveData<Integer> getSelectedCount() {
        return repository.getSelectedCount();
    }

    public LiveData<List<Campaign>> getCampaigns() {
        return repository.getCampaigns();
    }

    public LiveData<Integer> getActiveCampaignCount() {
        return repository.getActiveCampaignCount();
    }

    public LiveData<List<HistoryEntry>> getHistory() {
        return repository.getHistory();
    }

    public void saveContact(Contact contact) {
        repository.saveContact(contact);
    }

    public void deleteContact(Contact contact) {
        repository.deleteContact(contact);
    }

    public void saveCampaign(Campaign campaign) {
        repository.saveCampaign(campaign);
    }

    public void deleteCampaign(Campaign campaign) {
        repository.deleteCampaign(campaign);
    }

    public void recordHistory(HistoryEntry entry) {
        repository.recordHistory(entry);
    }

    public void claimQueueForWeek(long campaignId, String yearWeek, Consumer<Boolean> callback) {
        repository.claimQueueForWeek(campaignId, yearWeek, callback);
    }
}
