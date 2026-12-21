package com.miniai.recognition.test

import android.content.ClipData
import android.content.ClipboardManager
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.slider.Slider
import com.google.android.material.textfield.TextInputEditText
import com.miniai.recognition.MiniAiLive
import java.util.Locale

/** Editable match / liveness scores and license details. Changes save immediately. */
class SettingsActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private var deviceCode = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        applySystemBarInsets()
        Engine.start(this)
        prefs = Prefs(this)
        setupToolbar(getString(R.string.settings_title))

        bindScore(
            card = findViewById(R.id.match_card),
            title = getString(R.string.match_score),
            description = getString(R.string.match_score_desc),
            min = Prefs.MATCH_MIN, max = Prefs.MATCH_MAX, defaultValue = Prefs.DEFAULT_MATCH,
            digits = 4, step = 0f,
            read = { prefs.matchThreshold },
            write = { prefs.matchThreshold = it },
        )
        bindScore(
            card = findViewById(R.id.liveness_card),
            title = getString(R.string.liveness_score),
            description = getString(R.string.liveness_score_desc),
            min = Prefs.LIVENESS_MIN, max = Prefs.LIVENESS_MAX, defaultValue = Prefs.DEFAULT_LIVENESS,
            digits = 4, step = 0f,
            read = { prefs.livenessThreshold },
            write = { prefs.livenessThreshold = it },
        )
        bindScore(
            card = findViewById(R.id.frames_card),
            title = getString(R.string.liveness_frames),
            description = getString(R.string.liveness_frames_desc),
            min = Prefs.FRAMES_MIN.toFloat(), max = Prefs.FRAMES_MAX.toFloat(),
            defaultValue = Prefs.DEFAULT_FRAMES.toFloat(),
            digits = 0, step = 1f,
            read = { prefs.livenessFrames.toFloat() },
            write = { prefs.livenessFrames = Math.round(it) },
        )

        findViewById<MaterialButton>(R.id.btn_copy).setOnClickListener {
            if (deviceCode.isBlank()) return@setOnClickListener
            val clipboard = getSystemService(ClipboardManager::class.java)
            clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.device_code), deviceCode))
            Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
        }
        showLicense()
    }

    /**
     * One score card: number field + slider, kept in sync. Values outside [min, max] are rejected
     * with an inline message instead of being silently changed.
     */
    private fun bindScore(
        card: View,
        title: String,
        description: String,
        min: Float,
        max: Float,
        defaultValue: Float,
        digits: Int,
        step: Float,
        read: () -> Float,
        write: (Float) -> Unit,
    ) {
        val input = card.findViewById<TextInputEditText>(R.id.th_input)
        val slider = card.findViewById<Slider>(R.id.th_slider)
        val note = card.findViewById<TextView>(R.id.th_error)
        val format = { value: Float -> String.format(Locale.US, "%.${digits}f", value) }
        val defaultNote = getString(R.string.default_value, format(defaultValue))

        card.findViewById<TextView>(R.id.th_title).text = title
        card.findViewById<TextView>(R.id.th_desc).text = description
        if (digits == 0) input.inputType = EditorInfo.TYPE_CLASS_NUMBER

        slider.valueFrom = min
        slider.valueTo = max
        slider.stepSize = step
        val start = read().coerceIn(min, max)
        slider.value = start
        input.setText(format(start))
        note.text = defaultNote

        fun showOk() {
            note.text = defaultNote
            note.setTextColor(color(R.color.text_muted))
        }

        fun apply(value: Float, fromSlider: Boolean) {
            write(value)
            if (!fromSlider) slider.value = if (step > 0f) Math.round(value).toFloat() else value
            if (fromSlider || !input.hasFocus()) input.setText(format(value))
            showOk()
        }

        slider.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                input.clearFocus()
                apply(value, true)
            }
        }

        fun commit() {
            val parsed = input.text?.toString()?.trim()?.replace(',', '.')?.toFloatOrNull()
            if (parsed == null || parsed < min || parsed > max) {
                note.text = getString(R.string.score_range_error, format(min), format(max))
                note.setTextColor(color(R.color.danger))
                return
            }
            apply(parsed, false)
            input.setText(format(parsed))
        }

        input.setOnEditorActionListener { view, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                commit()
                view.clearFocus()
                val keyboard = getSystemService(android.view.inputmethod.InputMethodManager::class.java)
                keyboard.hideSoftInputFromWindow(view.windowToken, 0)
            }
            false
        }
        input.setOnFocusChangeListener { _, hasFocus -> if (!hasFocus) commit() }

        card.findViewById<MaterialButton>(R.id.th_reset).setOnClickListener {
            input.clearFocus()
            apply(defaultValue, true)
            slider.value = defaultValue
        }
    }

    private fun showLicense() {
        val value = findViewById<TextView>(R.id.license_value)
        val dot = findViewById<View>(R.id.license_dot)
        val caps = findViewById<android.widget.LinearLayout>(R.id.license_caps)
        val code = findViewById<TextView>(R.id.device_code)
        code.text = "…"
        Engine.run {
            val device = try {
                MiniAiLive.deviceCode(this)
            } catch (error: Exception) {
                Engine.describe(error)
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                deviceCode = device
                code.text = device
                val (label, tone) = when (Engine.state) {
                    Engine.State.READY -> Engine.levelName to R.color.success
                    Engine.State.STARTING -> getString(R.string.status_starting) to R.color.warning
                    Engine.State.UNLICENSED -> getString(R.string.status_unlicensed) to R.color.danger
                    Engine.State.ERROR -> getString(R.string.status_error) to R.color.danger
                }
                value.text = label
                dot.backgroundTintList = ColorStateList.valueOf(color(tone))
                caps.removeAllViews()
                val yes = color(R.color.success)
                val no = color(R.color.danger)
                addRow(caps, "Face recognition", if (Engine.recognition) "Included" else "Not included", if (Engine.recognition) yes else no)
                addRow(caps, "Liveness detection", if (Engine.liveness) "Included" else "Not included", if (Engine.liveness) yes else no)
                if (Engine.message.isNotBlank()) addRow(caps, "Note", Engine.message)
            }
        }
    }
}
