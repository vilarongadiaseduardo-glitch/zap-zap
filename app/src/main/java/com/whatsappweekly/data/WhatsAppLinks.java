package com.whatsappweekly.data;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import com.whatsappweekly.R;

/**
 * Ponto único de abertura do WhatsApp. O link whatsapp://send abre o app direto;
 * se não houver WhatsApp instalado, cai para o link web wa.me.
 */
public final class WhatsAppLinks {
    private WhatsAppLinks() {
    }

    public static String digits(String phone) {
        return phone == null ? "" : phone.replaceAll("\\D", "");
    }

    public static Intent chatIntent(String phone, String message) {
        Uri uri = new Uri.Builder()
                .scheme("whatsapp")
                .authority("send")
                .appendQueryParameter("phone", digits(phone))
                .appendQueryParameter("text", message)
                .build();
        return new Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }

    public static void openChat(Context context, String phone, String message) {
        String digits = digits(phone);
        if (digits.isEmpty()) {
            return;
        }
        try {
            context.startActivity(chatIntent(phone, message));
        } catch (ActivityNotFoundException exception) {
            Uri web = new Uri.Builder()
                    .scheme("https")
                    .authority("wa.me")
                    .appendPath(digits)
                    .appendQueryParameter("text", message)
                    .build();
            try {
                context.startActivity(new Intent(Intent.ACTION_VIEW, web)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (ActivityNotFoundException ignored) {
                Toast.makeText(context, R.string.whatsapp_unavailable, Toast.LENGTH_LONG).show();
            }
        }
    }
}
