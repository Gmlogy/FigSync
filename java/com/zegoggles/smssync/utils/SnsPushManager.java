package com.zegoggles.smssync.utils;

import android.content.Context;
import android.util.Log;
import com.amazonaws.auth.CognitoCachingCredentialsProvider;
import com.amazonaws.regions.Regions;
import com.amazonaws.services.sns.AmazonSNSClient;
import com.amazonaws.services.sns.model.CreatePlatformEndpointRequest;
import com.amazonaws.services.sns.model.CreatePlatformEndpointResult;
import com.google.firebase.messaging.FirebaseMessaging;
import com.zegoggles.smssync.App;
import com.zegoggles.smssync.auth.CognitoAuth;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class SnsPushManager {

    private static final String TAG = App.TAG;

    private static final String SNS_PLATFORM_APPLICATION_ARN = "arn:aws:sns:us-east-1:711387105636:app/GCM/FigApp-FCM";
    private static final String API_GATEWAY_BASE_URL = "https://jt1d4gvhah.execute-api.us-east-1.amazonaws.com";

    private static final String API_CREATE_USER_URL = API_GATEWAY_BASE_URL + "/users";
    private static final String API_UPDATE_DEVICE_URL = API_GATEWAY_BASE_URL + "/user/device";

    public static void beginRegistrationFlow(Context context) {
        Log.d(TAG, "beginRegistrationFlow: Starting user and device registration process.");
        new Thread(() -> {
            boolean userRecordExists = createUserRecord(context);
            if (userRecordExists) {
                Log.i(TAG, "User record created or verified. Now fetching FCM token.");
                CognitoAuth.getInstance(context).getValidToken(new CognitoAuth.TokenListener() {
                    @Override
                    public void onSuccess(String idToken) {
                        CognitoCachingCredentialsProvider provider = CognitoAuth.getInstance(context).getCredentialsProvider();
                        getAndRegisterFcmToken(context, provider);
                    }
                    @Override
                    public void onFailure(Exception exception) {
                        Log.e(TAG, "Could not get valid token for registration flow.", exception);
                    }
                });
            } else {
                Log.e(TAG, "Failed to create/verify user record. Halting registration flow.");
            }
        }).start();
    }

    public static void beginRegistrationFlow(Context context, CognitoCachingCredentialsProvider credentialsProvider) {
        Log.d(TAG, "beginRegistrationFlow (with provider): Starting user and device registration process.");
        new Thread(() -> {
            boolean userRecordExists = createUserRecord(context);
            if (userRecordExists) {
                Log.i(TAG, "User record created or verified. Now fetching FCM token.");
                getAndRegisterFcmToken(context, credentialsProvider);
            } else {
                Log.e(TAG, "Failed to create/verify user record. Halting registration flow.");
            }
        }).start();
    }

    private static void getAndRegisterFcmToken(Context context, CognitoCachingCredentialsProvider credentialsProvider) {
        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (!task.isSuccessful() || task.getResult() == null) {
                Log.w(TAG, "Fetching FCM registration token failed", task.getException());
                return;
            }
            String fcmToken = task.getResult();
            Log.d(TAG, "getAndRegisterFcmToken: Successfully fetched FCM Token: " + fcmToken);
            registerDeviceWithSns(context, fcmToken, credentialsProvider);
        });
    }

    private static void registerDeviceWithSns(Context context, String fcmToken, CognitoCachingCredentialsProvider credentialsProvider) {
        new Thread(() -> {
            try {
                Log.d(TAG, "registerDeviceWithSns: Getting AWS credentials for SNS.");
                credentialsProvider.getCredentials();

                AmazonSNSClient snsClient = new AmazonSNSClient(credentialsProvider);
                snsClient.setRegion(com.amazonaws.regions.Region.getRegion(Regions.US_EAST_1));

                Log.d(TAG, "registerDeviceWithSns: Creating platform endpoint with AWS SNS.");
                CreatePlatformEndpointRequest request = new CreatePlatformEndpointRequest()
                        .withPlatformApplicationArn(SNS_PLATFORM_APPLICATION_ARN)
                        .withToken(fcmToken);

                CreatePlatformEndpointResult result = snsClient.createPlatformEndpoint(request);
                String endpointArn = result.getEndpointArn();
                Log.i(TAG, "registerDeviceWithSns: SNS Endpoint ARN created/retrieved: " + endpointArn);

                updateBackendWithEndpointArn(context, endpointArn);

            } catch (Exception e) {
                Log.e(TAG, "registerDeviceWithSns: Failed to register device with SNS", e);
            }
        }).start();
    }

    private static boolean createUserRecord(Context context) {
        String idToken = TokenManager.INSTANCE.getToken(context);
        if (idToken == null) {
            Log.e(TAG, "[createUserRecord] Cannot create user, not logged in.");
            return false;
        }
        String jsonInputString = "{\"displayName\": \"Android Device\"}";
        int code = makeApiCall("POST", API_CREATE_USER_URL, jsonInputString, idToken);
        Log.d(TAG, "[createUserRecord] Request finished with status code: " + code);
        return code == 201 || code == 200;
    }

    private static void updateBackendWithEndpointArn(Context context, String endpointArn) {
        String idToken = TokenManager.INSTANCE.getToken(context);
        if (idToken == null) {
            Log.e(TAG, "[updateBackend] Cannot update device ARN, user is not logged in.");
            return;
        }
        String jsonInputString = "{\"fcmTokenEndpointArn\": \"" + endpointArn + "\"}";
        int code = makeApiCall("POST", API_UPDATE_DEVICE_URL, jsonInputString, idToken);
        if (code == 200) {
            Log.i(TAG, "[updateBackend] Successfully updated backend with Endpoint ARN.");
        } else {
            Log.e(TAG, "[updateBackend] Failed to update backend with Endpoint ARN. Status: " + code);
        }
    }

    private static int makeApiCall(String method, String urlString, String jsonPayload, String token) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlString);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod(method);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Authorization", token);
            conn.setDoOutput(true);
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);

            Log.d(TAG, "Making API call to " + urlString + " with payload: " + jsonPayload);

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonPayload.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int code = conn.getResponseCode();

            BufferedReader br = new BufferedReader(new InputStreamReader(
                    (code >= 200 && code <= 299) ? conn.getInputStream() : conn.getErrorStream()
            ));
            StringBuilder response = new StringBuilder();
            String responseLine;
            while ((responseLine = br.readLine()) != null) {
                response.append(responseLine.trim());
            }
            Log.d(TAG, "API Response (" + code + "): " + response.toString());

            return code;
        } catch (Exception e) {
            Log.e(TAG, "Exception in makeApiCall to " + urlString, e);
            return -1;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }
}