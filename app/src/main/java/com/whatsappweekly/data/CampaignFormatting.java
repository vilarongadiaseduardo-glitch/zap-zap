package com.whatsappweekly.data;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class CampaignFormatting {
    private static final String[] DAYS = {
            "Domingo", "Segunda-feira", "Terça-feira", "Quarta-feira",
            "Quinta-feira", "Sexta-feira", "Sábado"
    };

    private CampaignFormatting() {
    }

    public static String schedule(Campaign campaign) {
        return DAYS[campaign.dayOfWeek - Calendar.SUNDAY] + " às "
                + String.format(Locale.getDefault(), "%02d:%02d", campaign.hour, campaign.minute);
    }

    public static String nextRun(Campaign campaign) {
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(new Date(nextRunAt(campaign)));
    }

    public static long nextRunAt(Campaign campaign) {
        Calendar next = Calendar.getInstance();
        next.set(Calendar.DAY_OF_WEEK, campaign.dayOfWeek);
        next.set(Calendar.HOUR_OF_DAY, campaign.hour);
        next.set(Calendar.MINUTE, campaign.minute);
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        if (!next.after(Calendar.getInstance())) {
            next.add(Calendar.DAY_OF_YEAR, 7);
        }
        return next.getTimeInMillis();
    }
}
