package com.flow.voice.util

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * Secure storage using Android Keystore for API key encryption
 */
class SecureStorage(private val context: Context) {
    
    companion object {
        private const val PREFS_NAME = "secure_prefs"
        private const val KEY_ALIAS = "flow_master_key"
        private const val KEY_API_KEY = "cerebras_api_key"
    }
    
    private val masterKey: MasterKey by lazy {
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }
    
    private val encryptedPrefs by lazy {
        EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }
    
    /**
     * Save API key securely
     */
    fun saveApiKey(apiKey: String) {
        encryptedPrefs.edit().putString(KEY_API_KEY, apiKey).apply()
    }
    
    /**
     * Retrieve stored API key
     */
    fun getApiKey(): String? {
        return encryptedPrefs.getString(KEY_API_KEY, null)
    }
    
    /**
     * Check if API key exists
     */
    fun hasApiKey(): Boolean {
        return encryptedPrefs.contains(KEY_API_KEY)
    }
    
    /**
     * Delete stored API key
     */
    fun deleteApiKey() {
        encryptedPrefs.edit().remove(KEY_API_KEY).apply()
    }
}
