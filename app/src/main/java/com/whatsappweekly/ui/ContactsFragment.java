package com.whatsappweekly.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.whatsappweekly.R;
import com.whatsappweekly.data.Contact;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ContactsFragment extends Fragment {
    private AppViewModel viewModel;
    private LinearLayout contactList;
    private String searchText = "";
    private List<Contact> allContacts = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_contacts, container, false);
        viewModel = new ViewModelProvider(requireActivity()).get(AppViewModel.class);
        contactList = view.findViewById(R.id.contact_list);
        EditText search = view.findViewById(R.id.contact_search);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchText = s.toString().trim().toLowerCase(Locale.ROOT);
                renderContacts();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        view.findViewById(R.id.add_contact).setOnClickListener(v -> showContactDialog(null));
        viewModel.getContacts().observe(getViewLifecycleOwner(), contacts -> {
            allContacts = contacts == null ? new ArrayList<>() : contacts;
            renderContacts();
        });
        return view;
    }

    private void renderContacts() {
        if (contactList == null) {
            return;
        }
        contactList.removeAllViews();
        int shown = 0;
        for (Contact contact : allContacts) {
            if (!contact.name.toLowerCase(Locale.ROOT).contains(searchText)
                    && !contact.phone.toLowerCase(Locale.ROOT).contains(searchText)
                    && !digitsOf(contact.phone).contains(digitsOf(searchText))) {
                continue;
            }
            shown++;
            View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_contact, contactList, false);
            ((TextView) row.findViewById(R.id.contact_item_name)).setText(contact.name);
            ((TextView) row.findViewById(R.id.contact_item_phone)).setText(contact.phone);
            String status = contact.blocked ? getString(R.string.contact_status_blocked)
                    : contact.optedIn ? getString(R.string.contact_status_authorized)
                    : getString(R.string.contact_status_no_consent);
            ((TextView) row.findViewById(R.id.contact_item_status)).setText(status);

            MaterialCheckBox selected = row.findViewById(R.id.contact_item_selected);
            selected.setChecked(contact.selected);
            selected.setOnCheckedChangeListener((button, checked) -> {
                contact.selected = checked;
                viewModel.saveContact(contact);
            });
            row.findViewById(R.id.contact_item_edit).setOnClickListener(v -> showContactDialog(contact));
            row.findViewById(R.id.contact_item_delete).setOnClickListener(v -> confirmDelete(contact));
            row.findViewById(R.id.contact_item_whatsapp).setOnClickListener(v -> openWhatsApp(contact));
            contactList.addView(row);
        }
        if (shown == 0) {
            TextView empty = new TextView(requireContext());
            empty.setText(searchText.isEmpty() ? R.string.empty_contacts : R.string.no_contacts_match);
            empty.setPadding(4, 24, 4, 24);
            contactList.addView(empty);
        }
    }

    private void showContactDialog(@Nullable Contact existing) {
        View form = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_contact, null, false);
        TextInputEditText nameInput = form.findViewById(R.id.contact_name_input);
        TextInputEditText phoneInput = form.findViewById(R.id.contact_phone_input);
        TextInputLayout nameLayout = form.findViewById(R.id.contact_name_layout);
        TextInputLayout phoneLayout = form.findViewById(R.id.contact_phone_layout);
        MaterialCheckBox optedIn = form.findViewById(R.id.contact_opt_in);
        MaterialCheckBox selected = form.findViewById(R.id.contact_selected);
        MaterialCheckBox blocked = form.findViewById(R.id.contact_blocked);

        if (existing != null) {
            nameInput.setText(existing.name);
            phoneInput.setText(existing.phone);
            optedIn.setChecked(existing.optedIn);
            selected.setChecked(existing.selected);
            blocked.setChecked(existing.blocked);
        }

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(existing == null ? R.string.add_contact : R.string.edit_contact)
                .setView(form)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(button -> {
                    String name = valueOf(nameInput).trim();
                    String phone = valueOf(phoneInput).trim();
                    String digits = phone.replaceAll("\\D", "");
                    if (name.isEmpty()) {
                        nameLayout.setError(getString(R.string.name_required));
                        return;
                    }
                    nameLayout.setError(null);
                    if (digits.length() < 8 || digits.length() > 15) {
                        phoneLayout.setError(getString(R.string.invalid_phone));
                        return;
                    }
                    phoneLayout.setError(null);
                    Contact contact = existing == null
                            ? new Contact(name, phone, optedIn.isChecked(), blocked.isChecked(), selected.isChecked())
                            : existing;
                    contact.name = name;
                    contact.phone = phone;
                    contact.optedIn = optedIn.isChecked();
                    contact.blocked = blocked.isChecked();
                    contact.selected = selected.isChecked();
                    viewModel.saveContact(contact);
                    dialog.dismiss();
                }));
        dialog.show();
    }

    private String valueOf(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString();
    }

    private static String digitsOf(String text) {
        return text == null ? "" : text.replaceAll("\\D", "");
    }

    private void confirmDelete(Contact contact) {
        new AlertDialog.Builder(requireContext())
                .setMessage(getString(R.string.delete_contact_confirmation, contact.name))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> viewModel.deleteContact(contact))
                .show();
    }

    private void openWhatsApp(Contact contact) {
        if (!contact.optedIn || contact.blocked) {
            Toast.makeText(requireContext(), R.string.whatsapp_requires_consent, Toast.LENGTH_LONG).show();
            return;
        }
        String digits = contact.phone.replaceAll("\\D", "");
        Uri uri = new Uri.Builder()
                .scheme("https")
                .authority("wa.me")
                .appendPath(digits)
                .appendQueryParameter("text", getString(R.string.whatsapp_greeting, contact.name))
                .build();
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(requireContext(), R.string.whatsapp_unavailable, Toast.LENGTH_LONG).show();
        }
    }
}
