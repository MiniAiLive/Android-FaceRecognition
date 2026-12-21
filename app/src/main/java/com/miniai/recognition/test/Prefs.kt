package com.miniai.recognition.test

import android.content.Context
import com.miniai.recognition.MiniAiLive

/** User-editable decision scores. Read by Recognition and Liveness at the moment they decide. */
class Prefs(context: Context) {
    private val store = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var matchThreshold: Float
        get() = store.getFloat(KEY_MATCH, DEFAULT_MATCH).coerceIn(MATCH_MIN, MATCH_MAX)
        set(value) = store.edit().putFloat(KEY_MATCH, value.coerceIn(MATCH_MIN, MATCH_MAX)).apply()

    var livenessThreshold: Float
        get() = store.getFloat(KEY_LIVENESS, DEFAULT_LIVENESS).coerceIn(LIVENESS_MIN, LIVENESS_MAX)
        set(value) = store.edit().putFloat(KEY_LIVENESS, value.coerceIn(LIVENESS_MIN, LIVENESS_MAX)).apply()

    var livenessFrames: Int
        get() = store.getInt(KEY_FRAMES, DEFAULT_FRAMES).coerceIn(FRAMES_MIN, FRAMES_MAX)
        set(value) = store.edit().putInt(KEY_FRAMES, value.coerceIn(FRAMES_MIN, FRAMES_MAX)).apply()

    companion object {
        private const val KEY_MATCH = "match_threshold"
        private const val KEY_LIVENESS = "liveness_threshold"
        private const val KEY_FRAMES = "liveness_frames"

        val DEFAULT_MATCH: Float = MiniAiLive.MATCH_THRESHOLD
        const val MATCH_MIN = 0.30f
        const val MATCH_MAX = 0.99f

        val DEFAULT_LIVENESS: Float = MiniAiLive.SCREEN_THRESHOLD
        const val LIVENESS_MIN = 0.10f
        const val LIVENESS_MAX = 0.99f

        const val DEFAULT_FRAMES = 10
        const val FRAMES_MIN = 3
        const val FRAMES_MAX = 30
    }
}
