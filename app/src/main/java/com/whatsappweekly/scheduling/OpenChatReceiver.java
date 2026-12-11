package com.whatsappweekly.scheduling;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.whatsappweekly.data.WhatsAppLinks;

/**
 * Disparado pelos botões da notificação de campanha: abre a conversa do WhatsApp
 * com a mensagem já escrita. O envio continua sendo um toque seu.
 */
public class OpenChatReceiver extends BroadcastReceiver {
    public static final String EXTRA_PHONE = "phone";
    public static final String EXTRA_MESSAGE = "message";

    @Override
    public void onReceive(Context context, Intent intent) {
        String phone = intent.getStringExtra(EXTRA_PHONE);
        String message = intent.getStringExtra(EXTRA_MESSAGE);
        if (phone == null || phone.isEmpty()) {
            return;
        }
        WhatsAppLinks.openChat(context, phone, message == null ? "" : message);
    }
}
