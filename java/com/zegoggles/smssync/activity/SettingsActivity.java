// src/main/java/com/zegoggles/smssync/activity/SettingsActivity.java
package com.zegoggles.smssync.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.zegoggles.smssync.R;
import com.zegoggles.smssync.activity.fragments.SettingsFragment;

public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        // Use the toolbar as ActionBar (same pattern as Main)
        MaterialToolbar toolbar = findViewById(R.id.settings_toolbar);
        setSupportActionBar(toolbar);

        // Ensure the left icon is your logo (not the Up arrow)
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(false);
            getSupportActionBar().setDisplayShowHomeEnabled(false);
        }
        // Re-apply the logo after setSupportActionBar, so it sticks
        toolbar.setNavigationIcon(R.drawable.figcloud1);

        // Title + subtitle like Main
        toolbar.setTitle("Fig Cloud");
        toolbar.setSubtitle("+1 (555) 123-4567");

        // Load the preference fragment
        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.settings_container, new SettingsFragment())
                    .commit();
        }
    }

    // Inflate the SAME menu used by Main so the burger appears on the right
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    // What happens when the burger is tapped on Settings
    // (since Settings has no drawer, we simply go back to Main;
    // change this if you want different behavior)
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.menu_settings) {
            // Jump back to Main and ask it to open the drawer
            Intent i = new Intent(this, MainActivity.class)
                    .putExtra(MainActivity.EXTRA_OPEN_DRAWER, true)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
            finish();

            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
