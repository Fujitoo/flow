package com.flow.voice.util

import android.content.Context
import android.content.SharedPreferences
import java.util.Calendar

/**
 * Manages daily API quota tracking
 */
class QuotaManager(private val context: Context) {
    
    companion object {
        private const val PREFS_NAME = "quota_prefs"
        private const val KEY_COUNT = "api_call_count"
        private const val KEY_DATE = "last_reset_date"
        const val DAILY_LIMIT = 1000
    }
    
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    
    /**
     * Get remaining quota for today
     */
    fun getRemaining(): Int {
        resetIfNewDay()
        val used = prefs.getInt(KEY_COUNT, 0)
        return maxOf(0, DAILY_LIMIT - used)
    }
    
    /**
     * Get used quota count
     */
    fun getUsed(): Int {
        resetIfNewDay()
        return prefs.getInt(KEY_COUNT, 0)
    }
    
    /**
     * Increment usage counter
     * @return true if successful, false if quota exceeded
     */
    fun incrementUsage(): Boolean {
        resetIfNewDay()
        val used = prefs.getInt(KEY_COUNT, 0)
        if (used >= DAILY_LIMIT) {
            return false
        }
        prefs.edit().putInt(KEY_COUNT, used + 1).apply()
        return true
    }
    
    /**
     * Check if quota is exceeded
     */
    fun isQuotaExceeded(): Boolean {
        resetIfNewDay()
        return prefs.getInt(KEY_COUNT, 0) >= DAILY_LIMIT
    }
    
    /**
     * Get usage as percentage (0-100)
     */
    fun getUsagePercentage(): Int {
        resetIfNewDay()
        val used = prefs.getInt(KEY_COUNT, 0)
        return (used * 100) / DAILY_LIMIT
    }
    
    /**
     * Reset counter if it's a new day
     */
    private fun resetIfNewDay() {
        val calendar = Calendar.getInstance()
        val today = "${calendar.get(Calendar.YEAR)}-${calendar.get(Calendar.MONTH)}-${calendar.get(Calendar.DAY_OF_MONTH)}"
        val lastDate = prefs.getString(KEY_DATE, null)
        
        if (lastDate != today) {
            prefs.edit()
                .putString(KEY_DATE, today)
                .putInt(KEY_COUNT, 0)
                .apply()
        }
    }
    
    /**
     * Manual reset (for testing)
     */
    fun resetQuota() {
        prefs.edit()
            .putString(KEY_DATE, null)
            .putInt(KEY_COUNT, 0)
            .apply()
    }
}
