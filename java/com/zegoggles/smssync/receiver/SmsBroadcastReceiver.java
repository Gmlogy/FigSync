package com.zegoggles.smssync.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.zegoggles.smssync.preferences.AuthPreferences;
import com.zegoggles.smssync.preferences.Preferences;
// REMOVED: import com.zegoggles.smssync.service.BackupJobs;
import com.zegoggles.smssync.service.SyncWorker; // Import the new Worker
import com.zegoggles.smssync.utils.AppLog;

import static com.zegoggles.smssync.App.LOCAL_LOGV;
import static com.zegoggles.smssync.App.TAG;

public class SmsBroadcastReceiver extends BroadcastReceiver {
    private static final String SMS_RECEIVED = "android.provider.Telephony.SMS_RECEIVED";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (LOCAL_LOGV) Log.v(TAG, "onReceive(" + context + "," + intent + ")");

        if (SMS_RECEIVED.equals(intent.getAction())) {
            incomingSMS(context);
        } else {
            Log.w(TAG, "unhandled intent: "+intent);
        }
    }

    private void incomingSMS(Context context) {
        if (shouldSchedule(context)) {
            Log.d(TAG, "Incoming SMS, scheduling immediate sync with WorkManager.");

            // This is the new way to schedule an immediate job.
            // It replaces `getBackupJobs(context).scheduleIncoming();`
            final OneTimeWorkRequest immediateSyncRequest = new OneTimeWorkRequest.Builder(SyncWorker.class).build();
            WorkManager.getInstance(context).enqueue(immediateSyncRequest);

        } else {
            Log.i(TAG, "Received SMS but not set up to back up.");
        }
    }

    private boolean shouldSchedule(Context context) {
        final Preferences preferences = getPreferences(context);

        final boolean autoBackupEnabled = preferences.isAutoBackupEnabled();
        final boolean loginInformationSet = getAuthPreferences(context).isLoginInformationSet();
        final boolean firstBackup = preferences.isFirstBackup();

        final boolean schedule = (autoBackupEnabled && loginInformationSet && !firstBackup);

        if (!schedule) {
            final String message = "Not set up to back up. " +
                    "autoBackup=" + autoBackupEnabled +
                    ", loginInfoSet=" + loginInformationSet +
                    ", firstBackup=" + firstBackup;

            log(context, message, preferences.isAppLogDebug());
        }
        return schedule;
    }

    private void log(Context context, String message, boolean appLog) {
        Log.d(TAG, message);
        if (appLog) {
            new AppLog(context).appendAndClose(message);
        }
    }

    // REMOVED the getBackupJobs method
    // protected BackupJobs getBackupJobs(Context context) {
    //     return new BackupJobs(context);
    // }

    protected Preferences getPreferences(Context context) {
        return new Preferences(context);
    }

    protected AuthPreferences getAuthPreferences(Context context) {
        return new AuthPreferences(context);
    }
}