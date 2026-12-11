package com.whatsappweekly.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.whatsappweekly.R;
import com.whatsappweekly.data.AppDatabase;
import com.whatsappweekly.data.Campaign;
import com.whatsappweekly.data.HistoryEntry;
import com.whatsappweekly.scheduling.CampaignWorker;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SettingsFragment extends Fragment {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        MainActivity activity = (MainActivity) requireActivity();
        final android.content.Context context = requireContext().getApplicationContext();
        MaterialButton permission = view.findViewById(R.id.request_notification_button);
        permission.setOnClickListener(v -> activity.requestNotificationPermissionIfNeeded());
        permission.setEnabled(!activity.hasNotificationPermission());

        MaterialButton trigger = view.findViewById(R.id.trigger_notification_button);
        trigger.setOnClickListener(v -> triggerCampaignNow(context));

        MaterialButton battery = view.findViewById(R.id.battery_exemption_button);
        refreshBatteryButton(battery, activity);
        battery.setOnClickListener(v -> {
            activity.requestBatteryExemption();
            battery.postDelayed(() -> refreshBatteryButton(battery, activity), 1500);
        });

        MaterialButton clear = view.findViewById(R.id.clear_history_button);
        clear.setOnClickListener(v -> executor.execute(() -> {
            AppDatabase database = AppDatabase.getInstance(context);
            database.historyDao().clear();
            ui(activity, () -> Toast.makeText(context, R.string.history_cleared, Toast.LENGTH_LONG).show());
        }));

        TextView info = view.findViewById(R.id.settings_info);
        executor.execute(() -> {
            AppDatabase database = AppDatabase.getInstance(context);
            int contacts = database.contactDao().countSync();
            int eligible = database.contactDao().countEligibleSync();
            int campaigns = database.campaignDao().countSync();
            ui(activity, () -> {
                if (!isAdded()) {
                    return;
                }
                info.setText(getString(R.string.settings_summary, contacts, eligible, campaigns));
            });
        });
    }

    private void refreshBatteryButton(MaterialButton button, MainActivity activity) {
        boolean allowed = activity.isIgnoringBatteryOptimizations();
        button.setText(allowed ? R.string.background_allowed : R.string.allow_background);
        button.setEnabled(!allowed);
    }

    private void ui(android.app.Activity activity, Runnable runnable) {
        activity.runOnUiThread(() -> {
            if (isAdded()) {
                runnable.run();
            }
        });
    }

    private void triggerCampaignNow(android.content.Context context) {
        MainActivity activity = (MainActivity) requireActivity();
        executor.execute(() -> {
            AppDatabase database = AppDatabase.getInstance(context);
            Campaign campaign = database.campaignDao().findFirstActive();
            if (campaign == null) {
                ui(activity, () -> Toast.makeText(context, R.string.no_active_campaign,
                        Toast.LENGTH_LONG).show());
                return;
            }
            int eligibleCount = database.contactDao().countEligibleSync();
            String status = eligibleCount > 0 ? "PREPARED" : "FAILED";
            String detail = eligibleCount > 0
                    ? eligibleCount + " destinatário(s) elegível(is); confirme cada envio no WhatsApp."
                    : "Não há destinatários selecionados, autorizados e desbloqueados.";
            database.historyDao().insert(new HistoryEntry(campaign.title, "", "", campaign.message,
                    status, detail, System.currentTimeMillis()));
            CampaignWorker.showNotification(context, campaign, database.contactDao().eligibleSync());
            ui(activity, () -> Toast.makeText(context, R.string.test_notification_sent,
                    Toast.LENGTH_LONG).show());
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        executor.shutdown();
    }
}
