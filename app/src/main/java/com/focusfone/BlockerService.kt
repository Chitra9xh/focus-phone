package com.focusfone

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.ArrayDeque

class BlockerService : AccessibilityService() {
    companion object {
        const val PREFS_NAME = "focus_fone"
        const val DEBUG_ENABLED_KEY = "debug_enabled"
        private const val MAX_RECORDED_IDS = 200
        private const val BLOCK_DEBOUNCE_MS = 1_000L

        fun viewIdsKey(packageName: String) = "view_ids_$packageName"
    }

    private val preferences by lazy { getSharedPreferences(PREFS_NAME, MODE_PRIVATE) }
    private var lastHomeActionAt = 0L
    private var lastBlockedWindow = -1

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val packageName = event.packageName?.toString() ?: return
        if (Rules.playerIds(packageName).isEmpty()) return
        inspectPlayer(packageName)
    }

    private fun inspectPlayer(expectedPackage: String) {
        val root = rootInActiveWindow ?: return
        try {
            if (root.packageName?.toString() != expectedPackage) return
            val elapsed = SystemClock.elapsedRealtime() - lastHomeActionAt
            if (lastBlockedWindow == root.windowId && elapsed < BLOCK_DEBOUNCE_MS) return

            if (preferences.getBoolean(DEBUG_ENABLED_KEY, false)) recordIds(expectedPackage, root)
            val visible = Rules.playerIds(expectedPackage).any { id ->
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
