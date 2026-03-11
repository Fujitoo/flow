package com.flow.voice.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.flow.voice.R
import com.flow.voice.databinding.ActivitySettingsBinding
import com.flow.voice.util.QuotaManager
import com.flow.voice.util.SecureStorage

class SettingsActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivitySettingsBinding
    private lateinit var secureStorage: SecureStorage
    private lateinit var quotaManager: QuotaManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        secureStorage = SecureStorage(this)
        quotaManager = QuotaManager(this)
        
        setupUI()
    }
    
    override fun onResume() {
        super.onResume()
        updateQuotaDisplay()
    }
    
    private fun setupUI() {
        // Load existing API key (masked)
        if (secureStorage.hasApiKey()) {
            binding.apiKeyInput.setText("••••••••••••••••")
        }
        
        // Save API key button
        binding.saveApiKeyBtn.setOnClickListener {
            val apiKey = binding.apiKeyInput.text.toString().trim()
            if (apiKey.isNotEmpty() && apiKey != "••••••••••••••••") {
                secureStorage.saveApiKey(apiKey)
                Toast.makeText(this, R.string.api_key_saved, Toast.LENGTH_SHORT).show()
                binding.apiKeyInput.setText("••••••••••••••••")
            } else if (apiKey.isEmpty()) {
                Toast.makeText(this, "Please enter a valid API key", Toast.LENGTH_SHORT).show()
            }
        }
        
        // Offline mode switch
        binding.offlineModeSwitch.isChecked = true // Default enabled
        
        // Update quota display
        updateQuotaDisplay()
    }
    
    private fun updateQuotaDisplay() {
        val remaining = quotaManager.getRemaining()
        val used = quotaManager.getUsed()
        binding.quotaText.text = getString(R.string.quota_remaining, remaining, QuotaManager.DAILY_LIMIT)
    }
}
