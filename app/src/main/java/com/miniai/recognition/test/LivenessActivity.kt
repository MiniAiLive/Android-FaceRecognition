package com.miniai.recognition.test

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.miniai.recognition.MiniAiLive
import org.json.JSONObject

/**
 * Live-camera liveness check. Liveness always runs on the live camera, never on a saved photo.
 *
 * Each frame: locate faces → require one well-placed face → screenPresentation. Scores from
 * consecutive good frames are averaged; any bad frame restarts the count. The average is compared
 * with the liveness score set in Settings.
 */
class LivenessActivity : AppCompatActivity() {

    private enum class Hint { STARTING, FIND, ONE, CLOSER, FARTHER, CENTER, HOLD }

    private lateinit var previewView: PreviewView
    private lateinit var frozen: ImageView
    private lateinit var overlay: FaceOverlayView
    private lateinit var title: TextView
    private lateinit var body: TextView
    private lateinit var progress: LinearProgressIndicator
    private lateinit var verdictIcon: ImageView
    private lateinit var rows: LinearLayout
    private lateinit var actions: View
    private lateinit var flip: View

    private var provider: ProcessCameraProvider? = null
    private var lensFacing = CameraSelector.LENS_FACING_FRONT

    // Touched only on the engine thread.
    private val scores = ArrayList<Float>()

    @Volatile private var finished = false
    @Volatile private var threshold = Prefs.DEFAULT_LIVENESS
    @Volatile private var framesNeeded = Prefs.DEFAULT_FRAMES
    @Volatile private var mirror = true

    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startCamera() else {
            Toast.makeText(this, R.string.camera_permission_needed, Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private val onEngineChange: () -> Unit = { checkEngine() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_liveness)
        applySystemBarInsets()
        Engine.start(this)
        previewView = findViewById(R.id.preview)
        frozen = findViewById(R.id.frozen)
        overlay = findViewById(R.id.overlay)
        title = findViewById(R.id.live_title)
        body = findViewById(R.id.live_body)
        progress = findViewById(R.id.live_progress)
        verdictIcon = findViewById(R.id.verdict_icon)
        rows = findViewById(R.id.live_rows)
        actions = findViewById(R.id.live_actions)
        flip = findViewById(R.id.cam_flip)

        overlay.guideCenterY = 0.36f
        findViewById<TextView>(R.id.cam_title).setText(R.string.liveness_title)
        findViewById<View>(R.id.cam_close).setOnClickListener { finish() }
        findViewById<View>(R.id.btn_done).setOnClickListener { finish() }
        findViewById<View>(R.id.btn_again).setOnClickListener { restart() }
        flip.setOnClickListener {
            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                CameraSelector.LENS_FACING_BACK
            } else {
                CameraSelector.LENS_FACING_FRONT
            }
            restart()
        }

        val prefs = Prefs(this)
        threshold = prefs.livenessThreshold
        framesNeeded = prefs.livenessFrames
        showHint(Hint.STARTING, 0)

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else {
            permission.launch(Manifest.permission.CAMERA)
        }
    }

    override fun onStart() {
        super.onStart()
        Engine.addListener(onEngineChange)
        checkEngine()
    }

    override fun onStop() {
        Engine.removeListener(onEngineChange)
        super.onStop()
    }

    private fun checkEngine() {
        if (finished) return
        when (Engine.state) {
            Engine.State.STARTING -> showHint(Hint.STARTING, 0)
            Engine.State.READY -> if (!Engine.liveness) {
                showError("Your license does not include liveness detection.")
            }
            else -> showError(Engine.message.ifBlank { getString(R.string.status_unlicensed) })
        }
    }

