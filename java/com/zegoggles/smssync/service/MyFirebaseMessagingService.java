// MyFirebaseMessagingService.java - FINAL VERSION
package com.zegoggles.smssync.service;

import android.Manifest;
import android.app.Activity;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.telephony.SmsManager;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.zegoggles.smssync.App;
import com.zegoggles.smssync.utils.SnsPushManager;

public class MyFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = App.TAG;

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        Log.d(TAG, "[FCM] New token generated: " + token);
        SnsPushManager.beginRegistrationFlow(getApplicationContext());
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);
        Log.i(TAG, "[FCM] Message received from: " + remoteMessage.getFrom());

        if (remoteMessage.getData().isEmpty()) {
            Log.w(TAG, "[FCM] Received message, but data payload is EMPTY.");
            return;
        }

        Log.d(TAG, "[FCM] FULL DATA PAYLOAD RECEIVED:");
        for (String key : remoteMessage.getData().keySet()) {
            Log.d(TAG, "  > Key: " + key + ", Value: " + remoteMessage.getData().get(key));
        }

        // --- THE FIX: Parse the flat data payload directly ---
        String action = remoteMessage.getData().get("action");
        if ("SEND_SMS".equals(action)) {
            Log.i(TAG, "[FCM] Action is SEND_SMS. Proceeding to handle.");
            String to = remoteMessage.getData().get("to");
            String body = remoteMessage.getData().get("body");
            handleSendSms(to, body);
        } else {
            Log.w(TAG, "[FCM] Received unknown or missing action: " + action);
        }
    }

    private void handleSendSms(String to, String body) {
        Log.d(TAG, "[SMS Handler] Attempting to send SMS to: " + to);
        if (to == null || body == null || to.isEmpty() || body.isEmpty()) {
            Log.e(TAG, "[SMS Handler] Invalid parameters. 'To' or 'Body' is missing.");
            return;
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            Log.e(TAG, "[SMS Handler] FATAL: Cannot send SMS. SEND_SMS permission not granted by user.");
            return;
        }

        try {
            SmsManager smsManager = SmsManager.getDefault();
            java.util.ArrayList<String> parts = smsManager.divideMessage(body);

            String sentAction = "SMS_SENT_ACTION";
            int flags = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) ? PendingIntent.FLAG_IMMUTABLE : 0;
            PendingIntent sentPI = PendingIntent.getBroadcast(this, 0, new Intent(sentAction), flags);

            registerReceiver(new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    switch (getResultCode()) {
                        case Activity.RESULT_OK:
                            Log.i(TAG, "[SMS Handler] SMS sent successfully!");
                            break;
                        default:
                            Log.e(TAG, "[SMS Handler] Generic SMS failure. Result code: " + getResultCode());
                            break;
                    }
                    unregisterReceiver(this);
                }
            }, new IntentFilter(sentAction));

            Log.i(TAG, "[SMS Handler] Calling sendMultipartTextMessage for " + parts.size() + " part(s).");
            smsManager.sendMultipartTextMessage(to, null, parts, null, null);

        } catch (Exception e) {
            Log.e(TAG, "[SMS Handler] An exception occurred while trying to send SMS.", e);
        }
    }
}