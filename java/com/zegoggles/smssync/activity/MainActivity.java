// src/main/java/com/zegoggles/smssync/activity/MainActivity.java

package com.zegoggles.smssync.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import androidx.drawerlayout.widget.DrawerLayout;
import com.google.android.material.navigation.NavigationView;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.core.view.GravityCompat;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import com.amazonaws.auth.CognitoCachingCredentialsProvider;
import com.squareup.otto.Subscribe;
import com.zegoggles.smssync.App;
import com.zegoggles.smssync.R;
import com.zegoggles.smssync.activity.events.PerformAction;
import com.zegoggles.smssync.activity.fragments.MainFragment;
import com.zegoggles.smssync.auth.CognitoAuth;
import com.zegoggles.smssync.service.BackupScheduler;
import com.zegoggles.smssync.utils.SnsPushManager;
import com.zegoggles.smssync.utils.TokenManager;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = App.TAG;
    private Toolbar mainToolbar;
    private DrawerLayout drawerLayout;
    private NavigationView navView;
    private ActionBarDrawerToggle drawerToggle;
    public static final String EXTRA_OPEN_DRAWER = "open_drawer";


    public void setToolbar(Toolbar toolbar) {
        this.mainToolbar = toolbar;
        setSupportActionBar(toolbar);

        // Hook up the drawer now that we have a toolbar
        drawerLayout = findViewById(R.id.drawer_layout);


        navView = findViewById(R.id.nav_view);
        if (drawerLayout != null && navView != null) {
           // drawerToggle = new ActionBarDrawerToggle(
            //        this, drawerLayout, toolbar,
            //        R.string.nav_open, R.string.nav_close);
          //  drawerLayout.addDrawerListener(drawerToggle);
           // drawerToggle.syncState();

            // Handle clicks
            navView.setNavigationItemSelectedListener(item -> {
                item.setChecked(true);
                drawerLayout.closeDrawer(GravityCompat.START);

                int id = item.getItemId();
                if (id == R.id.nav_dashboard) {
                    return true;
                } else if (id == R.id.nav_find) {
                    startActivity(new Intent(this, FindMyPhoneActivity.class));
                    // keep Dashboard highlighted after returning:
                    navView.setCheckedItem(R.id.nav_dashboard);
                    return true;
                } else if (id == R.id.nav_settings) {
                    startActivity(new Intent(this, SettingsActivity.class));
                    return true;
                } else if (id == R.id.nav_status) {
                    return true;
                }
                return false;
            });
        }
    }

    // Optional UX: back closes drawer first
    @Override
    public void onBackPressed() {
        if (drawerLayout != null && drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
            return;
        }
        super.onBackPressed();
    }


    private void maybeOpenDrawerFromIntent() {
        Intent i = getIntent();
        if (i != null && i.getBooleanExtra(EXTRA_OPEN_DRAWER, false)) {
            DrawerLayout dl = findViewById(R.id.drawer_layout);
            if (dl != null) dl.openDrawer(GravityCompat.START);
            // prevent reopening on next resume
            i.removeExtra(EXTRA_OPEN_DRAWER);
            setIntent(i);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);              // replace the Activity's intent
        maybeOpenDrawerFromIntent();    // open the drawer if requested
    }


    @Override
    protected void onResume() {
        super.onResume();
        maybeOpenDrawerFromIntent();
    }



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isUserLoggedIn()) {
            showMainLayout();
            CognitoAuth.getInstance(this).getValidToken(new CognitoAuth.TokenListener() {
                @Override
                public void onSuccess(String idToken) {
                    Log.d(TAG, "Session validated on startup. Kicking off registration flow.");
                    CognitoCachingCredentialsProvider provider = CognitoAuth.getInstance(MainActivity.this).getCredentialsProvider();
                    SnsPushManager.beginRegistrationFlow(getApplicationContext(), provider);
                }
                @Override
                public void onFailure(Exception exception) {
                    Log.w(TAG, "Session validation failed on startup. User might need to log in again.", exception);
                }
            });
        } else {
            showLoginLayout();
        }
    }



    // --- START OF THE CORRECTED FIX ---
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        // We intercept the key event at the Activity level before it's sent to the fragment.
        // This is the most reliable way to handle hardware keys.
        if (event.getKeyCode() == KeyEvent.KEYCODE_MENU) {
            // We only care about the key being released (ACTION_UP) to avoid double triggers.
            if (event.getAction() == KeyEvent.ACTION_UP) {
                Log.d(TAG, "Hardware Menu key UP event caught in dispatchKeyEvent. Opening Settings.");
                startActivity(new Intent(this, SettingsActivity.class));
            }
            // Return true to consume the event and prevent further processing.
            return true;
        }
        // For all other keys, let the system handle them normally.
        return super.dispatchKeyEvent(event);
    }
    // --- END OF THE CORRECTED FIX ---

    @Override
    protected void onStart() {
        super.onStart();
        App.register(this);
    }

    @Override
    protected void onStop() {
        App.unregister(this);
        super.onStop();
    }

    private boolean isUserLoggedIn() {
        return TokenManager.INSTANCE.getToken(this) != null;
    }

    private void showMainLayout() {
        setContentView(R.layout.main);
        if (getSupportFragmentManager().findFragmentById(R.id.preferences_container) == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.preferences_container, new MainFragment()).commit();
        }
        NavigationView nav = findViewById(R.id.nav_view);
        if (nav != null) nav.setCheckedItem(R.id.nav_dashboard);

        maybeOpenDrawerFromIntent();
    }

    private void showLoginLayout() {
        setContentView(R.layout.activity_login);
        final ProgressBar loginProgressBar = findViewById(R.id.login_progress_bar);
        final Button loginButton = findViewById(R.id.login_button);
        final EditText phoneEditText = findViewById(R.id.phone_edit_text);
        final EditText password = findViewById(R.id.password_edit_text);

        loginButton.setOnClickListener(v -> {
            String phone = phoneEditText.getText().toString().trim();
            String pwd   = password.getText().toString().trim();

            if (phone.isEmpty() || pwd.isEmpty()) {
                Toast.makeText(this, "Please enter phone and password", Toast.LENGTH_SHORT).show();
                return;
            }

            loginProgressBar.setVisibility(View.VISIBLE);
            loginButton.setEnabled(false);

            CognitoAuth cognitoAuth = CognitoAuth.getInstance(this);
            cognitoAuth.signIn(phone, pwd, new CognitoAuth.AuthListener() {
                @Override public void onSuccess(String idToken, CognitoCachingCredentialsProvider provider) {
                    runOnUiThread(() -> {
                        loginProgressBar.setVisibility(View.GONE);
                        loginButton.setEnabled(true);
                        TokenManager.INSTANCE.saveToken(MainActivity.this, idToken);
                        SnsPushManager.beginRegistrationFlow(getApplicationContext(), provider);
                        showMainLayout();
                    });
                }
                @Override public void onFailure(Exception e) {
                    runOnUiThread(() -> {
                        loginProgressBar.setVisibility(View.GONE);
                        loginButton.setEnabled(true);
                        Toast.makeText(MainActivity.this, "Login Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
                }
            });
        });
    }

    @Subscribe
    public void performAction(PerformAction action) {
        if (action.action == PerformAction.Actions.Backup) {
            Log.d(TAG, "Manual backup action received in MainActivity.");
            new BackupScheduler(this).scheduleImmediate();
            Toast.makeText(this, "Sync started in background...", Toast.LENGTH_SHORT).show();
        }
    }
}