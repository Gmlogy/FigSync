package com.zegoggles.smssync.activity.fragments;

import android.os.Bundle;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.preference.DropDownPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SwitchPreferenceCompat;

import com.zegoggles.smssync.R;

public class FindMyPhoneFragment extends PreferenceFragmentCompat {

    private SwitchPreferenceCompat pEnabled, pShare, pNetwork, pLast;
    private Preference pStatus;
    private DropDownPreference pAlert;

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.find_my_phone_prefs, rootKey);

        pEnabled = findPreference("fmp_enabled");
        pShare   = findPreference("fmp_share_location");
        pNetwork = findPreference("fmp_find_my_network");
        pLast    = findPreference("fmp_send_last_location");
        pStatus  = findPreference("fmp_status");
        pAlert   = findPreference("fmp_alert_sound");

        // initial chip + enable/disable state
        boolean enabled = pEnabled != null && pEnabled.isChecked();
        updateStatusChip(enabled);
        setDependentsEnabled(enabled);

        if (pEnabled != null) {
            pEnabled.setOnPreferenceChangeListener((pref, newVal) -> {
                boolean on = (Boolean) newVal;
                setDependentsEnabled(on);
                updateStatusChip(on);
                return true;
            });
        }
    }


    private void setDependentsEnabled(boolean enabled) {
        if (pShare != null)   pShare.setEnabled(enabled);
        if (pNetwork != null) pNetwork.setEnabled(enabled);
        if (pLast != null)    pLast.setEnabled(enabled);
        if (pAlert != null)   pAlert.setEnabled(enabled);
    }

    private void updateStatusChip(boolean on) {
        if (pStatus == null) return;
        int green = ContextCompat.getColor(requireContext(), R.color.b44_green);
        int onSurface = ContextCompat.getColor(requireContext(), R.color.b44_on_surface);

        String text = on ? "Protection Active" : "Protection Off";
        SpannableString s = new SpannableString(text);
        s.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), 0, s.length(), 0);
        s.setSpan(new ForegroundColorSpan(on ? green : onSurface), 0, s.length(), 0);
        pStatus.setTitle(s);
    }

    @Override public void onResume() {
        super.onResume();
        // Use the same toolbar already attached in MainActivity
        androidx.appcompat.widget.Toolbar tb =
                requireActivity().findViewById(R.id.toolbar);
        if (tb != null) {
            tb.setTitle("Find My Phone");
            tb.setSubtitle("Configure how your Fig phone can be located when lost");
        }
    }

}
