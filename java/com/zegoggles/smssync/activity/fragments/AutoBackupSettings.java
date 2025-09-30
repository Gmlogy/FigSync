package com.zegoggles.smssync.activity.fragments;

import com.zegoggles.smssync.service.BackupScheduler;
import com.zegoggles.smssync.preferences.Preferences.Keys;

public class AutoBackupSettings extends SMSBackupPreferenceFragment {
    @Override
    public void onResume() {
        super.onResume();

        // Listen for changes on any of the auto-backup related preferences
        addPreferenceListener(
                Keys.ENABLE_AUTO_BACKUP.key,
                Keys.REGULAR_TIMEOUT_SECONDS.key,
                Keys.WIFI_ONLY.key
        );
    }

    @Override
    public void onPause() {
        super.onPause();
        // When the user leaves this settings screen, reschedule the job
        // with the new settings they might have chosen.
        new BackupScheduler(getContext()).scheduleRegular();
    }
}