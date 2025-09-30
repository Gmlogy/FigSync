package com.zegoggles.smssync.activity.auth;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;
import com.zegoggles.smssync.R;

public class WebAuthActivity extends AppCompatActivity {
    public static final String EXTRA_URL = "extra_url";
    public static final String REDIRECT_SCHEME = "com.zegoggles.smssync";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_web_auth);

        WebView webView = findViewById(R.id.webview);
        webView.getSettings().setJavaScriptEnabled(true); // Cognito's page requires JavaScript

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                Uri uri = Uri.parse(url);
                // Check if this is the redirect back to our app
                if (uri.getScheme() != null && uri.getScheme().equals(REDIRECT_SCHEME)) {
                    // It is. Package the URL in an intent and send it back to MainActivity.
                    Intent resultIntent = new Intent();
                    resultIntent.setData(uri);
                    setResult(RESULT_OK, resultIntent);
                    finish(); // Close this web view activity
                    return true; // We've handled the URL
                }
                // It's not the redirect, so let the WebView load the page (e.g., the login form).
                return false;
            }
        });

        // Get the login URL passed from MainActivity and load it.
        Uri urlToLoad = getIntent().getParcelableExtra(EXTRA_URL);
        if (urlToLoad != null) {
            webView.loadUrl(urlToLoad.toString());
        } else {
            // If no URL was provided, just finish.
            finish();
        }
    }
}