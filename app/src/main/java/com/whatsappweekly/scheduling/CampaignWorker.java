package com.whatsappweekly.scheduling;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.whatsappweekly.R;
import com.whatsappweekly.data.AppDatabase;
import com.whatsappweekly.data.Campaign;
import com.whatsappweekly.data.Contact;
import com.whatsappweekly.data.HistoryEntry;
import com.whatsappweekly.data.WhatsAppLinks;
import com.whatsappweekly.ui.MainActivity;

import java.util.List;

public class CampaignWorker extends androidx.work.Worker {
    private static final String CHANNEL_ID = "weekly_campaigns";
    private static final String KEY_CAMPAIGN_ID = "campaign_id";

    public CampaignWorker(Context context, androidx.work.WorkerParameters workerParams) {
        super(context, workerParams);
    }

    public static androidx.work.Data inputData(long campaignId) {
        return new androidx.work.Data.Builder().putLong(KEY_CAMPAIGN_ID, campaignId).build();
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

        List<Contact> recipients = database.contactDao().eligibleSync();
        int eligibleCount = recipients.size();
        String status = eligibleCount > 0 ? "PREPARED" : "FAILED";
        String detail = eligibleCount > 0
                ? eligibleCount + " destinatário(s) elegível(is); confirme cada envio no WhatsApp."
                : "Não há destinatários selecionados, autorizados e desbloqueados.";
        database.historyDao().insert(new HistoryEntry(campaign.title, "", "", campaign.message,
                status, detail, System.currentTimeMillis()));

        showNotification(getApplicationContext(), campaign, recipients);
        return Result.success();
    }

    public static void showNotification(Context context, Campaign campaign, List<Contact> recipients) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(new NotificationChannel(CHANNEL_ID,
                    context.getString(R.string.notification_channel_name), NotificationManager.IMPORTANCE_HIGH));
        }

        int count = recipients.size();
        String text = count > 0
                ? context.getString(R.string.notification_body_format, count)
                : context.getString(R.string.notification_no_recipients);
        NotificationCompat.Builder notification = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_campaign)
                .setContentTitle(campaign.title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(NotificationIntents.openQueuePendingIntent(context, campaign.id))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER);

        // Um botão por destinatário: abre a conversa com a mensagem já escrita.
        int limit = Math.min(count, 3);
        for (int i = 0; i < limit; i++) {
            Contact contact = recipients.get(i);
            String message = campaign.message.replace("{nome}", contact.name);
            notification.addAction(R.drawable.ic_open_chat, contact.name,
                    NotificationIntents.openChatPendingIntent(context, contact.phone, message,
                            campaign.id * 10 + i));
        }
        if (count > limit) {
            notification.addAction(R.drawable.ic_open_chat, context.getString(R.string.notification_open_queue),
                    NotificationIntents.openQueuePendingIntent(context, campaign.id));
        } else if (count > 0) {
            notification.addAction(R.drawable.ic_open_chat, context.getString(R.string.notification_open_app),
                    NotificationIntents.openQueuePendingIntent(context, campaign.id));
        }

        manager.notify((int) campaign.id, notification.build());
    }
}
