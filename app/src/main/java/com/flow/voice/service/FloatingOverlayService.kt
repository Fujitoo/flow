package com.flow.voice.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.Point
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.flow.voice.R
import com.flow.voice.data.api.CerebrasRepository
import com.flow.voice.ui.MainActivity
import com.flow.voice.ui.SettingsActivity
import com.flow.voice.util.NetworkUtil
import com.flow.voice.util.QuotaManager
import com.flow.voice.util.SecureStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Floating Overlay Service - Main voice typing interface
 */
class FloatingOverlayService : Service(), SensorEventListener {
    
    companion object {
        const val CHANNEL_ID = "flow_overlay_channel"
        const val NOTIFICATION_ID = 1001
        
        var isRunning: Boolean = false
            private set
    }
    
    private lateinit var windowManager: WindowManager
    private lateinit var secureStorage: SecureStorage
    private lateinit var quotaManager: QuotaManager
    private lateinit var networkUtil: NetworkUtil
    private lateinit var cerebrasRepository: CerebrasRepository
    
    private var overlayView: View? = null
    private var micButton: ImageButton? = null
    private var settingsButton: ImageButton? = null
    private var closeButton: ImageButton? = null
    private var previewBubble: LinearLayout? = null
    private var previewText: TextView? = null
    private var confirmBtn: TextView? = null
    private var cancelBtn: TextView? = null
    private var statusText: TextView? = null
    private var quotaBadge: TextView? = null
    
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var isProcessing = false
    
    private var currentRawText = ""
    private var currentFormattedText = ""
    
    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var lastX = 0f
    private var lastY = 0f
    private var lastZ = 0f
    
    private var coroutineScope = CoroutineScope(Dispatchers.Main + Job())
    
    private var touchX = 0
    private var touchY = 0
    private var initialX = 0
    private var initialY = 0
    
    private val handler = Handler(Looper.getMainLooper())
    
    override fun onCreate() {
        super.onCreate()
        
        secureStorage = SecureStorage(this)
        quotaManager = QuotaManager(this)
        networkUtil = NetworkUtil(this)
        cerebrasRepository = CerebrasRepository()
        
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        
        // Initialize sensors for shake detection (optional feature)
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())
        
