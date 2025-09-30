package com.zegoggles.smssync.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.zegoggles.smssync.preferences.Preferences;
// REMOVED: import com.zegoggles.smssync.service.BackupJobs;
import com.zegoggles.smssync.service.SyncWorker; // Import the new Worker

import static com.zegoggles.smssync.App.LOCAL_LOGV;
import static com.zegoggles.smssync.App.TAG;

public class BackupBroadcastReceiver extends BroadcastReceiver {
    public static final String BACKUP_ACTION = "com.zegoggles.smssync.BACKUP";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (LOCAL_LOGV) Log.v(TAG, "onReceive(" + context + "," + intent + ")");

        if (BACKUP_ACTION.equals(intent.getAction())) {
            backupRequested(context);
        }
    }

    private void backupRequested(Context context) {
        if (new Preferences(context).isAllow3rdPartyIntegration()) {
            Log.d(TAG, "Backup requested via broadcast intent, scheduling immediate sync with WorkManager.");

            // This is the new way to schedule an immediate job with WorkManager from Java.
            // It replaces `new BackupJobs(context).scheduleImmediate();`
            final OneTimeWorkRequest immediateSyncRequest = new OneTimeWorkRequest.Builder(SyncWorker.class).build();
            WorkManager.getInstance(context).enqueue(immediateSyncRequest);

        } else {
            Log.d(TAG, "Backup requested via broadcast intent but ignored because 3rd party integration is disabled.");
        }
    }
}