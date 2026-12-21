package com.miniai.recognition.test

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Full-screen in-app camera. Takes one photo, lets the user retake or accept it,
 * and returns the saved JPEG path in [RESULT_PATH].
 */
class CameraActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_TITLE = "title"
        const val RESULT_PATH = "path"

        fun intent(context: Context, title: String): Intent =
            Intent(context, CameraActivity::class.java).putExtra(EXTRA_TITLE, title)
    }

    private lateinit var previewView: PreviewView
    private lateinit var overlay: FaceOverlayView
    private lateinit var still: ImageView
    private lateinit var shutter: View
    private lateinit var shutterBusy: View
    private lateinit var review: View
    private lateinit var hint: TextView
    private lateinit var flip: View

    private val io: ExecutorService = Executors.newSingleThreadExecutor()
    private var provider: ProcessCameraProvider? = null
    private var imageCapture: ImageCapture? = null
    private var lensFacing = CameraSelector.LENS_FACING_FRONT
    private var captured: Bitmap? = null

    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startCamera() else {
            Toast.makeText(this, R.string.camera_permission_needed, Toast.LENGTH_LONG).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera)
        applySystemBarInsets()
        previewView = findViewById(R.id.preview)
        overlay = findViewById(R.id.overlay)
        still = findViewById(R.id.still)
        shutter = findViewById(R.id.shutter)
        shutterBusy = findViewById(R.id.shutter_busy)
        review = findViewById(R.id.review)
        hint = findViewById(R.id.hint)
        flip = findViewById(R.id.cam_flip)

        overlay.guideCenterY = 0.44f
        findViewById<TextView>(R.id.cam_title).text =
            intent.getStringExtra(EXTRA_TITLE) ?: getString(R.string.camera_title)
        findViewById<View>(R.id.cam_close).setOnClickListener { finish() }
        flip.setOnClickListener {
            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                CameraSelector.LENS_FACING_BACK
            } else {
                CameraSelector.LENS_FACING_FRONT
            }
            bind()
        }
        shutter.setOnClickListener { capture() }
        findViewById<View>(R.id.btn_retake).setOnClickListener { showLive() }
        findViewById<View>(R.id.btn_use).setOnClickListener { accept() }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else {
            permission.launch(Manifest.permission.CAMERA)
        }
    }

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
        val cameras = provider ?: return fail()
        val hasFront = runCatching { cameras.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) }.getOrDefault(false)
        val hasBack = runCatching { cameras.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) }.getOrDefault(false)
        if (lensFacing == CameraSelector.LENS_FACING_FRONT && !hasFront) lensFacing = CameraSelector.LENS_FACING_BACK
        if (lensFacing == CameraSelector.LENS_FACING_BACK && !hasBack) lensFacing = CameraSelector.LENS_FACING_FRONT
        flip.visibility = if (hasFront && hasBack) View.VISIBLE else View.INVISIBLE

        val ratio = ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .build()
        val preview = Preview.Builder().setResolutionSelector(ratio).build()
        preview.setSurfaceProvider(previewView.surfaceProvider)
        val capture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setResolutionSelector(ratio)
            .build()
        try {
            cameras.unbindAll()
            cameras.bindToLifecycle(this, CameraSelector.Builder().requireLensFacing(lensFacing).build(), preview, capture)
            imageCapture = capture
        } catch (_: Exception) {
            fail()
        }
    }

    private fun fail() {
        Toast.makeText(this, R.string.camera_failed, Toast.LENGTH_LONG).show()
        finish()
    }

    private fun capture() {
        val capture = imageCapture ?: return
        shutter.visibility = View.INVISIBLE
        shutterBusy.visibility = View.VISIBLE
        val mirror = lensFacing == CameraSelector.LENS_FACING_FRONT
        capture.takePicture(io, object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val bitmap = try {
                    Images.limit(Images.upright(image.toBitmap(), image.imageInfo.rotationDegrees, mirror))
                } catch (_: Exception) {
                    null
                } finally {
                    image.close()
                }
                runOnUiThread {
                    if (bitmap == null) {
                        Toast.makeText(this@CameraActivity, R.string.camera_failed, Toast.LENGTH_SHORT).show()
                        showLive()
                    } else {
                        showReview(bitmap)
                    }
                }
            }

            override fun onError(exception: ImageCaptureException) {
                runOnUiThread {
                    Toast.makeText(this@CameraActivity, R.string.camera_failed, Toast.LENGTH_SHORT).show()
                    showLive()
                }
            }
        })
    }

    private fun showReview(bitmap: Bitmap) {
        captured = bitmap
        still.setImageBitmap(bitmap)
        still.visibility = View.VISIBLE
        overlay.guideEnabled = false
        shutterBusy.visibility = View.GONE
        shutter.visibility = View.INVISIBLE
        review.visibility = View.VISIBLE
        hint.visibility = View.INVISIBLE
        flip.isEnabled = false
    }

    private fun showLive() {
        captured = null
        still.setImageDrawable(null)
        still.visibility = View.GONE
        overlay.guideEnabled = true
        shutterBusy.visibility = View.GONE
        shutter.visibility = View.VISIBLE
        review.visibility = View.GONE
        hint.visibility = View.VISIBLE
        flip.isEnabled = true
    }

    private fun accept() {
        val bitmap = captured ?: return
        review.visibility = View.INVISIBLE
        shutterBusy.visibility = View.VISIBLE
        io.execute {
            val file = File(cacheDir, "capture_${System.currentTimeMillis()}.jpg")
            val ok = try {
                cacheDir.listFiles { f -> f.name.startsWith("capture_") }?.forEach { it.delete() }
                FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                true
            } catch (_: Exception) {
                false
            }
            runOnUiThread {
                if (ok) {
                    setResult(Activity.RESULT_OK, Intent().putExtra(RESULT_PATH, file.path))
                    finish()
                } else {
                    Toast.makeText(this, R.string.camera_failed, Toast.LENGTH_SHORT).show()
                    showLive()
                }
            }
        }
    }

    override fun onDestroy() {
        io.shutdown()
        super.onDestroy()
    }
}
