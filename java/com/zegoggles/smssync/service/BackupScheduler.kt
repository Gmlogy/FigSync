package com.zegoggles.smssync.service

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.zegoggles.smssync.App.TAG
import java.util.concurrent.TimeUnit

class BackupScheduler(private val context: Context) {

    private val workManager = WorkManager.getInstance(context)
    private val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)

    companion object {
        private const val REGULAR_SYNC_WORK_NAME = "RegularSmsSyncWork"
        // --- ADD THIS CONSTANT ---
        private const val IMMEDIATE_SYNC_WORK_NAME = "ImmediateSmsSyncWork"
    }

    /**
     * Schedules or cancels the main, repeating backup job based on user preferences.
     * This function also now manages the state of the real-time ContentObserverService.
     */
    fun scheduleRegular() {
        val autoBackupEnabled = sharedPreferences.getBoolean("enable_auto_backup", false)
        if (!autoBackupEnabled) {
            Log.d(TAG, "Auto-backup is disabled. Cancelling all periodic jobs and stopping observer service.")
            cancelAll()
            stopObserverService() // Make sure the observer is stopped
            return
        }

        val intervalSeconds = sharedPreferences.getString("regular_timeout_seconds", "86400")?.toLong() ?: 86400L

        if (intervalSeconds <= 0) {
            Log.i(TAG, "Instant backup is selected. Cancelling periodic job and starting observer service.")
            cancelAll() // Cancel any old periodic job
            startObserverService() // Start the real-time service
            return
        }

        stopObserverService()

        val wifiOnly = sharedPreferences.getBoolean("wifi_only", false)
        val networkType = if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(networkType)
            .build()

        val safeInterval = maxOf(intervalSeconds, PeriodicWorkRequest.MIN_PERIODIC_INTERVAL_MILLIS / 1000)

        val periodicWorkRequest =
            PeriodicWorkRequestBuilder<SyncWorker>(safeInterval, TimeUnit.SECONDS)
                .setConstraints(constraints)
                .build()

        workManager.enqueueUniquePeriodicWork(
            REGULAR_SYNC_WORK_NAME,
            ExistingPeriodicWorkPolicy.REPLACE,
            periodicWorkRequest
        )

        Log.i(TAG, "Scheduled regular backup to run approx. every $safeInterval seconds on network type: $networkType")
    }

    private fun startObserverService() {
        val serviceIntent = Intent(context, ContentObserverService::class.java)
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    private fun stopObserverService() {
        val serviceIntent = Intent(context, ContentObserverService::class.java)
        context.stopService(serviceIntent)
    }

    fun scheduleImmediate() {
        Log.i(TAG, "Scheduling a one-time unique immediate backup.")
        // --- THIS IS THE FIX ---
        val immediateSyncRequest = OneTimeWorkRequestBuilder<SyncWorker>().build()
        workManager.enqueueUniqueWork(
            IMMEDIATE_SYNC_WORK_NAME, // Use the unique name
            ExistingWorkPolicy.KEEP,  // If a sync is already queued/running, don't add another one.
            immediateSyncRequest
        )
        // --- END OF FIX ---
    }

    fun cancelAll() {
        workManager.cancelUniqueWork(REGULAR_SYNC_WORK_NAME)
        workManager.cancelUniqueWork(IMMEDIATE_SYNC_WORK_NAME) // Also cancel any pending immediate jobs
        Log.i(TAG, "Cancelled all scheduled backup jobs.")
    }
}