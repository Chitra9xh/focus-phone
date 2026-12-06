package com.focusfone

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.ArrayDeque
import java.util.LinkedHashSet

class BlockerService : AccessibilityService() {
    companion object {
        const val PREFS_NAME = "focus_fone"
        const val DEBUG_ENABLED_KEY = "debug_enabled"
        private const val VIEW_IDS_PREFIX = "view_ids_"
        private const val MAX_RECORDED_IDS = 200
        private const val BLOCK_DEBOUNCE_MS = 1_000L

        fun viewIdsKey(packageName: String) = VIEW_IDS_PREFIX + packageName
    }

    private val preferences by lazy {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
    }

    private var lastHomeActionAt = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val packageName = event.packageName?.toString() ?: return
        if (packageName != Rules.YOUTUBE_PACKAGE && packageName != Rules.INSTAGRAM_PACKAGE) return

        val activeRoot = rootInActiveWindow
        val root = if (activeRoot?.packageName?.toString() == packageName) {
            activeRoot
        } else {
            activeRoot?.recycle()
            event.source ?: return
        }
        if (root.packageName?.toString() != packageName) {
            root.recycle()
            return
        }

        val shouldBlock = try {
            containsBlockingView(packageName, root)
        } finally {
            root.recycle()
        }

        if (shouldBlock) {
            val now = SystemClock.elapsedRealtime()
            if (lastHomeActionAt == 0L || now - lastHomeActionAt >= BLOCK_DEBOUNCE_MS) {
                lastHomeActionAt = now
                performGlobalAction(GLOBAL_ACTION_HOME)
            }
        }
    }

    private fun containsBlockingView(
        packageName: String,
        root: AccessibilityNodeInfo
    ): Boolean {
        val recordIds = preferences.getBoolean(DEBUG_ENABLED_KEY, false)
        val recordedIds = if (recordIds) {
            LinkedHashSet(
                preferences.getString(viewIdsKey(packageName), "")
                    .lineSequence()
                    .filter { it.isNotBlank() }
                    .toList()
            )
        } else {
            LinkedHashSet()
        }
        var changed = false
        var matched = false
        val pending = ArrayDeque<AccessibilityNodeInfo>()
        pending.addLast(root)

        try {
            while (pending.isNotEmpty()) {
                val node = pending.removeFirst()
                try {
                    val viewId = node.viewIdResourceName
                    if (!viewId.isNullOrEmpty()) {
                        if (Rules.blocks(packageName, viewId)) matched = true
                        if (recordIds && recordedIds.add(viewId)) {
                            changed = true
                            if (recordedIds.size > MAX_RECORDED_IDS) {
                                recordedIds.remove(recordedIds.first())
                            }
                        }
                    }

                    for (index in 0 until node.childCount) {
                        node.getChild(index)?.let(pending::addLast)
                    }
                } finally {
                    if (node !== root) node.recycle()
                }
            }
        } finally {
            pending.forEach(AccessibilityNodeInfo::recycle)
        }

        if (changed) {
            preferences.edit()
                .putString(viewIdsKey(packageName), recordedIds.joinToString("\n"))
                .apply()
        }
        return matched
    }

    override fun onInterrupt() = Unit
}
