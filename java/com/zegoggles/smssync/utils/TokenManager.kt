package com.zegoggles.smssync.utils

import android.content.Context
// ADD THESE THREE IMPORT STATEMENTS
import androidx.security.crypto.EncryptedSharedPreferences
//import androidx.security.crypto.MasterKey
import androidx.security.crypto.MasterKeys


// Securely stores and retrieves the user's ID token.
object TokenManager {
    private const val PREF_NAME = "FigAuthPreferences"
    private const val KEY_ID_TOKEN = "id_token"

    private fun getEncryptedSharedPreferences(context: Context): EncryptedSharedPreferences {
        // Corrected the MasterKeys usage
        val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)

        return EncryptedSharedPreferences.create(
            PREF_NAME,
            masterKeyAlias,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        ) as EncryptedSharedPreferences
    }

    fun saveToken(context: Context, token: String) {
        with(getEncryptedSharedPreferences(context).edit()) {
            putString(KEY_ID_TOKEN, token)
            apply()
        }
    }

    fun getToken(context: Context): String? {
        // Corrected the implementation for getToken
        return getEncryptedSharedPreferences(context).getString(KEY_ID_TOKEN, null)
    }

    fun clearToken(context: Context) {
        with(getEncryptedSharedPreferences(context).edit()) {
            remove(KEY_ID_TOKEN)
            apply()
        }
    }
}