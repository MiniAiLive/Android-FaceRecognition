package com.miniai.recognition.test

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.miniai.recognition.MiniAiLive
import org.json.JSONObject
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Owns the MiniAiLive engine for the whole app.
 *
 * Every SDK call runs on [executor], one at a time, so screens never race each other.
 * The engine is opened once, on first use, and stays open for the life of the process.
 */
object Engine {
    enum class State { STARTING, READY, UNLICENSED, ERROR }

    val executor: ExecutorService = Executors.newSingleThreadExecutor { task ->
        Thread(task, "miniailive").apply { isDaemon = true }
    }

    @Volatile var state = State.STARTING
        private set
    @Volatile var message = ""
        private set
    @Volatile var levelName = "None"
        private set
    @Volatile var recognition = false
        private set
    @Volatile var liveness = false
        private set

    private val main = Handler(Looper.getMainLooper())
    private val listeners = CopyOnWriteArrayList<() -> Unit>()
    private var started = false

    @Synchronized
    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        executor.execute {
            try {
                MiniAiLive.open(app)
                if (BuiltInLicense.KEY.isNotBlank()) {
                    try {
                        MiniAiLive.activate(BuiltInLicense.KEY)
                    } catch (error: Exception) {
                        message = describe(error)
                    }
                }
                readLicense()
            } catch (error: Exception) {
                state = State.ERROR
                message = describe(error)
            }
            notifyListeners()
        }
    }

    /** Runs [task] on the engine thread after the engine has opened. */
    fun run(task: () -> Unit) {
        executor.execute(task)
    }

    fun addListener(listener: () -> Unit) {
        listeners.add(listener)
    }

    fun removeListener(listener: () -> Unit) {
        listeners.remove(listener)
    }

    private fun notifyListeners() {
        main.post { listeners.forEach { it() } }
    }

    private fun readLicense() {
        val json = try {
            JSONObject(MiniAiLive.licenseState())
        } catch (_: Exception) {
            JSONObject()
        }
        levelName = json.optString("levelName", "None")
        recognition = json.optBoolean("recognition", false)
        liveness = json.optBoolean("liveness", false)
        state = if (json.optBoolean("licensed", false)) State.READY else State.UNLICENSED
        if (state == State.READY) message = ""
        else if (message.isBlank()) message = "Add a MAI1. key to BuiltInLicense.KEY"
    }

    /** Short, human label for the license level. */
    fun capabilityLabel(): String = when {
        recognition && liveness -> "Recognition + Liveness"
        recognition -> "Recognition only"
        liveness -> "Liveness only"
        else -> "No capabilities"
    }

    /** Turns SDK error JSON into a sentence a user can act on. */
    fun describe(error: Throwable): String {
        val raw = error.message ?: return "Something went wrong."
        val json = try {
            JSONObject(raw)
        } catch (_: Exception) {
            return raw
        }
        return when (json.optString("error")) {
            "NOT_LICENSED" -> when (json.optString("capability")) {
                "liveness" -> "Your license does not include liveness detection."
                "recognition" -> "Your license does not include face recognition."
                else -> "This feature is not included in your license."
            }
            "NOT_OPEN" -> "The face engine is not ready yet."
            "LICENSE_REJECTED" -> "The license key was rejected for this app or device."
            "MODEL_NOT_LOADED" -> "A face model failed to load (${json.optString("model")})."
            "INFERENCE_FAILED" -> "Analysis failed. Please try another photo."
            "BAD_ARGUMENT" -> json.optString("message", "The input was not valid.")
            else -> json.optString("message", raw)
        }
    }
}
