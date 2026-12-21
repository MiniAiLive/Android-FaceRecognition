package com.miniai.recognition.test

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** Landing screen: brand header, hero image, and one full-width card per feature. No bottom navigation. */
class HomeActivity : AppCompatActivity() {

    private data class Feature(val icon: Int, val title: Int, val description: Int, val open: () -> Unit)

    private val onEngineChange: () -> Unit = { showStatus() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)
        applySystemBarInsets()
        Engine.start(this)

        val features = listOf(
            Feature(R.drawable.ic_feature_people, R.string.feature_people, R.string.feature_people_desc) {
                startActivity(Intent(this, PeopleActivity::class.java))
            },
            Feature(R.drawable.ic_feature_identify, R.string.feature_identify, R.string.feature_identify_desc) {
                startActivity(CaptureActivity.intent(this, CaptureActivity.MODE_IDENTIFY))
            },
            Feature(R.drawable.ic_feature_liveness, R.string.feature_liveness, R.string.feature_liveness_desc) {
                startActivity(Intent(this, LivenessActivity::class.java))
            },
            Feature(R.drawable.ic_feature_attribute, R.string.feature_attribute, R.string.feature_attribute_desc) {
                startActivity(CaptureActivity.intent(this, CaptureActivity.MODE_ATTRIBUTE))
            },
            Feature(R.drawable.ic_feature_settings, R.string.feature_settings, R.string.feature_settings_desc) {
                startActivity(Intent(this, SettingsActivity::class.java))
            },
        )

        val host = findViewById<LinearLayout>(R.id.features)
        val inflater = LayoutInflater.from(this)
        for (feature in features) {
            val card = inflater.inflate(R.layout.item_feature, host, false)
            card.findViewById<ImageView>(R.id.feature_icon).setImageResource(feature.icon)
            card.findViewById<TextView>(R.id.feature_title).setText(feature.title)
            card.findViewById<TextView>(R.id.feature_desc).setText(feature.description)
            card.contentDescription = getString(feature.title)
            card.setOnClickListener { feature.open() }
            host.addView(card)
        }

        findViewById<TextView>(R.id.footer).text = getString(R.string.powered_by, BuildConfig.VERSION_NAME)
        findViewById<View>(R.id.status_chip).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    override fun onStart() {
        super.onStart()
        Engine.addListener(onEngineChange)
        showStatus()
    }

    override fun onStop() {
        Engine.removeListener(onEngineChange)
        super.onStop()
    }

    private fun showStatus() {
        val (label, tone) = when (Engine.state) {
            Engine.State.STARTING -> getString(R.string.status_starting) to R.color.warning
            Engine.State.READY -> getString(R.string.status_ready) to R.color.success
            Engine.State.UNLICENSED -> getString(R.string.status_unlicensed) to R.color.danger
            Engine.State.ERROR -> getString(R.string.status_error) to R.color.danger
        }
        findViewById<TextView>(R.id.status_text).text = label
        findViewById<View>(R.id.status_dot).backgroundTintList = ColorStateList.valueOf(color(tone))
    }
}
