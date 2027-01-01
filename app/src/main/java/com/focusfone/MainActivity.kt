package com.focusfone

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var consentStatus: TextView
    private lateinit var allowAccess: Button
    private lateinit var declineAccess: Button
    private lateinit var debugToggle: CheckBox
    private lateinit var debugOutput: TextView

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

        content.addView(TextView(this).apply {
            setText(R.string.accessibility_disclosure)
            textSize = 16f
        })
        consentStatus = TextView(this).apply {
            setPadding(0, dp(12), 0, dp(8))
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        content.addView(consentStatus)
        allowAccess = Button(this).apply {
            setOnClickListener {
                if (!hasConsent()) {
                    // Recording requires a separate opt-in, including on upgrades.
                    preferences.edit()
                        .putBoolean(BlockerService.CONSENT_KEY, true)
                        .putBoolean(BlockerService.DEBUG_ENABLED_KEY, false)
                        .apply()
                    renderConsent()
                }
                openAccessibilitySettings()
            }
        }
        content.addView(allowAccess)
        declineAccess = Button(this).apply {
            setOnClickListener {
                preferences.edit()
                    .remove(BlockerService.CONSENT_KEY)
                    .remove(BlockerService.DEBUG_ENABLED_KEY)
                    .remove(BlockerService.viewIdsKey(Rules.YOUTUBE_PACKAGE))
                    .remove(BlockerService.viewIdsKey(Rules.INSTAGRAM_PACKAGE))
                    .apply()
                renderConsent()
                Toast.makeText(this@MainActivity, R.string.consent_declined, Toast.LENGTH_SHORT).show()
            }
        }
        content.addView(declineAccess)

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

        debugToggle = CheckBox(this).apply {
            text = "Record view IDs (debug)"
            setOnClickListener {
                if (!hasConsent()) return@setOnClickListener
                preferences.edit()
                    .putBoolean(BlockerService.DEBUG_ENABLED_KEY, isChecked)
                    .apply()
                renderDebugIds()
            }
        }
        content.addView(debugToggle)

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
    }

    override fun onResume() {
        super.onResume()
        renderConsent()
    }

    private fun hasConsent() = preferences.getBoolean(BlockerService.CONSENT_KEY, false)

    private fun renderConsent() {
        val agreed = hasConsent()
        consentStatus.setText(if (agreed) R.string.consent_given else R.string.consent_required)
        allowAccess.setText(if (agreed) R.string.open_settings else R.string.agree_and_open)
        declineAccess.setText(if (agreed) R.string.withdraw_consent else R.string.decline)
        debugToggle.isEnabled = agreed
        debugToggle.isChecked = agreed && preferences.getBoolean(BlockerService.DEBUG_ENABLED_KEY, false)
        renderDebugIds()
    }

    private fun openAccessibilitySettings() {
        try {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } catch (_: ActivityNotFoundException) {
            consentStatus.setText(R.string.settings_unavailable)
        } catch (_: SecurityException) {
            consentStatus.setText(R.string.settings_unavailable)
        }
    }

    private fun renderDebugIds() {
        if (!hasConsent()) {
            debugOutput.text = ""
            return
        }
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
