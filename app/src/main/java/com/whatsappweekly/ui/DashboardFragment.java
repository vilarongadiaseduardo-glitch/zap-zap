package com.whatsappweekly.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.whatsappweekly.R;
import com.whatsappweekly.data.Campaign;
import com.whatsappweekly.data.CampaignFormatting;
import com.whatsappweekly.data.HistoryEntry;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;

public class DashboardFragment extends Fragment {
    private AppViewModel viewModel;
    private TextView nextCampaign;
    private LinearLayout recentActivities;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_dashboard, container, false);
        viewModel = new ViewModelProvider(requireActivity()).get(AppViewModel.class);
        nextCampaign = view.findViewById(R.id.next_campaign);
        recentActivities = view.findViewById(R.id.recent_activities);

        viewModel.getContactCount().observe(getViewLifecycleOwner(), count ->
                setCount(view, R.id.contact_count, count));
        viewModel.getSelectedCount().observe(getViewLifecycleOwner(), count ->
                setCount(view, R.id.selected_count, count));
        viewModel.getActiveCampaignCount().observe(getViewLifecycleOwner(), count ->
                setCount(view, R.id.active_campaign_count, count));
        viewModel.getCampaigns().observe(getViewLifecycleOwner(), this::showNextCampaign);
        viewModel.getHistory().observe(getViewLifecycleOwner(), this::showRecentActivity);

        view.findViewById(R.id.open_contacts).setOnClickListener(v -> selectNavigation(R.id.nav_contacts));
        view.findViewById(R.id.open_campaigns).setOnClickListener(v -> selectNavigation(R.id.nav_campaigns));
        return view;
    }

    private void setCount(View root, int viewId, Integer count) {
        ((TextView) root.findViewById(viewId)).setText(String.valueOf(count == null ? 0 : count));
    }

    private void showNextCampaign(List<Campaign> campaigns) {
        Campaign next = null;
        if (campaigns != null) {
            for (Campaign campaign : campaigns) {
                if (campaign.active && (next == null
                        || CampaignFormatting.nextRunAt(campaign) < CampaignFormatting.nextRunAt(next))) {
                    next = campaign;
                }
            }
        }
        if (next == null) {
            nextCampaign.setText(R.string.no_next_campaign);
        } else {
            String nextDate = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                    .format(new Date(CampaignFormatting.nextRunAt(next)));
            nextCampaign.setText(getString(R.string.next_campaign_format,
                    next.title, nextDate));
        }
    }

    private void showRecentActivity(List<HistoryEntry> entries) {
        recentActivities.removeAllViews();
        if (entries == null || entries.isEmpty()) {
            addActivityText(getString(R.string.empty_recent_activity));
            return;
        }
        int count = Math.min(entries.size(), 3);
        for (int i = 0; i < count; i++) {
            HistoryEntry entry = entries.get(i);
            addActivityText(entry.campaignName + " · " + getStatusLabel(entry.status) + " · "
                    + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                    .format(entry.createdAt));
        }
    }

    private void addActivityText(String text) {
        TextView item = new TextView(requireContext());
        item.setText(text);
        item.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium);
        item.setPadding(0, 8, 0, 8);
        recentActivities.addView(item);
    }

    private String getStatusLabel(String status) {
        if ("PREPARED".equals(status)) {
            return getString(R.string.status_prepared);
        }
        if ("FAILED".equals(status)) {
            return getString(R.string.status_failed);
        }
        if ("USER_CONFIRMED".equals(status)) {
            return getString(R.string.status_user_confirmed);
        }
        if ("SKIPPED".equals(status)) {
            return getString(R.string.status_skipped);
        }
        return status;
    }

    private void selectNavigation(int itemId) {
        BottomNavigationView bottomNavigation = requireActivity().findViewById(R.id.bottom_navigation);
        if (bottomNavigation == null) {
            return;
        }
        bottomNavigation.setSelectedItemId(itemId);
    }
}
