package com.zegoggles.smssync.ui.pref;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;
import com.zegoggles.smssync.R;

public class ActionRowPreference extends Preference {
    public interface Listener {
        void onExportAll();
        void onDeleteAll();
        void onSave();
    }

    private Listener listener;

    public ActionRowPreference(Context c, AttributeSet a) { super(c, a); }
    public ActionRowPreference(Context c) { super(c); }

    public void setListener(Listener l) { listener = l; }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);

        View export = holder.findViewById(R.id.btn_export_all);
        View delete = holder.findViewById(R.id.btn_delete_all);
        View save   = holder.findViewById(R.id.btn_save);

        if (export != null) export.setOnClickListener(v -> { if (listener != null) listener.onExportAll(); });
        if (delete != null) delete.setOnClickListener(v -> { if (listener != null) listener.onDeleteAll(); });
        if (save   != null) save.setOnClickListener(v -> { if (listener != null) listener.onSave(); });
    }
}
