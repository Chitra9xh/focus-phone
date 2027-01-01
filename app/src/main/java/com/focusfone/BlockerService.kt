package com.focusfone

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Color
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import java.util.ArrayDeque

class BlockerService : AccessibilityService() {
    companion object {
        const val PREFS_NAME = "focus_fone"
        const val CONSENT_KEY = "accessibility_consent_v1"
        const val DEBUG_ENABLED_KEY = "debug_enabled"
        private const val MAX_RECORDED_IDS = 200
        private const val BLOCK_DEBOUNCE_MS = 1_000L

        fun viewIdsKey(packageName: String) = "view_ids_$packageName"
    }

    private val preferences by lazy { getSharedPreferences(PREFS_NAME, MODE_PRIVATE) }
    private val consentListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if ((key == CONSENT_KEY || key == null) && !hasConsent()) {
            disconnect()
            disableSelf()
        }
    }

    private fun hasConsent() = preferences.getBoolean(CONSENT_KEY, false)

    private var lastHomeActionAt = 0L
    private var lastBlockedWindow = -1

    private var quoteView: TextView? = null
    private val dismissQuote = Runnable { hideQuote() }
    private var screenOffRegistered = false
    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            hideQuote()
        }
    }

    override fun onServiceConnected() {
        // Android can bind the service directly, including after an app update.
        if (!hasConsent()) {
            disableSelf()
            return
        }
        preferences.registerOnSharedPreferenceChangeListener(consentListener)
        if (!screenOffRegistered) {
            registerReceiver(screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF))
            screenOffRegistered = true
        }
        inspectPlayer()
    }

    override fun onUnbind(intent: Intent): Boolean {
        disconnect()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        disconnect()
        super.onDestroy()
    }

    private fun disconnect() {
        preferences.unregisterOnSharedPreferenceChangeListener(consentListener)
        hideQuote()
        if (screenOffRegistered) {
            unregisterReceiver(screenOff)
            screenOffRegistered = false
        }
    }

    private fun showQuote() {
        if (quoteView != null) return
        val quote = preferences.getString("quote", "").orEmpty()
        if (quote.isBlank()) return
        val view = TextView(this).apply {
            text = quote
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.BLACK)
            isClickable = true
            val margin = (32 * resources.displayMetrics.density).toInt()
            setPadding(margin, margin, margin, margin)
            setAutoSizeTextTypeUniformWithConfiguration(12, 28, 1, TypedValue.COMPLEX_UNIT_SP)
        }
        val params = WindowManager.LayoutParams().apply {
            type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
            width = WindowManager.LayoutParams.MATCH_PARENT
            height = WindowManager.LayoutParams.MATCH_PARENT
        }
        val manager = getSystemService(WINDOW_SERVICE) as WindowManager
        try {
            manager.addView(view, params)
        } catch (_: WindowManager.BadTokenException) {
            return
        }
        quoteView = view
        view.postDelayed(dismissQuote, 5_000L)
    }

    private fun hideQuote() {
        val view = quoteView ?: return
        quoteView = null
        view.removeCallbacks(dismissQuote)
        (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(view)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!hasConsent()) return
        val packageName = event.packageName?.toString() ?: return
        if (Rules.playerIds(packageName).isEmpty()) return
        inspectPlayer(packageName)
    }

    private fun inspectPlayer(expectedPackage: String? = null) {
        val root = rootInActiveWindow ?: return
        try {
            val packageName = root.packageName?.toString() ?: return
            if (expectedPackage != null && packageName != expectedPackage) return
            val ids = Rules.playerIds(packageName)
            if (ids.isEmpty()) return
            val elapsed = SystemClock.elapsedRealtime() - lastHomeActionAt
            if (lastBlockedWindow == root.windowId && elapsed < BLOCK_DEBOUNCE_MS) return

            if (preferences.getBoolean(DEBUG_ENABLED_KEY, false)) recordIds(packageName, root)
            val visible = ids.any { id ->
                val nodes = root.findAccessibilityNodeInfosByViewId(id)
                try {
                    nodes.any { it.isVisibleToUser }
                } finally {
                    nodes.forEach { it.recycle() }
                }
            }
            if (visible && performGlobalAction(GLOBAL_ACTION_HOME)) {
                lastBlockedWindow = root.windowId
                lastHomeActionAt = SystemClock.elapsedRealtime()
                showQuote()
            }
        } finally {
            root.recycle()
        }
    }

    private fun recordIds(packageName: String, root: AccessibilityNodeInfo) {
        val key = viewIdsKey(packageName)
        val ids = preferences.getString(key, "").orEmpty()
            .lineSequence().filter { it.isNotBlank() }.toCollection(LinkedHashSet())
        val pending = ArrayDeque<AccessibilityNodeInfo>()
        pending.add(root)
        var changed = false
        try {
            while (pending.isNotEmpty()) {
                val node = pending.removeFirst()
                try {
                    val id = node.viewIdResourceName
                    if (!id.isNullOrEmpty() && ids.add(id)) {
                        changed = true
                        if (ids.size > MAX_RECORDED_IDS) ids.remove(ids.first())
                    }
                    for (index in 0 until node.childCount) {
                        node.getChild(index)?.let(pending::addLast)
                    }
                } finally {
                    if (node !== root) node.recycle()
                }
            }
        } finally {
            pending.forEach { it.recycle() }
        }
        if (changed) preferences.edit().putString(key, ids.joinToString("\n")).apply()
    }

    override fun onInterrupt() = Unit
}