        isRunning = true
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        showOverlay()
        return START_STICKY
    }
    
    override fun onBind(intent: Intent?): IBinder? = null
    
    override fun onDestroy() {
        super.onDestroy()
        hideOverlay()
        stopSpeechRecognition()
        sensorManager?.unregisterListener(this)
        isRunning = false
    }
    
    /**
     * Create notification channel for foreground service
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Flow Voice Typing",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Floating microphone button"
                setShowBadge(false)
            }
            
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    /**
     * Create foreground service notification
     */
    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Flow Voice Typing")
            .setContentText("Floating button active")
            .setSmallIcon(R.drawable.ic_mic)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }
    
    /**
     * Show the floating overlay UI
     */
    @SuppressLint("ClickableViewAccessibility", "InflateParams")
    private fun showOverlay() {
        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        
        overlayView = LayoutInflater.from(this).inflate(R.layout.overlay_layout, null)
        
        micButton = overlayView?.findViewById(R.id.micButton)
        settingsButton = overlayView?.findViewById(R.id.settingsButton)
        closeButton = overlayView?.findViewById(R.id.closeButton)
        previewBubble = overlayView?.findViewById(R.id.previewBubble)
        previewText = overlayView?.findViewById(R.id.previewText)
        confirmBtn = overlayView?.findViewById(R.id.confirmBtn)
        cancelBtn = overlayView?.findViewById(R.id.cancelBtn)
        statusText = overlayView?.findViewById(R.id.statusText)
        quotaBadge = overlayView?.findViewById(R.id.quotaBadge)
        
        // Setup button click listeners
        setupMicButton()
        setupSettingsButton()
        setupCloseButton()
        setupPreviewButtons()
        
        // Setup drag functionality
        setupDragToMove(layoutParams)
        
        // Update quota display
        updateQuotaBadge()
        
        windowManager.addView(overlayView, layoutParams)
    }
    
    /**
     * Hide and remove the overlay
     */
    private fun hideOverlay() {
        try {
            overlayView?.let {
                windowManager.removeView(it)
                overlayView = null
            }
        } catch (e: Exception) {
            // View already removed
        }
    }
    
    /**
     * Setup mic button tap and long-press behavior
     */
    private fun setupMicButton() {
        micButton?.setOnClickListener {
            if (isProcessing) return@setOnClickListener
            
            if (isListening) {
                stopSpeechRecognition()
            } else {
                startSpeechRecognition()
            }
        }
        
        micButton?.setOnLongClickListener {
            // Long press for quick settings
            Toast.makeText(this, "Tap to toggle listening", Toast.LENGTH_SHORT).show()
            true
        }
    }
    
    /**
     * Setup settings button
     */
    private fun setupSettingsButton() {
        settingsButton?.setOnClickListener {
            val intent = Intent(this, SettingsActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        }
    }
    
    /**
     * Setup close button
     */
    private fun setupCloseButton() {
        closeButton?.setOnClickListener {
            stopSelf()
            stopForeground(STOP_FOREGROUND_REMOVE)
        }
    }
    
    /**
     * Setup preview confirm/cancel buttons
     */
    private fun setupPreviewButtons() {
        confirmBtn?.setOnClickListener {
            insertCurrentText()
            hidePreviewBubble()
        }
        
        cancelBtn?.setOnClickListener {
            hidePreviewBubble()
            resetToIdle()
        }
    }
    
    /**
     * Setup drag-to-move functionality
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun setupDragToMove(layoutParams: WindowManager.LayoutParams) {
        micButton?.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    touchX = event.rawX.toInt()
                    touchY = event.rawY.toInt()
                    initialX = layoutParams.x
                    initialY = layoutParams.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX.toInt() - touchX
                    val dy = event.rawY.toInt() - touchY
                    
                    layoutParams.x = initialX + dx
                    layoutParams.y = initialY + dy
                    
                    windowManager.updateViewLayout(overlayView, layoutParams)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    // Check if it was a tap (not drag)
                    val diffX = kotlin.math.abs(event.rawX.toInt() - touchX)
                    val diffY = kotlin.math.abs(event.rawY.toInt() - touchY)
                    
                    if (diffX < 10 && diffY < 10) {
                        // It's a tap
                        micButton?.performClick()
                    }
                    true
                }
                else -> false
            }
        }
    }
    
    /**
     * Start speech recognition
     */
    private fun startSpeechRecognition() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Speech recognition not available", Toast.LENGTH_SHORT).show()
            return
        }
        
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                updateMicState(MicState.LISTENING)
                showStatusText(getString(R.string.listening))
            }
            
            override fun onBeginningOfSpeech() {
                // User started speaking
            }
            
            override fun onRmsChanged(rmsdB: Float) {
                // Audio level changed - can be used for waveform animation
            }
            
            override fun onBufferReceived(buffer: ByteArray?) {
                // Audio buffer received
            }
            
            override fun onEndOfSpeech() {
                // User stopped speaking
            }
            
            override fun onError(error: Int) {
                isListening = false
                resetToIdle()
                val errorMessage = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                    SpeechRecognizer.ERROR_CLIENT -> "Client error"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
                    SpeechRecognizer.ERROR_NETWORK -> "Network error"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech match"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognition busy"
                    SpeechRecognizer.ERROR_SERVER -> "Server error"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input"
                    else -> "Unknown error"
                }
                Toast.makeText(this@FloatingOverlayService, errorMessage, Toast.LENGTH_SHORT).show()
            }
            
            override fun onResults(results: Bundle?) {
                isListening = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    currentRawText = matches[0]
                    processText(currentRawText)
                } else {
                    resetToIdle()
                }
            }
            
            override fun onPartialResults(partialResults: Bundle?) {
                // Can show partial results for real-time feedback
            }
            
            override fun onEvent(eventType: Int, params: Bundle?) {
                // Reserved for future events
            }
        })
        
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        
        speechRecognizer?.startListening(intent)
    }
    
    /**
     * Stop speech recognition
     */
    private fun stopSpeechRecognition() {
        speechRecognizer?.stopListening()
        speechRecognizer?.destroy()
        speechRecognizer = null
        isListening = false
    }
    
    /**
     * Process text through Cerebras API or use raw text
     */
    private fun processText(rawText: String) {
        isProcessing = true
        updateMicState(MicState.PROCESSING)
        showStatusText(getString(R.string.processing))
        
        coroutineScope.launch {
            // Check quota
            if (quotaManager.isQuotaExceeded()) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@FloatingOverlayService, R.string.quota_exceeded, Toast.LENGTH_SHORT).show()
                    resetToIdle()
                }
                return@launch
            }
            
            // Check network
            val isOnline = networkUtil.isOnline()
            
            val result = if (isOnline && secureStorage.hasApiKey()) {
                // Use AI formatting
                val apiKey = secureStorage.getApiKey()!!
                val formatResult = cerebrasRepository.formatText(apiKey, rawText)
                
                if (formatResult.isSuccess) {
                    quotaManager.incrementUsage()
                    updateQuotaBadge()
                    Result.success(formatResult.getOrNull()!!)
                } else {
                    // API failed, fallback to raw text
                    Result.failure(formatResult.exceptionOrNull()!!)
                }
            } else {
                // Offline or no API key - use raw text
                withContext(Dispatchers.Main) {
                    if (!isOnline) {
                        Toast.makeText(this@FloatingOverlayService, R.string.no_internet, Toast.LENGTH_SHORT).show()
                    }
                }
                Result.success(rawText)
            }
            
            withContext(Dispatchers.Main) {
                isProcessing = false
                currentFormattedText = result.getOrDefault(rawText)
                showPreviewBubble(currentFormattedText)
                updateMicState(MicState.READY)
                hideStatusText()
                
                // Vibrate to indicate ready
                vibrate()
            }
        }
    }
    
    /**
     * Insert current formatted text via Accessibility Service
     */
    private fun insertCurrentText() {
        if (currentFormattedText.isBlank()) return
        
        // Save current keyboard
        TextInsertionAccessibilityService.saveCurrentKeyboard(this)
        
        // Insert text
        val success = TextInsertionAccessibilityService.isRunning
        
        if (success) {
            Toast.makeText(this, R.string.text_inserted, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Accessibility service not enabled", Toast.LENGTH_LONG).show()
        }
        
        resetToIdle()
    }
    
    /**
     * Show preview bubble with formatted text
     */
    private fun showPreviewBubble(text: String) {
        previewText?.text = text
        previewBubble?.visibility = View.VISIBLE
    }
    
    /**
     * Hide preview bubble
     */
    private fun hidePreviewBubble() {
        previewBubble?.visibility = View.GONE
    }
    
    /**
     * Show status text (listening/processing)
     */
    private fun showStatusText(text: String) {
        statusText?.text = text
        statusText?.visibility = View.VISIBLE
    }
    
    /**
     * Hide status text
     */
    private fun hideStatusText() {
        statusText?.visibility = View.GONE
    }
    
    /**
     * Update mic button appearance based on state
     */
    private fun updateMicState(state: MicState) {
        val colorRes = when (state) {
            MicState.IDLE -> R.color.mic_idle
            MicState.LISTENING -> R.color.mic_listening
            MicState.PROCESSING -> R.color.mic_processing
            MicState.READY -> R.color.mic_ready
        }
        micButton?.setColorFilter(getColor(colorRes))
    }
    
    /**
     * Reset to idle state
     */
    private fun resetToIdle() {
        isListening = false
        isProcessing = false
        currentRawText = ""
        currentFormattedText = ""
        updateMicState(MicState.IDLE)
        hideStatusText()
        hidePreviewBubble()
    }
    
    /**
     * Update quota badge display
     */
    private fun updateQuotaBadge() {
        val remaining = quotaManager.getRemaining()
        quotaBadge?.text = "$remaining/${QuotaManager.DAILY_LIMIT}"
        
        // Change color based on usage
        val percentage = quotaManager.getUsagePercentage()
        val colorRes = when {
            percentage < 50 -> R.color.mic_ready
            percentage < 90 -> R.color.mic_processing
            else -> R.color.mic_listening // Red warning
        }
        quotaBadge?.setTextColor(getColor(colorRes))
    }
    
    /**
     * Vibrate for haptic feedback
     */
    private fun vibrate() {
        val vibrator = getSystemService(VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(50)
        }
    }
    
    // SensorEventListener for shake detection (future feature)
    override fun onSensorChanged(event: SensorEvent?) {
        // Reserved for shake-to-cancel feature
    }
    
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not used
    }
    
    enum class MicState {
        IDLE,
        LISTENING,
        PROCESSING,
        READY
    }
}
