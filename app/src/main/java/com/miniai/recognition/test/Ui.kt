package com.miniai.recognition.test

import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Locale

fun Context.dp(value: Float): Float = value * resources.displayMetrics.density
fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
fun Context.color(id: Int): Int = ContextCompat.getColor(this, id)

fun score(value: Float, digits: Int = 4): String = String.format(Locale.US, "%.${digits}f", value)
fun percent(value: Double): String = String.format(Locale.US, "%.0f%%", value * 100)

/**
 * Android 15+ draws apps edge to edge (and Android 16 removes the opt-out), so the screen's root
 * view is padded by the status bar, navigation bar, display cutout and keyboard.
 */
fun AppCompatActivity.applySystemBarInsets() {
    val root = findViewById<ViewGroup>(android.R.id.content).getChildAt(0) ?: return
    val left = root.paddingLeft
    val top = root.paddingTop
    val right = root.paddingRight
    val bottom = root.paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout() or
                WindowInsetsCompat.Type.ime(),
        )
        view.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom + bars.bottom)
        insets
    }
}

/** Wires the shared toolbar: back arrow and title. */
fun AppCompatActivity.setupToolbar(title: CharSequence) {
    findViewById<View>(R.id.toolbar_back).setOnClickListener { onBackPressedDispatcher.onBackPressed() }
    findViewById<TextView>(R.id.toolbar_title).text = title
}

/** Adds a key / value row (item_kv) to [parent]. */
fun addRow(parent: ViewGroup, key: String, value: String, valueColor: Int? = null) {
    val row = LayoutInflater.from(parent.context).inflate(R.layout.item_kv, parent, false)
    row.findViewById<TextView>(R.id.kv_key).text = key
    row.findViewById<TextView>(R.id.kv_value).apply {
        text = value
        if (valueColor != null) setTextColor(valueColor)
    }
    parent.addView(row)
}

/** Status chip: tinted pill, solid text. */
fun TextView.chip(text: String, color: Int, tint: Int) {
    this.text = text
    setTextColor(color)
    backgroundTintList = ColorStateList.valueOf(tint)
    visibility = View.VISIBLE
}
