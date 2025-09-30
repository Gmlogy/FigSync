package com.zegoggles.smssync.auth;

import android.content.Context;
import android.util.Log;
import com.amazonaws.auth.CognitoCachingCredentialsProvider;
import com.amazonaws.mobileconnectors.cognitoidentityprovider.CognitoDevice;
import com.amazonaws.mobileconnectors.cognitoidentityprovider.CognitoUser;
import com.amazonaws.mobileconnectors.cognitoidentityprovider.CognitoUserPool;
import com.amazonaws.mobileconnectors.cognitoidentityprovider.CognitoUserSession;
import com.amazonaws.mobileconnectors.cognitoidentityprovider.continuations.AuthenticationContinuation;
import com.amazonaws.mobileconnectors.cognitoidentityprovider.continuations.AuthenticationDetails;
import com.amazonaws.mobileconnectors.cognitoidentityprovider.continuations.ChallengeContinuation;
import com.amazonaws.mobileconnectors.cognitoidentityprovider.continuations.MultiFactorAuthenticationContinuation;
import com.amazonaws.mobileconnectors.cognitoidentityprovider.handlers.AuthenticationHandler;
import com.amazonaws.regions.Regions;
import com.zegoggles.smssync.App;
import java.util.HashMap;
import java.util.Map;

public class CognitoAuth {
    private static final String POOL_ID = "us-east-1_jjggDH8et";
    private static final String CLIENT_ID = "1m32faon979qp980j1s386ftjn";
    private static final String REGION = "us-east-1";
    // IMPORTANT: Make sure this is your correct Identity Pool ID from the AWS Cognito console
    private static final String IDENTITY_POOL_ID = "us-east-1:2768a959-44ac-4393-bf32-a78b89bd645e";

    private CognitoUserPool userPool;
    private CognitoCachingCredentialsProvider credentialsProvider;
    private static CognitoAuth instance;

    public interface AuthListener {
        void onSuccess(String idToken, CognitoCachingCredentialsProvider credentialsProvider);
        void onFailure(Exception exception);
    }

    public interface TokenListener {
        void onSuccess(String idToken);
        void onFailure(Exception exception);
    }

    public static CognitoAuth getInstance(Context context) {
        if (instance == null) {
            instance = new CognitoAuth(context);
        }
        return instance;
    }

    private CognitoAuth(Context context) {
        userPool = new CognitoUserPool(context, POOL_ID, CLIENT_ID, null, Regions.fromName(REGION));
        credentialsProvider = new CognitoCachingCredentialsProvider(
                context.getApplicationContext(),
                IDENTITY_POOL_ID,
                Regions.fromName(REGION)
        );
    }

    public CognitoCachingCredentialsProvider getCredentialsProvider() {
        return credentialsProvider;
    }

    public void signIn(String phoneNumber, String password, AuthListener listener) {
        CognitoUser user = userPool.getUser(phoneNumber);
        AuthenticationHandler authenticationHandler = new AuthenticationHandler() {
            @Override
            public void onSuccess(CognitoUserSession userSession, CognitoDevice newDevice) {
                Log.i(App.TAG, "Cognito Sign-In successful!");
                String idToken = userSession.getIdToken().getJWTToken();
                Map<String, String> logins = new HashMap<>();
                logins.put("cognito-idp." + REGION + ".amazonaws.com/" + POOL_ID, idToken);
                credentialsProvider.setLogins(logins);
                listener.onSuccess(idToken, credentialsProvider);
            }

            @Override
            public void getAuthenticationDetails(AuthenticationContinuation authenticationContinuation, String userId) {
                AuthenticationDetails authDetails = new AuthenticationDetails(userId, password, null);
                authenticationContinuation.setAuthenticationDetails(authDetails);
                authenticationContinuation.continueTask();
            }

            @Override
            public void getMFACode(MultiFactorAuthenticationContinuation continuation) {
                continuation.continueTask();
            }

            @Override
            public void authenticationChallenge(ChallengeContinuation continuation) {
                continuation.continueTask();
            }

            @Override
            public void onFailure(Exception exception) {
                Log.e(App.TAG, "Cognito Sign-In failed", exception);
                listener.onFailure(exception);
            }
        };
        user.getSessionInBackground(authenticationHandler);
    }

    public void getValidToken(TokenListener listener) {
        CognitoUser user = userPool.getCurrentUser();
        if (user == null || user.getUserId() == null) {
            listener.onFailure(new Exception("User is not signed in."));
            return;
        }

        user.getSessionInBackground(new AuthenticationHandler() {
            @Override
            public void onSuccess(CognitoUserSession userSession, CognitoDevice newDevice) {
                Log.d(App.TAG, "Successfully retrieved a valid session token.");
                String idToken = userSession.getIdToken().getJWTToken();
                Map<String, String> logins = new HashMap<>();
                logins.put("cognito-idp." + REGION + ".amazonaws.com/" + POOL_ID, idToken);
                credentialsProvider.setLogins(logins);
                listener.onSuccess(idToken);
            }

            @Override
            public void onFailure(Exception exception) {
                Log.e(App.TAG, "Failed to get a valid token.", exception);
                listener.onFailure(exception);
            }

            @Override
            public void getAuthenticationDetails(AuthenticationContinuation continuation, String userId) {
                continuation.continueTask();
            }

            @Override
            public void getMFACode(MultiFactorAuthenticationContinuation continuation) {
                continuation.continueTask();
            }

            @Override
            public void authenticationChallenge(ChallengeContinuation continuation) {
                continuation.continueTask();
            }
        });
    }
}