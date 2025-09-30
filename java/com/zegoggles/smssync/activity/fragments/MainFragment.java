package com.zegoggles.smssync.activity.fragments;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.work.Data;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.zegoggles.smssync.App;
import com.zegoggles.smssync.R;
import com.zegoggles.smssync.activity.MainActivity;
import com.zegoggles.smssync.activity.SettingsActivity;
import com.zegoggles.smssync.preferences.Preferences;
import com.zegoggles.smssync.service.BackupScheduler;
import com.zegoggles.smssync.service.SyncWorker;
import com.zegoggles.smssync.utils.TokenManager;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class MainFragment extends Fragment {
    private static final String TAG = App.TAG;

    // Header
    private TextView phoneSubtitle;

    // Tiles
    private TextView tileStorageUsedValue;
    private TextView tileStorageFree;
    private TextView tileDeviceStatusValue;
    private TextView tileDeviceStatusLabel;
    private TextView tileLastSyncValue;
    private TextView tileLastSyncLabel;
    private TextView tileSecurityValue;
    private TextView tileSecurityLabel;

    // Sync Control
    private TextView lastSyncDetail;
    private MaterialButton syncNowButton;

    // Storage section
    private LinearProgressIndicator storageProgress;
    private TextView storageSubtitle;
    private TextView usagePercent;

    private Preferences preferences;
    private BackupScheduler backupScheduler;

    private final ActivityResultLauncher<String[]> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), isGrantedMap -> {
                boolean allPermissionsGranted = !isGrantedMap.containsValue(false);
                if (allPermissionsGranted) {
                    backupScheduler.scheduleImmediate();
                } else {
                    Toast.makeText(requireContext(),
                            "Permissions are required to run a backup.",
                            Toast.LENGTH_LONG).show();
                }
            });

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHasOptionsMenu(true);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_main, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Toolbar
        Toolbar toolbar = view.findViewById(R.id.toolbar);
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).setToolbar(toolbar);
        }

        // Enable hardware MENU key -> open settings
        view.setFocusableInTouchMode(true);
        view.requestFocus();
        view.setOnKeyListener((v, keyCode, event) -> {
            if (keyCode == KeyEvent.KEYCODE_MENU && event.getAction() == KeyEvent.ACTION_UP) {
                startActivity(new Intent(requireActivity(), SettingsActivity.class));
                return true;
            }
            return false;
        });

        preferences = new Preferences(requireContext());
        backupScheduler = new BackupScheduler(requireContext());

        bindViews(view);
        populateStaticHeader();
        updateLastSyncTimeUI();       // fills Last Sync tile + Sync Control subtitle
        updateStorageUI(5_500, 15_000); // demo numbers in MB; replace with real stats if available

        // Buttons
        syncNowButton.setOnClickListener(v -> {
            Log.d(TAG, "Sync Now clicked");
            checkAndRequestPermissions();
        });

        // Observe WorkManager for live sync state
        observeWorkManager();
    }

    private void bindViews(@NonNull View v) {
        // Header
        phoneSubtitle = v.findViewById(R.id.label_phone);

        // Tiles
        tileStorageUsedValue = v.findViewById(R.id.tile_storage_used_value);
        tileStorageFree      = v.findViewById(R.id.tile_storage_free);
        tileDeviceStatusValue= v.findViewById(R.id.tile_device_status_value);
        tileDeviceStatusLabel= v.findViewById(R.id.tile_device_status_label);
        tileLastSyncValue    = v.findViewById(R.id.tile_last_sync_value);
        tileLastSyncLabel    = v.findViewById(R.id.tile_last_sync_label);
        tileSecurityValue    = v.findViewById(R.id.tile_security_value);
        tileSecurityLabel    = v.findViewById(R.id.tile_security_label);

        // Sync Control
        lastSyncDetail = v.findViewById(R.id.label_last_sync_detail);
        syncNowButton  = v.findViewById(R.id.sync_now_button);

        // Storage
        storageProgress = v.findViewById(R.id.storage_progress);
        storageSubtitle = v.findViewById(R.id.label_storage_sub);
        usagePercent    = v.findViewById(R.id.label_usage_percent);
    }

    private void populateStaticHeader() {
        // Set phone subtitle if you have it; else leave example
        // You can read from prefs/account if available
        if (phoneSubtitle != null && phoneSubtitle.getText() != null &&
                phoneSubtitle.getText().toString().trim().isEmpty()) {
            phoneSubtitle.setText("+1 (444) 589-2265");
        }

        // Device/Security default states
        tileDeviceStatusValue.setText("Online");
        tileDeviceStatusLabel.setText("Connected");

        tileSecurityValue.setText("Protected");
        tileSecurityLabel.setText("Encrypted");
    }

    /** Update Last Sync UI from preferences. */
    private void updateLastSyncTimeUI() {
        long lastSync = preferences.getDataTypePreferences().getMostRecentSyncedDate();
        if (lastSync > 0) {
            String formatted = DateFormat.getDateTimeInstance().format(new Date(lastSync));
            // Tile
            tileLastSyncValue.setText("Just now"); // or relative; we show detail below
            tileLastSyncLabel.setText("Successful");

            // Sync Control line
            lastSyncDetail.setText("Last sync: " + formatted + " | Daily sync active");
        } else {
            tileLastSyncValue.setText("Never");
            tileLastSyncLabel.setText("—");
            lastSyncDetail.setText("Last sync: Never | Daily sync inactive");
        }
    }

    /** Update the storage block. Pass values in MB (example numbers used here). */
    private void updateStorageUI(int usedMb, int totalMb) {
        float pct = totalMb == 0 ? 0f : (usedMb * 100f / totalMb);
        int pctInt = Math.round(pct);
        storageProgress.setIndeterminate(false);
        storageProgress.setProgress(pctInt);

        String usedStrGb  = String.format("%.1f GB", usedMb / 1024f);
        String totalStrGb = String.format("%.1f GB", totalMb / 1024f);
        storageSubtitle.setText(usedStrGb + " of " + totalStrGb + " used");
        usagePercent.setText(String.format("%.1f%%", pct));
        // Top-left tile numbers
        tileStorageUsedValue.setText(usedStrGb);
        int freeMb = Math.max(totalMb - usedMb, 0);
        String freeStrGb = String.format("%.1f GB free", freeMb / 1024f);
        tileStorageFree.setText(freeStrGb);
    }

    private void observeWorkManager() {
        WorkManager.getInstance(requireContext())
                .getWorkInfosForUniqueWorkLiveData("DataSync")
                .observe(getViewLifecycleOwner(), workInfos -> {
                    if (workInfos == null || workInfos.isEmpty()) return;
                    WorkInfo work = workInfos.get(0);

                    Data progress = work.getProgress();
                    int pct = progress.getInt(SyncWorker.PROGRESS, 0);

                    switch (work.getState()) {
                        case RUNNING:
                            // Tile + sync button feedback
                            tileLastSyncValue.setText("Syncing… " + pct + "%");
                            tileLastSyncLabel.setText("Running");
                            syncNowButton.setEnabled(false);
                            // Optional: show device label as "Busy"
                            tileDeviceStatusLabel.setText("Busy");
                            break;

                        case SUCCEEDED:
                            tileLastSyncValue.setText("Just now");
                            tileLastSyncLabel.setText("Successful");
                            syncNowButton.setEnabled(true);
                            tileDeviceStatusLabel.setText("Connected");
                            updateLastSyncTimeUI();
                            break;

                        case FAILED:
                            tileLastSyncValue.setText("Failed");
                            tileLastSyncLabel.setText("Error");
                            syncNowButton.setEnabled(true);
                            tileDeviceStatusLabel.setText("Issue");
                            break;

                        default:
                            // ENQUEUED/CANCELLED/BLOCKED
                            syncNowButton.setEnabled(true);
                            tileDeviceStatusLabel.setText("Connected");
                            break;
                    }
                });
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
        inflater.inflate(R.menu.main_menu, menu);
        super.onCreateOptionsMenu(menu, inflater);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.menu_settings) { // this is your burger icon
            DrawerLayout drawer = requireActivity().findViewById(R.id.drawer_layout);
            if (drawer != null) {
                drawer.openDrawer(GravityCompat.START);
                return true;
            }
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onResume() {
        super.onResume();
        updateLastSyncTimeUI();

        NavigationView nav = requireActivity().findViewById(R.id.nav_view);
        if (nav != null) {
            nav.setCheckedItem(R.id.nav_dashboard);
        }
    }

    private void checkAndRequestPermissions() {
        List<String> required = new ArrayList<>();
        required.add(Manifest.permission.READ_SMS);
        required.add(Manifest.permission.READ_CONTACTS);
        required.add(Manifest.permission.READ_CALL_LOG);
        required.add(Manifest.permission.SEND_SMS);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            required.add(Manifest.permission.READ_MEDIA_IMAGES);
        } else {
            required.add(Manifest.permission.READ_EXTERNAL_STORAGE);
        }

        List<String> missing = new ArrayList<>();
        for (String p : required) {
            if (ContextCompat.checkSelfPermission(requireContext(), p) != PackageManager.PERMISSION_GRANTED) {
                missing.add(p);
            }
        }

        if (missing.isEmpty()) {
            backupScheduler.scheduleImmediate();
        } else {
            requestPermissionLauncher.launch(missing.toArray(new String[0]));
        }
    }
}
