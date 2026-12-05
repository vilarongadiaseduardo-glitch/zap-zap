package com.whatsappweekly.scheduling;

import android.content.Context;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.whatsappweekly.data.Campaign;

import java.util.Calendar;
import java.util.concurrent.TimeUnit;

public class CampaignScheduler {
    private final WorkManager workManager;

    public CampaignScheduler(Context context) {
        workManager = WorkManager.getInstance(context.getApplicationContext());
    }

    public void schedule(Campaign campaign) {
        if (!campaign.active) {
            cancel(campaign.id);
            return;
        }

        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                CampaignWorker.class, 7, TimeUnit.DAYS)
                .setInitialDelay(delayUntilNextRun(campaign), TimeUnit.MILLISECONDS)
                .setInputData(CampaignWorker.inputData(campaign.id))
                .addTag(workName(campaign.id))
                .build();

        workManager.enqueueUniquePeriodicWork(workName(campaign.id),
                ExistingPeriodicWorkPolicy.UPDATE, request);
    }

    public void cancel(long campaignId) {
        workManager.cancelUniqueWork(workName(campaignId));
    }

    private long delayUntilNextRun(Campaign campaign) {
        Calendar now = Calendar.getInstance();
        Calendar next = (Calendar) now.clone();
        next.set(Calendar.DAY_OF_WEEK, campaign.dayOfWeek);
        next.set(Calendar.HOUR_OF_DAY, campaign.hour);
        next.set(Calendar.MINUTE, campaign.minute);
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        if (!next.after(now)) {
            next.add(Calendar.DAY_OF_YEAR, 7);
        }
        return next.getTimeInMillis() - now.getTimeInMillis();
    }

    private String workName(long campaignId) {
        return "weekly_campaign_" + campaignId;
    }
}
