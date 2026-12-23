package com.focusfone

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var debugOutput: TextView
    private lateinit var windows: EditText
    private lateinit var password: EditText
    private lateinit var status: TextView
    private var checking = false

    private val preferences by lazy {
        getSharedPreferences(BlockerService.PREFS_NAME, MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }

        content.addView(TextView(this).apply {
            text = "Focus Fone"
            textSize = 28f
        })

        content.addView(TextView(this).apply {
            text = "Blocks YouTube Shorts and Instagram Reels by returning to Home."
            textSize = 16f
            setPadding(0, dp(12), 0, dp(16))
        })

        content.addView(Button(this).apply {
            text = "Open Accessibility settings"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        })

        content.addView(TextView(this).apply {
            text = "Disabling the accessibility service or uninstalling the app is your responsibility. No tamper protection exists."
            textSize = 14f
            setPadding(0, dp(16), 0, dp(8))
        })

        content.addView(TextView(this).apply {
            text = "Android 13+: for a sideloaded app, open App info → ⋮ → Allow restricted settings before enabling the service."
            textSize = 14f
            setPadding(0, dp(8), 0, dp(16))
        })

        content.addView(TextView(this).apply {
            text = "Daily windows (24-hour local time, separated by commas)"
        })
        windows = EditText(this).apply {
            hint = "12:00-12:30, 19:00-20:00"
            setSingleLine()
            setText(preferences.getString("windows", ""))
        }
        content.addView(windows)
        password = EditText(this).apply {
            hint = "Friend’s password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            isSaveEnabled = false
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
        }
        content.addView(password)
        content.addView(Button(this).apply {
            text = "Save daily windows"
            setOnClickListener { saveWindows() }
        })
        status = TextView(this).apply {
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            text = if (preferences.contains("verifier")) "A password is required to change windows."
                else "Have your friend set the password when saving the first schedule."
        }
        content.addView(status)

        content.addView(CheckBox(this).apply {
            text = "Record view IDs (debug)"
            isChecked = preferences.getBoolean(BlockerService.DEBUG_ENABLED_KEY, false)
            setOnCheckedChangeListener { _, enabled ->
                preferences.edit()
                    .putBoolean(BlockerService.DEBUG_ENABLED_KEY, enabled)
                    .apply()
                renderDebugIds()
            }
        })

        content.addView(TextView(this).apply {
            text = "Recorded view IDs (last 200 unique IDs per app):"
            textSize = 16f
            setPadding(0, dp(16), 0, dp(8))
        })

        debugOutput = TextView(this).apply {
            textSize = 12f
            setTextIsSelectable(true)
        }
        content.addView(debugOutput)

        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true
            addView(content)
        })
        renderDebugIds()
    }

    override fun onResume() {
        super.onResume()
        if (::debugOutput.isInitialized) renderDebugIds()
    }

    private fun saveWindows() {
        val schedule = windows.text.toString().trim()
        if (!Access.valid(schedule)) {
            status.text = "Use separate HH:mm-HH:mm windows, each longer than five minutes."
            return
        }
        authenticate { verifier ->
            preferences.edit().putString("windows", schedule).putString("verifier", verifier).apply()
            status.text = "Daily windows saved."
        }
    }

    private fun authenticate(verified: (String) -> Unit) {
        if (checking) return
        if (password.text.isBlank()) {
            status.text = "Ask your friend to enter the password."
            return
        }
        val saved = preferences.getString("verifier", null)
        val secret = CharArray(password.length()) { password.text[it] }
        password.text.clear()
        checking = true
        status.text = "Checking password…"
        Thread {
            val result = try {
                when {
                    saved == null -> Access.create(secret)
                    Access.matches(secret, saved) -> saved
                    else -> ""
                }
            } catch (_: java.security.GeneralSecurityException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            } finally {
                secret.fill(0.toChar())
            }
            runOnUiThread {
                checking = false
                if (isFinishing || isDestroyed) return@runOnUiThread
                when {
                    result == null -> status.text = "Could not check the password."
                    result.isEmpty() -> status.text = "Incorrect password."
                    saved != preferences.getString("verifier", null) -> status.text = "Try again."
                    else -> verified(result)
                }
            }
        }.start()
    }

    private fun renderDebugIds() {
        val youtubeIds = preferences.getString(BlockerService.viewIdsKey(Rules.YOUTUBE_PACKAGE), "")
            .orEmpty()
        val instagramIds = preferences.getString(BlockerService.viewIdsKey(Rules.INSTAGRAM_PACKAGE), "")
            .orEmpty()
        debugOutput.text = buildString {
            appendLine("YouTube")
            appendLine(youtubeIds.ifBlank { "(no IDs recorded)" })
            appendLine()
            appendLine("Instagram")
            append(instagramIds.ifBlank { "(no IDs recorded)" })
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
