package com.whatsappweekly.scheduling;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.whatsappweekly.R;
import com.whatsappweekly.data.AppDatabase;
import com.whatsappweekly.data.Campaign;
import com.whatsappweekly.data.HistoryEntry;
import com.whatsappweekly.ui.MainActivity;

public class CampaignWorker extends Worker {
    private static final String CHANNEL_ID = "weekly_campaigns";
    private static final String KEY_CAMPAIGN_ID = "campaign_id";

    public CampaignWorker(Context context, WorkerParameters workerParams) {
        super(context, workerParams);
    }

    public static Data inputData(long campaignId) {
        return new Data.Builder().putLong(KEY_CAMPAIGN_ID, campaignId).build();
    }

    @Override
    public Result doWork() {
        long campaignId = getInputData().getLong(KEY_CAMPAIGN_ID, -1);
        if (campaignId <= 0) {
            return Result.failure();
        }

        AppDatabase database = AppDatabase.getInstance(getApplicationContext());
        Campaign campaign = database.campaignDao().findById(campaignId);
        if (campaign == null || !campaign.active) {
            return Result.success();
        }

        int eligibleCount = database.contactDao().countEligibleSync();
        String status = eligibleCount > 0 ? "PREPARED" : "FAILED";
        String detail = eligibleCount > 0
                ? eligibleCount + " destinatário(s) elegível(is); confirme cada envio no WhatsApp."
                : "Não há destinatários selecionados, autorizados e desbloqueados.";
        database.historyDao().insert(new HistoryEntry(campaign.title, "", "", campaign.message,
                status, detail, System.currentTimeMillis()));

        showNotification(campaign, eligibleCount);
        return Result.success();
    }

    private void showNotification(Campaign campaign, int eligibleCount) {
        Context context = getApplicationContext();
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(new NotificationChannel(CHANNEL_ID,
                    context.getString(R.string.notification_channel_name), NotificationManager.IMPORTANCE_DEFAULT));
        }

        Intent intent = new Intent(context, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, (int) campaign.id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String text = eligibleCount > 0
                ? eligibleCount + " contato(s) selecionado(s). Abra o app para revisar e enviar manualmente."
                : "Selecione contatos autorizados para preparar esta campanha.";
        NotificationCompat.Builder notification = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_campaign)
                .setContentTitle(campaign.title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);
        manager.notify((int) campaign.id, notification.build());
    }
}
