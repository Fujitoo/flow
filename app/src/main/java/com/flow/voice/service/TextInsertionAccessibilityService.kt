package com.flow.voice.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import com.flow.voice.util.SecureStorage

/**
 * Accessibility Service for inserting text at cursor position
 * and managing keyboard switching
 */
class TextInsertionAccessibilityService : AccessibilityService() {
    
    companion object {
        var isRunning: Boolean = false
            private set
        
        private var previousKeyboardId: String? = null
        
        /**
         * Save current keyboard ID for later restoration
         */
        fun saveCurrentKeyboard(context: Context) {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            val currentKeyboard = imm.currentInputMethodSubtype?.id
            previousKeyboardId = currentKeyboard
        }
        
        /**
         * Switch back to previous keyboard
         */
        fun switchToPreviousKeyboard(context: Context) {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                imm.switchToPreviousInputMethod(windowToken = null)
            } else {
                // Fallback for older devices
                val currentKeyboard = imm.currentInputMethodSubtype?.id
                if (previousKeyboardId != null && currentKeyboard != previousKeyboardId) {
                    imm.setInputMethod(previousKeyboardId!!)
                }
            }
        }
    }
    
    override fun onServiceConnected() {
        super.onServiceConnected()
        isRunning = true
        
        val info = AccessibilityServiceInfo().apply {
            eventTypes = AccessibilityEvent.TYPE_VIEW_FOCUSED or AccessibilityEvent.TYPE_VIEW_CLICKED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = AccessibilityServiceInfo.DEFAULT or
                    AccessibilityServiceInfo.FLAG_REQUEST_INPUT_METHOD or
                    AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            notificationTimeout = 100
        }
        serviceInfo = info
    }
    
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Event handling for future enhancements
    }
    
    override fun onInterrupt() {
        isRunning = false
    }
    
    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
    }
    
    /**
     * Insert text at the current cursor position
     */
    fun insertText(text: String): Boolean {
        val rootNode = rootInActiveWindow ?: return false
        
        // Check for secure fields (password, banking apps)
        if (isSecureField(rootNode)) {
            Toast.makeText(this, R.string.secure_field_detected, Toast.LENGTH_SHORT).show()
            return false
        }
        
        // Try to find the focused EditText
        val focusedNode = findFocusedEditText(rootNode)
        
        return if (focusedNode != null) {
            insertTextIntoNode(focusedNode, text)
        } else {
            // Fallback: Use clipboard method
            insertViaClipboard(text)
        }
    }
    
    /**
     * Check if the current field is secure (password, etc.)
     */
    private fun isSecureField(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        
        val info = node.inputType
        return (info and android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD) != 0 ||
               (info and android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD) != 0 ||
               (info and android.text.InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD) != 0 ||
               (info and android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD) != 0
    }
    
    /**
     * Find the currently focused EditText node
     */
    private fun findFocusedEditText(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null
        
        // Check if this node is an editable text field
        if (node.isEditable && node.isFocused) {
            return node
        }
        
        // Search children
        for (i in 0 until node.childCount) {
            val child = node.getChild(i)
            val result = findFocusedEditText(child)
            if (result != null) {
                return result
            }
        }
        
        return null
    }
    
    /**
     * Insert text directly into a node
     */
    private fun insertTextIntoNode(node: AccessibilityNodeInfo, text: String): Boolean {
        return try {
            val arguments = android.os.Bundle()
            arguments.putCharSequence(
                AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                text
            )
            node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
            true
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * Fallback method: Insert text via clipboard
     */
    private fun insertViaClipboard(text: String): Boolean {
        return try {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Flow Voice Text", text))
            Toast.makeText(this, "Text copied to clipboard. Paste manually.", Toast.LENGTH_LONG).show()
            true
        } catch (e: Exception) {
            false
        }
    }
}
