package com.focusfone

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import java.util.ArrayDeque

class BlockerService : AccessibilityService() {
    companion object {
        var connected: BlockerService? = null
            private set

        const val PREFS_NAME = "focus_fone"
        const val DEBUG_ENABLED_KEY = "debug_enabled"
        private const val MAX_RECORDED_IDS = 200
        private const val BLOCK_DEBOUNCE_MS = 1_000L

        fun viewIdsKey(packageName: String) = "view_ids_$packageName"
    }

    private val preferences by lazy { getSharedPreferences(PREFS_NAME, MODE_PRIVATE) }
    private var lastHomeActionAt = 0L
    private var lastBlockedWindow = -1

    private val handler = Handler(Looper.getMainLooper())
    private var requestedAt = 0L
    private var deadline = 0L
    private val expiry = Runnable { refreshAccess() }
    private var blackScreen: View? = null
    private val dismissQuote = Runnable { hideBlackScreen() }
    private var pattern = ""
    private var presses = ""
    private val clockChanges = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) {
                hideBlackScreen()
                return
            }
            if (intent.action != Intent.ACTION_SCREEN_ON) deadline = 0L
            refreshAccess()
        }
    }

    override fun onServiceConnected() {
        if (connected !== this) {
            registerReceiver(clockChanges, IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            })
            connected = this
        }
        refreshAccess()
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
        if (connected !== this) return
        hideBlackScreen()
        connected = null
        handler.removeCallbacks(expiry)
        unregisterReceiver(clockChanges)
        deadline = 0L
    }

    fun cancelAccess() {
        deadline = 0L
        refreshAccess()
    }

    fun requestAccess(end: Long, minutes: Int): String {
        val now = SystemClock.elapsedRealtime()
        if (deadline > now) return "Access is already pending or active."
        if (end - now <= Access.WAIT_MS) return "Too little time remains in this window."
        requestedAt = now
        deadline = Access.sessionEnd(now, end, minutes)
        refreshAccess()
        return "Access starts in five minutes and lasts up to $minutes minutes, within this window."
    }

    private fun refreshAccess() {
        handler.removeCallbacks(expiry)
        val left = deadline - SystemClock.elapsedRealtime()
        if (left > 0) handler.postDelayed(expiry, left)
        else inspectPlayer()
    }

    private fun showQuote() {
        if (blackScreen != null) return
        val quote = preferences.getString("quote", "").orEmpty()
        if (quote.isBlank()) return
        val view = TextView(this).apply {
            text = quote
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            val margin = (32 * resources.displayMetrics.density).toInt()
            setPadding(margin, margin, margin, margin)
            setAutoSizeTextTypeUniformWithConfiguration(12, 28, 1, TypedValue.COMPLEX_UNIT_SP)
        }
        if (showOverlay(view)) view.postDelayed(dismissQuote, 5_000L)
    }

    fun showBlackScreen(): Boolean {
        if (blackScreen != null) return true
        val configured = preferences.getString("volume_pattern", "").orEmpty()
        if (!Rules.validPattern(configured)) return false
        val info = serviceInfo ?: return false
        val view = View(this).apply {
            contentDescription = "Black screen. Enter your volume pattern to exit."
        }
        if (!showOverlay(view)) return false
        pattern = configured
        presses = ""
        info.flags = info.flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
        setServiceInfo(info)
        return true
    }

    private fun showOverlay(view: View): Boolean {
        view.setBackgroundColor(Color.BLACK)
        view.isClickable = true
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
            return false
        }
        blackScreen = view
        return true
    }

    private fun hideBlackScreen() {
        val view = blackScreen ?: return
        blackScreen = null
        view.removeCallbacks(dismissQuote)
        (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(view)
        if (pattern.isEmpty()) return
        pattern = ""
        val info = serviceInfo ?: return
        info.flags = info.flags and AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS.inv()
        setServiceInfo(info)
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (pattern.isEmpty()) return false
        val key = when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> 'U'
            KeyEvent.KEYCODE_VOLUME_DOWN -> 'D'
            else -> return false
        }
        if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
            presses = Rules.nextPress(presses, key, pattern)
            if (presses == pattern) hideBlackScreen()
        }
        return true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val packageName = event.packageName?.toString() ?: return
        if (Rules.playerIds(packageName).isEmpty()) return
        inspectPlayer(packageName)
    }

    private fun inspectPlayer(expectedPackage: String? = null) {
        if (Access.allowed(SystemClock.elapsedRealtime(), requestedAt, deadline)) return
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
