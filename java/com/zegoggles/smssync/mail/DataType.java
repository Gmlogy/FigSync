package com.zegoggles.smssync.mail;

import android.content.Context;
import android.os.Build;
import androidx.core.content.ContextCompat;
import com.zegoggles.smssync.R;

import java.util.HashSet;
import java.util.Set;

import static android.Manifest.permission.READ_CALL_LOG;
import static android.Manifest.permission.READ_CONTACTS;
import static android.Manifest.permission.READ_SMS;
import static android.content.pm.PackageManager.PERMISSION_DENIED;

public enum DataType {
    SMS     (R.string.sms,     R.string.sms_with_field,  PreferenceKeys.IMAP_FOLDER,         Defaults.SMS_FOLDER,     PreferenceKeys.BACKUP_SMS,      Defaults.SMS_BACKUP_ENABLED,     PreferenceKeys.RESTORE_SMS,     Defaults.SMS_RESTORE_ENABLED,     PreferenceKeys.MAX_SYNCED_DATE_SMS, new String[]{READ_SMS, READ_CONTACTS}),
    MMS     (R.string.mms,     R.string.mms_with_field,  PreferenceKeys.IMAP_FOLDER,         Defaults.SMS_FOLDER,     PreferenceKeys.BACKUP_MMS,      Defaults.MMS_BACKUP_ENABLED,     null,                           Defaults.MMS_RESTORE_ENABLED,     PreferenceKeys.MAX_SYNCED_DATE_MMS, new String[]{READ_SMS, READ_CONTACTS}),
    CALLLOG (R.string.calllog, R.string.call_with_field, PreferenceKeys.IMAP_FOLDER_CALLLOG, Defaults.CALLLOG_FOLDER, PreferenceKeys.BACKUP_CALLLOG,  Defaults.CALLLOG_BACKUP_ENABLED, PreferenceKeys.RESTORE_CALLLOG, Defaults.CALLLOG_RESTORE_ENABLED, PreferenceKeys.MAX_SYNCED_DATE_CALLLOG,
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN ? new String[]{ READ_CONTACTS, READ_CALL_LOG } : new String[]{ READ_CONTACTS }
    ),
    CONTACTS(R.string.contacts, R.string.contacts_with_field, PreferenceKeys.IMAP_FOLDER_CONTACTS, Defaults.CONTACTS_FOLDER, PreferenceKeys.BACKUP_CONTACTS, Defaults.CONTACTS_BACKUP_ENABLED, null, false, PreferenceKeys.MAX_SYNCED_DATE_CONTACTS, new String[]{READ_CONTACTS}),
    PHOTOS(R.string.photos, R.string.photos_with_field, PreferenceKeys.IMAP_FOLDER_PHOTOS, Defaults.PHOTOS_FOLDER, PreferenceKeys.BACKUP_PHOTOS, Defaults.PHOTOS_BACKUP_ENABLED, null, false, PreferenceKeys.MAX_SYNCED_DATE_PHOTOS, new String[]{
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ? "android.permission.READ_MEDIA_IMAGES" : "android.permission.READ_EXTERNAL_STORAGE"
    });

    public final int resId;
    public final int withField;
    public final String backupEnabledPreference;
    public final String restoreEnabledPreference;
    public final String folderPreference;
    public final String defaultFolder;
    public final boolean backupEnabledByDefault;
    public final boolean restoreEnabledByDefault;
    public final String maxSyncedPreference;
    public final String[] requiredPermissions;

    DataType(int resId,
             int withField,
             String folderPreference,
             String defaultFolder,
             String backupEnabledPreference,
             boolean backupEnabledByDefault,
             String restoreEnabledPreference,
             boolean restoreEnabledByDefault,
             String maxSyncedPreference,
             String[] requiredPermissions) {
        this.resId = resId;
        this.withField = withField;
        this.folderPreference = folderPreference;
        this.defaultFolder = defaultFolder;
        this.backupEnabledPreference = backupEnabledPreference;
        this.backupEnabledByDefault = backupEnabledByDefault;
        this.restoreEnabledPreference = restoreEnabledPreference;
        this.restoreEnabledByDefault = restoreEnabledByDefault;
        this.maxSyncedPreference = maxSyncedPreference;
        this.requiredPermissions = requiredPermissions;
    }

    public Set<String> checkPermissions(Context context) {
        Set<String> missing = new HashSet<String>();
        for (String permission : requiredPermissions) {
            if (ContextCompat.checkSelfPermission(context, permission) == PERMISSION_DENIED) {
                missing.add(permission);
            }
        }
        return missing;
    }

    public static class PreferenceKeys {
        static final String IMAP_FOLDER = "imap_folder";
        static final String IMAP_FOLDER_CALLLOG = "imap_folder_calllog";
        static final String IMAP_FOLDER_CONTACTS = "imap_folder_contacts";
        static final String IMAP_FOLDER_PHOTOS = "imap_folder_photos";

        static final String BACKUP_SMS = "backup_sms";
        static final String BACKUP_MMS = "backup_mms";
        static final String BACKUP_CALLLOG = "backup_calllog";
        static final String BACKUP_CONTACTS = "backup_contacts";
        static final String BACKUP_PHOTOS = "backup_photos";

        static final String RESTORE_SMS = "restore_sms";
        static final String RESTORE_CALLLOG = "restore_calllog";

        static final String MAX_SYNCED_DATE_SMS = "max_synced_date";
        static final String MAX_SYNCED_DATE_MMS = "max_synced_date_mms";
        static final String MAX_SYNCED_DATE_CALLLOG = "max_synced_date_calllog";
        static final String MAX_SYNCED_DATE_CONTACTS = "max_synced_date_contacts";
        static final String MAX_SYNCED_DATE_PHOTOS = "max_synced_date_photos";


        private PreferenceKeys() {}
    }

    public static class Defaults {
        public static final long   MAX_SYNCED_DATE = -1;
        static final String SMS_FOLDER     = "SMS";
        static final String CALLLOG_FOLDER = "Call log";
        static final String CONTACTS_FOLDER = "Contacts";
        static final String PHOTOS_FOLDER = "Photos";

        static final boolean SMS_BACKUP_ENABLED       = true;
        static final boolean MMS_BACKUP_ENABLED       = true;
        static final boolean CALLLOG_BACKUP_ENABLED   = false;
        static final boolean CONTACTS_BACKUP_ENABLED = true;
        static final boolean PHOTOS_BACKUP_ENABLED = true;

        static final boolean SMS_RESTORE_ENABLED      = true;
        static final boolean MMS_RESTORE_ENABLED      = false;
        static final boolean CALLLOG_RESTORE_ENABLED  = true;

        private Defaults() {}
    }
}