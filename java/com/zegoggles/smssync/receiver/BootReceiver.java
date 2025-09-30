package com.zegoggles.smssync.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
// REMOVED: import com.zegoggles.smssync.service.BackupJobs;
import com.zegoggles.smssync.service.BackupScheduler; // IMPORT THE NEW SCHEDULER

import static com.zegoggles.smssync.App.LOCAL_LOGV;
import static com.zegoggles.smssync.App.TAG;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (LOCAL_LOGV) Log.v(TAG, "onReceive(" + context + "," + intent + ")");
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            bootup(context);
        } else {
            Log.w(TAG, "unhandled intent: "+intent);
        }
    }

    private void bootup(Context context) {
        Log.i(TAG, "bootup: rescheduling backup with WorkManager");

        // The logic for scheduling after a boot is now the same as a regular schedule,
        // because WorkManager jobs are persistent across reboots by default.
        // We just need to ensure the job is enqueued.
        getBackupScheduler(context).scheduleRegular();
    }

    // A helper method to get an instance of our new scheduler.
    protected BackupScheduler getBackupScheduler(Context context) {
        return new BackupScheduler(context);
    }
}