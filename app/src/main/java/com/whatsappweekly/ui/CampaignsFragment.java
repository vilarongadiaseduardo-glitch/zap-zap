package com.whatsappweekly.ui;

import android.app.TimePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.whatsappweekly.R;
import com.whatsappweekly.data.Campaign;
import com.whatsappweekly.data.CampaignFormatting;
import com.whatsappweekly.data.Contact;
import com.whatsappweekly.data.HistoryEntry;

import java.util.Calendar;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;
import java.time.temporal.WeekFields;

public class CampaignsFragment extends Fragment {
    private static final String[] DAYS = {
            "Domingo", "Segunda-feira", "Terça-feira", "Quarta-feira",
            "Quinta-feira", "Sexta-feira", "Sábado"
    };

    private AppViewModel viewModel;
    private LinearLayout campaignList;
    private List<Contact> contacts = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_campaigns, container, false);
        viewModel = new ViewModelProvider(requireActivity()).get(AppViewModel.class);
        campaignList = view.findViewById(R.id.campaign_list);
        view.findViewById(R.id.add_campaign).setOnClickListener(v -> showCampaignDialog(null));
        viewModel.getCampaigns().observe(getViewLifecycleOwner(), this::renderCampaigns);
        viewModel.getContacts().observe(getViewLifecycleOwner(), value ->
                contacts = value == null ? new ArrayList<>() : value);
        return view;
    }

    private void renderCampaigns(List<Campaign> campaigns) {
        campaignList.removeAllViews();
        if (campaigns == null || campaigns.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText(R.string.empty_campaigns);
            empty.setPadding(4, 24, 4, 24);
            campaignList.addView(empty);
            return;
        }

        for (Campaign campaign : campaigns) {
            View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_campaign, campaignList, false);
            ((TextView) row.findViewById(R.id.campaign_item_title)).setText(campaign.title);
            ((TextView) row.findViewById(R.id.campaign_item_schedule))
                    .setText(getString(R.string.campaign_schedule_format, CampaignFormatting.schedule(campaign)));
            ((TextView) row.findViewById(R.id.campaign_item_message)).setText(campaign.message);

            MaterialCheckBox active = row.findViewById(R.id.campaign_item_active);
            active.setChecked(campaign.active);
            active.setOnCheckedChangeListener((button, checked) -> {
                campaign.active = checked;
                viewModel.saveCampaign(campaign);
            });
            row.findViewById(R.id.campaign_item_edit).setOnClickListener(v -> showCampaignDialog(campaign));
            row.findViewById(R.id.campaign_item_delete).setOnClickListener(v -> confirmDelete(campaign));
            row.findViewById(R.id.campaign_item_start).setOnClickListener(v -> startQueue(campaign));
            campaignList.addView(row);
        }
    }

    private void startQueue(Campaign campaign) {
        List<Contact> recipients = new ArrayList<>();
        for (Contact contact : contacts) {
            if (contact.selected && contact.optedIn && !contact.blocked) {
                recipients.add(contact);
            }
        }
        if (recipients.isEmpty()) {
            Toast.makeText(requireContext(), R.string.no_eligible_recipients, Toast.LENGTH_LONG).show();
            return;
        }
        LocalDate today = LocalDate.now();
        WeekFields weekFields = WeekFields.ISO;
        String yearWeek = today.get(weekFields.weekBasedYear()) + "-"
                + today.get(weekFields.weekOfWeekBasedYear());
        viewModel.claimQueueForWeek(campaign.id, yearWeek, claimed -> {
            if (!isAdded() || getActivity() == null) {
                return;
            }
            requireActivity().runOnUiThread(() -> {
                if (!isAdded() || getActivity() == null) {
                    return;
                }
                if (claimed) {
                    showQueueStep(campaign, recipients, 0);
                } else {
                    new AlertDialog.Builder(requireContext())
                            .setMessage(R.string.queue_already_started)
                            .setNegativeButton(R.string.cancel, null)
                            .setPositiveButton(R.string.queue_start_again, (dialog, which) ->
                                    showQueueStep(campaign, recipients, 0))
                            .show();
                }
            });
        });
    }

    private void showQueueStep(Campaign campaign, List<Contact> recipients, int index) {
        if (index >= recipients.size()) {
            Toast.makeText(requireContext(), R.string.queue_complete, Toast.LENGTH_LONG).show();
            return;
        }
        Contact contact = recipients.get(index);
        String message = campaign.message.replace("{nome}", contact.name);
        String details = getString(R.string.queue_recipient_format, index + 1, recipients.size(),
                contact.name, contact.phone, message);
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(R.string.review_before_sending)
                .setMessage(details)
                .setNegativeButton(R.string.skip, null)
                .setNeutralButton(R.string.confirm_sent, null)
                .setPositiveButton(R.string.open_whatsapp, null)
                .create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button -> {
                openCampaignMessage(contact, message);
            });
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(button -> {
                viewModel.recordHistory(new HistoryEntry(campaign.title, contact.name, contact.phone, message,
                        "USER_CONFIRMED", getString(R.string.manual_confirmation_detail),
                        System.currentTimeMillis()));
                dialog.dismiss();
                showQueueStep(campaign, recipients, index + 1);
            });
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(button -> {
                viewModel.recordHistory(new HistoryEntry(campaign.title, contact.name, contact.phone, message,
                        "SKIPPED", getString(R.string.skipped_detail), System.currentTimeMillis()));
                dialog.dismiss();
                showQueueStep(campaign, recipients, index + 1);
            });
        });
        dialog.show();
    }

    public static void openWhatsAppChat(android.content.Context context, String phone, String message) {
        String digits = phone == null ? "" : phone.replaceAll("\\D", "");
        if (digits.isEmpty()) {
            return;
        }
        // whatsapp://send abre o app diretamente (o formato https://wa.me pode cair no seletor)
        Uri uri = new Uri.Builder()
                .scheme("whatsapp")
                .authority("send")
                .appendQueryParameter("phone", digits)
                .appendQueryParameter("text", message)
                .build();
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException exception) {
            // sem WhatsApp instalado: tenta o link web como alternativa
            Uri web = new Uri.Builder()
                    .scheme("https")
                    .authority("wa.me")
                    .appendPath(digits)
                    .appendQueryParameter("text", message)
                    .build();
            try {
                context.startActivity(new Intent(Intent.ACTION_VIEW, web).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (ActivityNotFoundException ignored) {
                Toast.makeText(context, R.string.whatsapp_unavailable, Toast.LENGTH_LONG).show();
            }
        }
    }

    private void openCampaignMessage(Contact contact, String message) {
        openWhatsAppChat(requireContext(), contact.phone, message);
    }

    private void showCampaignDialog(@Nullable Campaign existing) {
        View form = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_campaign, null, false);
        TextInputEditText titleInput = form.findViewById(R.id.campaign_title_input);
        TextInputEditText messageInput = form.findViewById(R.id.campaign_message_input);
        TextInputLayout titleLayout = form.findViewById(R.id.campaign_title_layout);
        TextInputLayout messageLayout = form.findViewById(R.id.campaign_message_layout);
        Spinner dayInput = form.findViewById(R.id.campaign_day_input);
        MaterialButton timeInput = form.findViewById(R.id.campaign_time_input);
        MaterialCheckBox activeInput = form.findViewById(R.id.campaign_active_input);
        MaterialButton templateInput = form.findViewById(R.id.campaign_template_input);
        templateInput.setOnClickListener(v -> {
            if (messageInput.getText() == null || messageInput.getText().toString().trim().isEmpty()) {
                messageInput.setText(R.string.campaign_template_example);
            }
            messageInput.setSelection(messageInput.getText() == null ? 0 : messageInput.getText().length());
        });
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, DAYS);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        dayInput.setAdapter(adapter);

        int dayOfWeek = Calendar.MONDAY;
        int hour = 9;
        int minute = 0;
        if (existing != null) {
            titleInput.setText(existing.title);
            messageInput.setText(existing.message);
            dayOfWeek = existing.dayOfWeek;
            hour = existing.hour;
            minute = existing.minute;
            activeInput.setChecked(existing.active);
        }
        final Campaign original = existing;
        dayInput.setSelection(dayOfWeek - Calendar.SUNDAY);
        int[] selectedTime = {hour, minute};
        updateTimeLabel(timeInput, selectedTime[0], selectedTime[1]);
        timeInput.setOnClickListener(v -> new TimePickerDialog(requireContext(),
                (picker, selectedHour, selectedMinute) -> {
                    selectedTime[0] = selectedHour;
                    selectedTime[1] = selectedMinute;
                    updateTimeLabel(timeInput, selectedHour, selectedMinute);
                }, selectedTime[0], selectedTime[1],
                android.text.format.DateFormat.is24HourFormat(requireContext())).show());

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(existing == null ? R.string.create_campaign : R.string.edit_campaign)
                .setView(form)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(button -> {
                    String title = valueOf(titleInput).trim();
                    String message = valueOf(messageInput).trim();
                    if (title.isEmpty()) {
                        titleLayout.setError(getString(R.string.campaign_name_required));
                        return;
                    }
                    titleLayout.setError(null);
                    if (message.isEmpty()) {
                        messageLayout.setError(getString(R.string.campaign_message_required));
                        return;
                    }
                    messageLayout.setError(null);
                    int selectedDay = Calendar.SUNDAY + dayInput.getSelectedItemPosition();
                    Campaign campaign = original == null
                            ? new Campaign(title, message, selectedDay, selectedTime[0], selectedTime[1],
                            activeInput.isChecked())
                            : new Campaign(original.title, original.message, original.dayOfWeek,
                            original.hour, original.minute, original.active);
                    campaign.id = original == null ? 0 : original.id;
                    campaign.lastQueueYearWeek = original == null ? null : original.lastQueueYearWeek;
                    campaign.title = title;
                    campaign.message = message;
                    campaign.dayOfWeek = selectedDay;
                    campaign.hour = selectedTime[0];
                    campaign.minute = selectedTime[1];
                    campaign.active = activeInput.isChecked();
                    viewModel.saveCampaign(campaign);
                    if (campaign.active && getActivity() instanceof MainActivity) {
                        ((MainActivity) getActivity()).requestNotificationPermissionIfNeeded();
                    }
                    dialog.dismiss();
                }));
        dialog.show();
    }

    private String valueOf(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString();
    }

    private void updateTimeLabel(MaterialButton button, int hour, int minute) {
        button.setText(getString(R.string.selected_time_format, hour, minute));
    }

    private void confirmDelete(Campaign campaign) {
        new AlertDialog.Builder(requireContext())
                .setMessage(getString(R.string.delete_campaign_confirmation, campaign.title))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> viewModel.deleteCampaign(campaign))
                .show();
    }
}
