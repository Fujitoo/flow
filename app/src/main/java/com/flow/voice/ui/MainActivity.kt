package com.flow.voice.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.flow.voice.R
import com.flow.voice.databinding.ActivityMainBinding
import com.flow.voice.service.FloatingOverlayService
import com.flow.voice.service.TextInsertionAccessibilityService

class MainActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityMainBinding
    
    private val overlayPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (Settings.canDrawOverlays(this)) {
            startFloatingService()
        } else {
            Toast.makeText(this, R.string.permission_overlay_required, Toast.LENGTH_LONG).show()
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupButtons()
        updateStatus()
    }
    
    override fun onResume() {
        super.onResume()
        updateStatus()
    }
    
    private fun setupButtons() {
        binding.startServiceBtn.setOnClickListener {
            checkPermissionsAndStart()
        }
        
        binding.settingsBtn.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }
    
    private fun checkPermissionsAndStart() {
        // Check overlay permission
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            overlayPermissionLauncher.launch(intent)
            return
        }
        
        // Check accessibility service
        if (!TextInsertionAccessibilityService.isRunning) {
            Toast.makeText(this, R.string.permission_accessibility_required, Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            return
        }
        
        startFloatingService()
    }
    
    private fun startFloatingService() {
        val intent = Intent(this, FloatingOverlayService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        updateStatus()
        Toast.makeText(this, "Floating button started", Toast.LENGTH_SHORT).show()
    }
    
    private fun stopFloatingService() {
        val intent = Intent(this, FloatingOverlayService::class.java)
        stopService(intent)
        updateStatus()
        Toast.makeText(this, "Service stopped", Toast.LENGTH_SHORT).show()
    }
    
    private fun updateStatus() {
        val overlayRunning = FloatingOverlayService.isRunning
        val accessibilityRunning = TextInsertionAccessibilityService.isRunning
        
        binding.statusText.text = buildString {
            appendLine("Overlay: ${if (overlayRunning) "Running" else "Stopped"}")
            appendLine("Accessibility: ${if (accessibilityRunning) "Enabled" else "Disabled"}")
        }
        
        binding.startServiceBtn.text = if (overlayRunning) {
            getString(R.string.stop_service)
        } else {
            getString(R.string.start_service)
        }
        
        binding.startServiceBtn.setOnClickListener {
            if (overlayRunning) {
                stopFloatingService()
            } else {
                checkPermissionsAndStart()
            }
        }
    }
}
