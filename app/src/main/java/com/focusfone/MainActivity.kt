package com.focusfone

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.time.ZonedDateTime

class MainActivity : Activity() {
    private lateinit var debugOutput: TextView
    private lateinit var windows: EditText
    private lateinit var duration: EditText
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
        duration = EditText(this).apply {
            hint = "Session length in minutes"
            inputType = InputType.TYPE_CLASS_NUMBER
            val minutes = preferences.getInt("minutes", 0)
            if (minutes > 0) setText(minutes.toString())
        }
        content.addView(duration)
        password = EditText(this).apply {
            hint = "Friend’s password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            isSaveEnabled = false
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
        }
        content.addView(password)
        content.addView(Button(this).apply {
            text = "Save windows and session length"
            setOnClickListener { saveWindows() }
        })
        status = TextView(this).apply {
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            text = if (preferences.contains("verifier")) "A password is required to change windows."
                else "Have your friend set the password when saving the first schedule."
        }
        content.addView(Button(this).apply {
            text = "Request access after five minutes"
            setOnClickListener { requestAccess() }
        })
        content.addView(status)

        val quote = EditText(this).apply {
            hint = "Optional quote after blocking"
            setText(preferences.getString("quote", ""))
        }
        content.addView(quote)
        content.addView(Button(this).apply {
            text = "Save quote"
            setOnClickListener {
                val value = quote.text.toString().trim()
                preferences.edit().putString("quote", value).apply()
                val message = if (value.isEmpty()) "Quote off" else "Quote saved"
                Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
            }
        })

        content.addView(TextView(this).apply {
            text = "Black screen exit pattern. U = volume up, D = volume down."
            setPadding(0, dp(16), 0, 0)
        })
        val pattern = EditText(this).apply {
            hint = "UUDD"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
            setText(preferences.getString("volume_pattern", ""))
        }
        content.addView(pattern)
        content.addView(Button(this).apply {
            text = "Save volume pattern"
            setOnClickListener {
                val value = pattern.text.toString().trim().uppercase()
                if (Rules.validPattern(value)) {
                    preferences.edit().putString("volume_pattern", value).apply()
                    pattern.error = null
                    pattern.setText(value)
                    Toast.makeText(this@MainActivity, "Pattern saved", Toast.LENGTH_SHORT).show()
                } else {
                    pattern.error = "Use only U and D."
                }
            }
        })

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

    override fun onStop() {
        password.text.clear()
        super.onStop()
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
        val minutes = duration.text.toString().toIntOrNull()
        if (minutes == null || minutes < 1) {
            duration.error = "Enter a positive whole number of minutes."
            return
        }
        authenticate { verifier ->
            if (windows.text.toString().trim() != schedule || duration.text.toString().toIntOrNull() != minutes) {
                status.text = "Settings changed. Save again."
                return@authenticate
            }
            preferences.edit().putString("windows", schedule)
                .putInt("minutes", minutes).putString("verifier", verifier).apply()
            BlockerService.connected?.cancelAccess()
            status.text = "Windows and session length saved."
        }
    }

    private fun requestAccess() {
        val schedule = preferences.getString("windows", "").orEmpty()
        val minutes = preferences.getInt("minutes", 0)
        if (!preferences.contains("verifier") || schedule.isEmpty() || minutes < 1) {
            status.text = "Save your windows and session length with your friend first."
            return
        }
        if (windows.text.toString().trim() != schedule || duration.text.toString().toIntOrNull() != minutes) {
            status.text = "Save changes before requesting access."
            return
        }
        val now = SystemClock.elapsedRealtime()
        val remaining = Access.remaining(schedule, ZonedDateTime.now())
        if (remaining <= Access.WAIT_MS) {
            status.text = "Request inside a window with more than five minutes left."
            return
        }
        authenticate {
            val left = Access.remaining(schedule, ZonedDateTime.now())
            val end = minOf(now + remaining, SystemClock.elapsedRealtime() + left)
            status.text = when {
                preferences.getString("windows", null) != schedule ||
                    preferences.getInt("minutes", 0) != minutes -> "Settings changed. Try again."
                else -> BlockerService.connected?.requestAccess(end, minutes)
                    ?: "Enable the accessibility service first."
            }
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
