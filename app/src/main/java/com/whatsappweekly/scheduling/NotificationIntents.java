package com.whatsappweekly.scheduling;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import com.whatsappweekly.ui.MainActivity;

/** Intents de navegação usadas na notificação e no recebedor de "Enviar agora". */
public final class NotificationIntents {
    private static final String SCHEME = "whatsappweekly";

    private NotificationIntents() {
    }

    public static Intent openQueue(long campaignId) {
        return new Intent(Intent.ACTION_VIEW, Uri.parse(SCHEME + "://queue/" + campaignId));
    }

    public static PendingIntent openQueuePendingIntent(Context context, long campaignId) {
        Intent intent = new Intent(context, MainActivity.class)
                .setAction(Intent.ACTION_VIEW)
                .setData(Uri.parse(SCHEME + "://queue/" + campaignId))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(context, (int) campaignId + 1000, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static PendingIntent openChatPendingIntent(Context context, String phone, String message,
                                                      long requestId) {
        Intent intent = new Intent(context, OpenChatReceiver.class)
                .setAction("com.whatsappweekly.OPEN_CHAT")
                .putExtra(OpenChatReceiver.EXTRA_PHONE, phone)
                .putExtra(OpenChatReceiver.EXTRA_MESSAGE, message);
        return PendingIntent.getBroadcast(context, (int) requestId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