    // ---- Camera ---------------------------------------------------------------------------

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            provider = try {
                future.get()
            } catch (_: Exception) {
                null
            }
            bind()
        }, ContextCompat.getMainExecutor(this))
    }

    private fun bind() {
        val cameras = provider ?: return showError(getString(R.string.camera_failed))
        val hasFront = runCatching { cameras.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) }.getOrDefault(false)
        val hasBack = runCatching { cameras.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) }.getOrDefault(false)
        if (lensFacing == CameraSelector.LENS_FACING_FRONT && !hasFront) lensFacing = CameraSelector.LENS_FACING_BACK
        if (lensFacing == CameraSelector.LENS_FACING_BACK && !hasBack) lensFacing = CameraSelector.LENS_FACING_FRONT
        flip.visibility = if (hasFront && hasBack) View.VISIBLE else View.INVISIBLE
        mirror = lensFacing == CameraSelector.LENS_FACING_FRONT

        val ratio = ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .build()
        val preview = Preview.Builder().setResolutionSelector(ratio).build()
        preview.setSurfaceProvider(previewView.surfaceProvider)
        val analysis = ImageAnalysis.Builder()
            .setResolutionSelector(ratio)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
            .build()
        analysis.setAnalyzer(Engine.executor) { image -> analyze(image) }
        try {
            cameras.unbindAll()
            cameras.bindToLifecycle(this, CameraSelector.Builder().requireLensFacing(lensFacing).build(), preview, analysis)
        } catch (_: Exception) {
            showError(getString(R.string.camera_failed))
        }
    }

    // ---- Analysis (engine thread) ---------------------------------------------------------

    private fun analyze(image: ImageProxy) {
        try {
            if (finished || Engine.state != Engine.State.READY || !Engine.liveness) return
            val rotation = image.imageInfo.rotationDegrees
            val frame = MiniAiLive.Image.fromNv21(image.toNv21(), image.width, image.height, rotation)
            val uprightWidth = if (rotation % 180 == 0) image.width else image.height
            val uprightHeight = if (rotation % 180 == 0) image.height else image.width
            val faces = MiniAiLive.locateFaces(frame)
            val boxes = faces.map { it.box }
            val mirrored = mirror

            val hint = when {
                faces.isEmpty() -> Hint.FIND
                faces.size > 1 -> Hint.ONE
                else -> placement(faces[0].box, uprightWidth, uprightHeight)
            }
            if (hint != null) {
                scores.clear()
                runOnUiThread { if (!finished) { showFaces(boxes, uprightWidth, uprightHeight, mirrored); showHint(hint, 0) } }
                return
            }

            val box = faces[0].box
            val result = JSONObject(MiniAiLive.screenPresentation(frame, box))
            scores.add(result.optDouble("score", 0.0).toFloat())
            val count = scores.size
            val needed = framesNeeded
            if (count >= needed) {
                finished = true
                val mean = scores.average().toFloat()
                scores.clear()
                runOnUiThread { showFaces(boxes, uprightWidth, uprightHeight, mirrored); showVerdict(mean, count) }
            } else {
                runOnUiThread {
                    if (!finished) {
                        showFaces(boxes, uprightWidth, uprightHeight, mirrored)
                        showHint(Hint.HOLD, count * 100 / needed)
                    }
                }
            }
        } catch (error: Exception) {
            finished = true
            val text = Engine.describe(error)
            runOnUiThread { showError(text) }
        } finally {
            image.close()
        }
    }

    /** Null when the face is well placed; otherwise what the user should change. */
    private fun placement(box: MiniAiLive.Box, width: Int, height: Int): Hint? {
        val size = box.width / width
        val cx = (box.left + box.width / 2f) / width
        val cy = (box.top + box.height / 2f) / height
        return when {
            // The preview crops the 4:3 frame to the screen, so only about the middle 60% of the
            // frame width is visible on a tall phone. Sizes and centering are judged against that.
            size < 0.22f -> Hint.CLOSER
            size > 0.60f -> Hint.FARTHER
            cx < 0.25f || cx > 0.75f || cy < 0.18f || cy > 0.72f -> Hint.CENTER
            else -> null
        }
    }

    // ---- UI -------------------------------------------------------------------------------

    private fun showFaces(boxes: List<MiniAiLive.Box>, width: Int, height: Int, mirrored: Boolean) {
        overlay.setFaces(boxes, width, height, mirrored)
    }

    private fun showHint(hint: Hint, percentDone: Int) {
        val text = when (hint) {
            Hint.STARTING -> "Starting the face engine…"
            Hint.FIND -> getString(R.string.liveness_hint_find)
            Hint.ONE -> getString(R.string.liveness_hint_one)
            Hint.CLOSER -> getString(R.string.liveness_hint_closer)
            Hint.FARTHER -> getString(R.string.liveness_hint_farther)
            Hint.CENTER -> getString(R.string.liveness_hint_center)
            Hint.HOLD -> getString(R.string.liveness_hint_hold)
        }
        val tone = color(if (hint == Hint.HOLD) R.color.accent else R.color.text_secondary)
        title.text = text
        title.setTextColor(color(R.color.text))
        body.text = if (hint == Hint.HOLD) {
            "Checking for a real, live face. Keep your face steady in the frame."
        } else {
            "Use good light, look at the camera and remove sunglasses or hats."
        }
        verdictIcon.visibility = View.GONE
        rows.visibility = View.GONE
        actions.visibility = View.GONE
        progress.visibility = View.VISIBLE
        progress.setIndicatorColor(tone)
        progress.setProgressCompat(percentDone, true)
        overlay.accent = tone
        overlay.progress = percentDone / 100f
    }

    private fun showVerdict(mean: Float, frames: Int) {
        val live = mean >= threshold
        val tone = color(if (live) R.color.success else R.color.danger)
        previewView.bitmap?.let {
            frozen.setImageBitmap(it)
            frozen.visibility = View.VISIBLE
        }
        provider?.unbindAll()

        verdictIcon.setImageResource(if (live) R.drawable.ic_check_circle else R.drawable.ic_x_circle)
        verdictIcon.imageTintList = ColorStateList.valueOf(tone)
        verdictIcon.visibility = View.VISIBLE
        title.setText(if (live) R.string.liveness_live else R.string.liveness_spoof)
        title.setTextColor(tone)
        body.text = if (live) {
            "A real person was in front of the camera."
        } else {
            "This looks like a photo, a screen or a mask. Try again with a real face."
        }
        progress.setIndicatorColor(tone)
        progress.setProgressCompat(100, true)
        overlay.accent = tone
        overlay.progress = 1f

        rows.removeAllViews()
        addRow(rows, "Liveness score", score(mean), tone)
        addRow(rows, "Required score", score(threshold))
        addRow(rows, "Frames averaged", frames.toString())
        rows.visibility = View.VISIBLE
        actions.visibility = View.VISIBLE
    }

    private fun showError(message: String) {
        finished = true
        provider?.unbindAll()
        overlay.clearFaces()
        overlay.progress = 0f
        verdictIcon.setImageResource(R.drawable.ic_info)
        verdictIcon.imageTintList = ColorStateList.valueOf(color(R.color.warning))
        verdictIcon.visibility = View.VISIBLE
        title.text = "Liveness unavailable"
        title.setTextColor(color(R.color.text))
        body.text = message
        progress.visibility = View.GONE
        rows.visibility = View.GONE
        actions.visibility = View.VISIBLE
    }

    private fun restart() {
        val prefs = Prefs(this)
        threshold = prefs.livenessThreshold
        framesNeeded = prefs.livenessFrames
        frozen.visibility = View.GONE
        frozen.setImageDrawable(null)
        overlay.clearFaces()
        // Scores belong to the engine thread; clear them there, behind any frame still in flight.
        Engine.run { scores.clear() }
        finished = false
        showHint(Hint.FIND, 0)
        if (provider != null) bind() else startCamera()
        checkEngine()
    }
}
