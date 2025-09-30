package com.zegoggles.smssync.service;

import android.app.Notification;
import android.app.Service;
import android.content.Intent;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.util.Log;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import com.zegoggles.smssync.App;
import com.zegoggles.smssync.Consts;
import com.zegoggles.smssync.R;

public class ContentObserverService extends Service {
    private static final String TAG = App.TAG;
    // --- START OF FIX: Add a unique ID for the foreground notification ---
    private static final int FOREGROUND_NOTIFICATION_ID = 3;
    // --- END OF FIX ---
    private Handler handler = new Handler(Looper.getMainLooper());

    private final ContentObserver smsObserver = new BackupObserver();
    private final ContentObserver contactsObserver = new BackupObserver();
    private final ContentObserver photosObserver = new BackupObserver();

    @Override
    public void onCreate() {
        super.onCreate();
        Log.i(TAG, "ContentObserverService created. Registering observers.");
        try {
            getContentResolver().registerContentObserver(Consts.SMS_PROVIDER, true, smsObserver);
            getContentResolver().registerContentObserver(ContactsContract.Contacts.CONTENT_URI, true, contactsObserver);
            getContentResolver().registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, photosObserver);
        } catch (Exception e) {
            Log.e(TAG, "Error registering content observers", e);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // --- START OF FIX: Promote the service to the foreground ---
        Notification notification = new NotificationCompat.Builder(this, App.CHANNEL_ID)
                .setContentTitle("Instant sync active")
                .setContentText("Listening for new items to back up.")
                .setSmallIcon(R.drawable.ic_notification) // Make sure you have this drawable
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .build();

        startForeground(FOREGROUND_NOTIFICATION_ID, notification);
        // --- END OF FIX ---

        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.i(TAG, "ContentObserverService destroyed. Unregistering observers.");
        getContentResolver().unregisterContentObserver(smsObserver);
        getContentResolver().unregisterContentObserver(contactsObserver);
        getContentResolver().unregisterContentObserver(photosObserver);
        // --- START OF FIX: Ensure the notification is removed when the service stops ---
        stopForeground(true);
        // --- END OF FIX ---
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private class BackupObserver extends ContentObserver {
        public BackupObserver() {
            super(handler);
        }

        @Override
        public void onChange(boolean selfChange) {
            this.onChange(selfChange, null);
        }

        @Override
        public void onChange(boolean selfChange, @Nullable Uri uri) {
            Log.i(TAG, "ContentObserver detected a change at URI: " + uri + ". Enqueuing unique sync job.");

            final String UNIQUE_WORK_NAME = "ImmediateSmsSyncWork";
            final OneTimeWorkRequest immediateSyncRequest = new OneTimeWorkRequest.Builder(SyncWorker.class).build();

            WorkManager.getInstance(getApplicationContext()).enqueueUniqueWork(
                    UNIQUE_WORK_NAME,
                    ExistingWorkPolicy.KEEP,
                    immediateSyncRequest
            );
        }
    }
}