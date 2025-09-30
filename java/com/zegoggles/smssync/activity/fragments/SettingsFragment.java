package com.zegoggles.smssync.activity.fragments;

import android.os.Bundle;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import com.zegoggles.smssync.App;
import com.zegoggles.smssync.R;
import com.zegoggles.smssync.activity.events.AutoBackupSettingsChangedEvent;
import com.zegoggles.smssync.preferences.Preferences;
import com.zegoggles.smssync.service.BackupScheduler;
import com.zegoggles.smssync.ui.pref.ActionRowPreference;

public class SettingsFragment extends PreferenceFragmentCompat {

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.preferences, rootKey);

        // Find the frequency preference and add a listener to it
        Preference frequencyPref = findPreference(Preferences.Keys.REGULAR_TIMEOUT_SECONDS.key);
        if (frequencyPref != null) {
            frequencyPref.setOnPreferenceChangeListener((preference, newValue) -> {
                // When the frequency changes, post an event.
                // App.java will catch this and start/stop the observer service.
                App.post(new AutoBackupSettingsChangedEvent());
                return true; // Accept the new value
            });
        }

        Preference export = findPreference("export_all");
        if (export != null) export.setOnPreferenceClickListener(p -> {
            // TODO: trigger export
            return true;
        });
        Preference delete = findPreference("delete_all");
        if (delete != null) delete.setOnPreferenceClickListener(p -> {
            // TODO: confirm + delete
            return true;
        });

        ActionRowPreference actions = findPreference("data_actions");
        if (actions != null) {
            actions.setListener(new ActionRowPreference.Listener() {
                @Override public void onExportAll() { /* TODO trigger export */ }
                @Override public void onDeleteAll() { /* TODO confirm + delete */ }
                @Override public void onSave() { /* not used here */ }
            });
        }
        ActionRowPreference save = findPreference("save_row");
        if (save != null) {
            save.setListener(new ActionRowPreference.Listener() {
                @Override public void onExportAll() {}
                @Override public void onDeleteAll() {}
                @Override public void onSave() {
                    // TODO persist any extra non-Preference values if needed
                    requireActivity().finish(); // or toast “Saved”
                }
            });
        }


        Preference autoBackupPref = findPreference(Preferences.Keys.ENABLE_AUTO_BACKUP.key);
        if (autoBackupPref != null) {
            autoBackupPref.setOnPreferenceChangeListener((preference, newValue) -> {
                App.post(new AutoBackupSettingsChangedEvent());
                return true;
            });
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        // When the user leaves, always tell the scheduler to re-evaluate the periodic job.
        // It will correctly schedule or cancel the job based on the latest settings.
        new BackupScheduler(requireContext()).scheduleRegular();
    }
}