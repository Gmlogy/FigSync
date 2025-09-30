package com.zegoggles.smssync.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.zegoggles.smssync.R;
import com.zegoggles.smssync.activity.fragments.FindMyPhoneFragment;

public class FindMyPhoneActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_find_my_phone);

        // SAME toolbar wiring as SettingsActivity
        MaterialToolbar toolbar = findViewById(R.id.settings_toolbar);
        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(false);
            getSupportActionBar().setDisplayShowHomeEnabled(false);
        }

        // Logo on the left (like Settings)
        toolbar.setNavigationIcon(R.drawable.figcloud1);

        // Title + subtitle exactly like your mock
        toolbar.setTitle("Fig Cloud");
        toolbar.setSubtitle("+1 (555) 123-4567");

        // Load the Find My Phone fragment
        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.settings_container, new FindMyPhoneFragment())
                    .commit();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // same menu as Settings so the burger/menu icon shows on the right
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.menu_settings) {
            // Match SettingsActivity behavior: jump back to Main and open drawer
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
