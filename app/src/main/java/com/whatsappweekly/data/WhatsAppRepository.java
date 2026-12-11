package com.whatsappweekly.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.whatsappweekly.scheduling.CampaignScheduler;

import java.util.List;
import java.util.function.Consumer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WhatsAppRepository {
    private final ContactDao contactDao;
    private final CampaignDao campaignDao;
    private final HistoryDao historyDao;
    private final CampaignScheduler campaignScheduler;
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    private final LiveData<List<Contact>> contacts;
    private final LiveData<Integer> contactCount;
    private final LiveData<Integer> selectedCount;
    private final LiveData<Integer> eligibleCount;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final LiveData<List<Campaign>> campaigns;
    private final LiveData<Integer> activeCampaignCount;
    private final LiveData<List<HistoryEntry>> history;

    public WhatsAppRepository(Context context) {
        AppDatabase database = AppDatabase.getInstance(context);
        contactDao = database.contactDao();
        campaignDao = database.campaignDao();
        historyDao = database.historyDao();
        campaignScheduler = new CampaignScheduler(context);
        contacts = contactDao.observeAll();
        contactCount = contactDao.observeCount();
        selectedCount = contactDao.observeSelectedCount();
        eligibleCount = contactDao.observeEligibleCount();
        campaigns = campaignDao.observeAll();
        activeCampaignCount = campaignDao.observeActiveCount();
        history = historyDao.observeRecent();
    }

    public LiveData<List<Contact>> getContacts() {
        return contacts;
    }

    public LiveData<Integer> getContactCount() {
        return contactCount;
    }

    public LiveData<Integer> getEligibleCount() {
        return eligibleCount;
    }

    public LiveData<Integer> getSelectedCount() {
        return selectedCount;
    }

    public LiveData<List<Campaign>> getCampaigns() {
        return campaigns;
    }

    public LiveData<Integer> getActiveCampaignCount() {
        return activeCampaignCount;
    }

    public LiveData<List<HistoryEntry>> getHistory() {
        return history;
    }

    public void saveContact(Contact contact) {
        databaseExecutor.execute(() -> {
            if (contact.id == 0) {
                contactDao.insert(contact);
            } else {
                contactDao.update(contact);
            }
        });
    }

    public void deleteContact(Contact contact) {
        databaseExecutor.execute(() -> contactDao.delete(contact));
    }

    public void saveCampaign(Campaign campaign) {
        databaseExecutor.execute(() -> {
            if (campaign.id == 0) {
                campaign.id = campaignDao.insert(campaign);
            } else {
                campaignDao.update(campaign);
            }
            campaignScheduler.schedule(campaign);
        });
    }

    public void deleteCampaign(Campaign campaign) {
        databaseExecutor.execute(() -> {
            campaignDao.delete(campaign);
            campaignScheduler.cancel(campaign.id);
        });
    }

    public void recordHistory(HistoryEntry entry) {
        databaseExecutor.execute(() -> historyDao.insert(entry));
    }

    public void claimQueueForWeek(long campaignId, String yearWeek, Consumer<Boolean> callback) {
        databaseExecutor.execute(() -> {
            boolean claimed = campaignDao.claimQueueForWeek(campaignId, yearWeek) == 1;
            mainHandler.post(() -> callback.accept(claimed));
        });
    }
}
