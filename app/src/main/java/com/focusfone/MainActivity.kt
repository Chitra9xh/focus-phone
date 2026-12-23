package com.focusfone

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.EditText
import android.widget.Button
import android.widget.Toast
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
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

    override fun onResume() {
        super.onResume()
        if (::debugOutput.isInitialized) renderDebugIds()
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
