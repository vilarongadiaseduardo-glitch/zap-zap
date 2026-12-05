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

import com.whatsappweekly.R;
import com.whatsappweekly.data.HistoryEntry;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;

public class HistoryFragment extends Fragment {
    private LinearLayout historyList;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_history, container, false);
        historyList = view.findViewById(R.id.history_list);
        AppViewModel viewModel = new ViewModelProvider(requireActivity()).get(AppViewModel.class);
        viewModel.getHistory().observe(getViewLifecycleOwner(), this::renderHistory);
        return view;
    }

    private void renderHistory(List<HistoryEntry> entries) {
        historyList.removeAllViews();
        if (entries == null || entries.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText(R.string.empty_history);
            empty.setPadding(4, 24, 4, 24);
            historyList.addView(empty);
            return;
        }

        for (HistoryEntry entry : entries) {
            View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_history, historyList, false);
            ((TextView) row.findViewById(R.id.history_item_title)).setText(entry.campaignName);
            ((TextView) row.findViewById(R.id.history_item_status)).setText(statusLabel(entry.status));
            if ("USER_CONFIRMED".equals(entry.status)) {
                ((TextView) row.findViewById(R.id.history_item_status))
                        .setText(R.string.status_user_confirmed);
            } else if ("SKIPPED".equals(entry.status)) {
                ((TextView) row.findViewById(R.id.history_item_status)).setText(R.string.status_skipped);
            }
            ((TextView) row.findViewById(R.id.history_item_detail)).setText(entry.detail);
            ((TextView) row.findViewById(R.id.history_item_message))
                    .setText(getString(R.string.history_message_format, entry.message));
            ((TextView) row.findViewById(R.id.history_item_date)).setText(
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                            .format(new Date(entry.createdAt)));
            historyList.addView(row);
        }
    }

    private int statusLabel(String status) {
        if ("PREPARED".equals(status)) {
            return R.string.status_prepared;
        }
        return R.string.status_failed;
    }
}
