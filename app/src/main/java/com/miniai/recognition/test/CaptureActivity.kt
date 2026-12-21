package com.miniai.recognition.test

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PointF
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.miniai.recognition.MiniAiLive
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Photo-based features: Face Recognition (identify against the enrolled gallery) and Face Attributes.
 * The photo comes from the in-app camera or the gallery; analysis starts as soon as it arrives.
 */
class CaptureActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_MODE = "mode"
        const val MODE_IDENTIFY = 0
        const val MODE_ATTRIBUTE = 1

        fun intent(context: Context, mode: Int): Intent =
            Intent(context, CaptureActivity::class.java).putExtra(EXTRA_MODE, mode)
    }

    private var mode = MODE_IDENTIFY
    private lateinit var prefs: Prefs
    private lateinit var gallery: GalleryStore
    private var busy = false

    private val pickPhoto = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) analyze { Images.loadUpright(this, uri) }
    }

    private val takePhoto = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val path = result.data?.getStringExtra(CameraActivity.RESULT_PATH)
        if (result.resultCode == Activity.RESULT_OK && path != null) analyze { Images.loadFile(path) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_capture)
        applySystemBarInsets()
        Engine.start(this)
        prefs = Prefs(this)
        gallery = GalleryStore(this)
        mode = intent.getIntExtra(EXTRA_MODE, MODE_IDENTIFY)

        val identify = mode == MODE_IDENTIFY
        setupToolbar(getString(if (identify) R.string.feature_identify else R.string.feature_attribute))
        findViewById<TextView>(R.id.intro).text = if (identify) {
            "Capture a face to search your enrolled people. A similarity of ${score(prefs.matchThreshold)} or higher counts as a match."
        } else {
            "Estimate age, gender, emotion, mask, eye openness, head pose and occlusion for every face in the photo."
        }

        findViewById<MaterialButton>(R.id.btn_camera).setOnClickListener {
            if (!busy) takePhoto.launch(CameraActivity.intent(this, getString(R.string.camera_title)))
        }
        findViewById<MaterialButton>(R.id.btn_gallery).setOnClickListener {
            if (!busy) pickPhoto.launch("image/*")
        }
    }

    // ---- Analysis -------------------------------------------------------------------------

    private sealed class Outcome {
        class Identify(val marked: Bitmap, val faces: List<IdentifyFace>, val galleryEmpty: Boolean) : Outcome()
        class Attributes(val marked: Bitmap, val faces: List<AttributeFace>) : Outcome()
        class Message(val photo: Bitmap?, val title: String, val body: String) : Outcome()
    }

    private class IdentifyFace(
        val thumb: Bitmap,
        val confidence: Float,
        val person: Person?,
        val personFace: Bitmap?,
        val similarity: Float?,
        val matched: Boolean,
    )

    private class AttributeFace(
        val thumb: Bitmap,
        val confidence: Float,
        val rows: List<Pair<String, String>>,
        val raw: String,
    )

    private fun analyze(load: () -> Bitmap?) {
        setBusy(true)
        val threshold = prefs.matchThreshold
        Engine.run {
            val outcome = try {
                val bitmap = load()
                if (bitmap == null) {
                    Outcome.Message(null, "Couldn't open that photo", "Please try a different image.")
                } else if (Engine.state != Engine.State.READY) {
                    Outcome.Message(bitmap, "Engine not ready", Engine.message.ifBlank { "Check the license in Settings." })
                } else {
                    val image = MiniAiLive.Image.fromBitmap(bitmap)
                    val faces = MiniAiLive.locateFaces(image)
                    when {
                        faces.isEmpty() -> Outcome.Message(
                            bitmap,
                            "No face found",
                            "Make sure the face is well lit, in focus and facing the camera.",
                        )
                        mode == MODE_IDENTIFY -> identify(bitmap, image, faces, threshold)
                        else -> attributes(bitmap, image, faces)
                    }
                }
            } catch (error: Exception) {
                Outcome.Message(null, "Analysis failed", Engine.describe(error))
            }
            runOnUiThread {
                if (!isDestroyed) {
                    setBusy(false)
                    show(outcome, threshold)
                }
            }
        }
    }

    private fun identify(
        bitmap: Bitmap,
        image: MiniAiLive.Image,
        faces: Array<MiniAiLive.Face>,
        threshold: Float,
    ): Outcome {
        val people = gallery.all()
        val results = faces.map { face ->
            val thumb = Images.cropFace(bitmap, face.box)
            if (people.isEmpty()) {
                IdentifyFace(thumb, face.confidence, null, null, null, false)
            } else {
                val probe = MiniAiLive.createTemplate(image, face.box)
                var best: Person? = null
                var bestScore = -1f
                for (person in people) {
                    val similarity = MiniAiLive.compareTemplates(probe, person.template)
                    if (similarity > bestScore) {
                        bestScore = similarity
                        best = person
                    }
                }
                val matched = best != null && bestScore >= threshold
                IdentifyFace(
                    thumb,
                    face.confidence,
                    best,
                    if (matched) gallery.face(best!!) else null,
                    bestScore,
                    matched,
                )
            }
        }
        val colors = results.map { color(if (it.matched) R.color.success else if (people.isEmpty()) R.color.primary else R.color.danger) }
        return Outcome.Identify(Images.markFaces(bitmap, faces, colors), results, people.isEmpty())
    }

    private fun attributes(bitmap: Bitmap, image: MiniAiLive.Image, faces: Array<MiniAiLive.Face>): Outcome {
        val allPoints = ArrayList<List<PointF>>()
        val results = faces.map { face ->
            val landmarksRaw = MiniAiLive.readLandmarks(image, face.box)
            val traitsRaw = MiniAiLive.estimateTraits(image, face.box)
            val qualityRaw = MiniAiLive.assessQuality(image, face.box)
            val landmarks = JSONObject(landmarksRaw)
            val traits = JSONObject(traitsRaw)
            val quality = JSONObject(qualityRaw)

            val points = ArrayList<PointF>()
            landmarks.optJSONArray("points")?.let { array ->
                for (i in 0 until array.length()) {
                    val p = array.optJSONArray(i) ?: continue
                    points.add(PointF(p.optDouble(0).toFloat(), p.optDouble(1).toFloat()))
                }
            }
            allPoints.add(points)

            val rows = ArrayList<Pair<String, String>>()
            if (traits.has("age")) rows.add("Age" to "≈ ${traits.optDouble("age").toInt()} years")
            if (traits.has("gender")) rows.add("Gender" to titleCase(traits.optString("gender")))
            if (traits.has("emotion")) {
                rows.add("Emotion" to "${titleCase(traits.optString("emotion"))}  ·  ${percent(traits.optDouble("emotion_score"))}")
            }
            if (traits.has("mask")) rows.add("Mask" to if (traits.optBoolean("mask")) "Wearing a mask" else "No mask")
            traits.optJSONObject("eyes")?.let { eyes ->
                val left = eyes.optJSONObject("image_left")?.optDouble("openness")
                val right = eyes.optJSONObject("image_right")?.optDouble("openness")
                if (left != null && right != null) rows.add("Eye openness (L / R)" to "${percent(left)} / ${percent(right)}")
            }
            landmarks.optJSONObject("pose")?.let { pose ->
                rows.add(
                    "Head pose (yaw / pitch / roll)" to String.format(
                        Locale.US, "%.0f° / %.0f° / %.0f°",
                        pose.optDouble("yaw"), pose.optDouble("pitch"), pose.optDouble("roll"),
                    ),
                )
            }
            if (quality.has("occlusion")) rows.add("Occlusion" to percent(quality.optDouble("occlusion")))
            rows.add("Landmarks" to "${landmarks.optInt("count", points.size)} points")

            val raw = JSONObject()
                .put("box", JSONObject().put("left", face.box.left.toDouble()).put("top", face.box.top.toDouble())
                    .put("width", face.box.width.toDouble()).put("height", face.box.height.toDouble()))
                .put("confidence", face.confidence.toDouble())
                .put("traits", traits)
                .put("quality", quality)
                .put("pose", landmarks.optJSONObject("pose") ?: JSONObject())
                .put("landmarks", landmarks.optJSONArray("points") ?: JSONArray())
            AttributeFace(Images.cropFace(bitmap, face.box), face.confidence, rows, raw.toString(2))
        }
        val marked = Images.markFaces(bitmap, faces, faces.map { color(R.color.primary) }, allPoints)
        return Outcome.Attributes(marked, results)
    }

    private fun titleCase(value: String): String =
        value.lowercase(Locale.US).replaceFirstChar { it.titlecase(Locale.US) }

    // ---- Rendering ------------------------------------------------------------------------

    private fun setBusy(value: Boolean) {
        busy = value
        findViewById<View>(R.id.busy).visibility = if (value) View.VISIBLE else View.GONE
        findViewById<View>(R.id.btn_camera).isEnabled = !value
        findViewById<View>(R.id.btn_gallery).isEnabled = !value
        if (value && findViewById<View>(R.id.photo).visibility != View.VISIBLE) {
            findViewById<View>(R.id.photo_empty).visibility = View.INVISIBLE
        }
    }

    private fun showPhoto(bitmap: Bitmap?) {
        val photo = findViewById<ImageView>(R.id.photo)
        if (bitmap == null) {
            if (photo.visibility != View.VISIBLE) findViewById<View>(R.id.photo_empty).visibility = View.VISIBLE
            return
        }
        photo.setImageBitmap(bitmap)
        photo.visibility = View.VISIBLE
        findViewById<View>(R.id.photo_empty).visibility = View.GONE
    }

    private fun show(outcome: Outcome, threshold: Float) {
        val results = findViewById<LinearLayout>(R.id.results)
        results.removeAllViews()
        findViewById<View>(R.id.results_label).visibility = View.VISIBLE
        when (outcome) {
            is Outcome.Message -> {
                showPhoto(outcome.photo)
                addMessage(results, outcome.title, outcome.body, R.color.warning)
            }
            is Outcome.Identify -> {
                showPhoto(outcome.marked)
                if (outcome.galleryEmpty) {
                    addMessage(
                        results,
                        "No one is enrolled yet",
                        "Faces were found, but there is nobody to compare them with. Enroll people first.",
                        R.color.warning,
                        getString(R.string.enroll_person),
                    ) { startActivity(Intent(this, PeopleActivity::class.java)) }
                }
                outcome.faces.forEachIndexed { index, face -> addIdentifyCard(results, index, face, threshold) }
            }
            is Outcome.Attributes -> {
                showPhoto(outcome.marked)
                outcome.faces.forEachIndexed { index, face -> addAttributeCard(results, index, face) }
            }
        }
        val scroll = findViewById<ScrollView>(R.id.scroll)
        scroll.post { scroll.smoothScrollTo(0, findViewById<View>(R.id.results_label).top - dp(8)) }
    }

    private fun addIdentifyCard(parent: LinearLayout, index: Int, face: IdentifyFace, threshold: Float) {
        val card = LayoutInflater.from(this).inflate(R.layout.item_face_result, parent, false)
        card.findViewById<ImageView>(R.id.face_thumb).setImageBitmap(face.personFace ?: face.thumb)
        val title = card.findViewById<TextView>(R.id.face_title)
        val subtitle = card.findViewById<TextView>(R.id.face_subtitle)
        val chip = card.findViewById<TextView>(R.id.face_chip)

        val detail = "Face ${index + 1}  ·  detection ${score(face.confidence, 2)}"
        when {
            face.similarity == null -> {
                title.text = "Face ${index + 1}"
                subtitle.text = "Detection confidence ${score(face.confidence, 2)}"
            }
            face.matched -> {
                title.text = face.person?.name ?: "Match"
                subtitle.text = detail
                chip.chip("MATCH", color(R.color.success), color(R.color.success_tint))
            }
            else -> {
                title.text = "Unknown person"
                subtitle.text = "$detail  ·  closest: ${face.person?.name ?: "—"}"
                chip.chip("NO MATCH", color(R.color.danger), color(R.color.danger_tint))
            }
        }

        if (face.similarity != null) {
            val tone = color(if (face.matched) R.color.success else R.color.danger)
            card.findViewById<View>(R.id.score_block).visibility = View.VISIBLE
            card.findViewById<TextView>(R.id.score_label).text = "Similarity"
            card.findViewById<TextView>(R.id.score_value).apply {
                text = score(face.similarity)
                setTextColor(tone)
            }
            card.findViewById<LinearProgressIndicator>(R.id.score_bar).apply {
                setIndicatorColor(tone)
                progress = (face.similarity.coerceIn(0f, 1f) * 1000).toInt()
            }
            card.findViewById<TextView>(R.id.score_hint).text = "Match score ${score(threshold)}  ·  change it in Settings"
        }
        parent.addView(card)
    }

    private fun addAttributeCard(parent: LinearLayout, index: Int, face: AttributeFace) {
        val card = LayoutInflater.from(this).inflate(R.layout.item_face_result, parent, false)
        card.findViewById<ImageView>(R.id.face_thumb).setImageBitmap(face.thumb)
        card.findViewById<TextView>(R.id.face_title).text = "Face ${index + 1}"
        card.findViewById<TextView>(R.id.face_subtitle).text = "Detection confidence ${score(face.confidence, 2)}"
        val rows = card.findViewById<LinearLayout>(R.id.face_rows)
        face.rows.forEach { (key, value) -> addRow(rows, key, value) }

        val toggle = card.findViewById<MaterialButton>(R.id.raw_toggle)
        val raw = card.findViewById<TextView>(R.id.raw_text)
        raw.text = face.raw
        toggle.visibility = View.VISIBLE
        toggle.setOnClickListener {
            val show = raw.visibility != View.VISIBLE
            raw.visibility = if (show) View.VISIBLE else View.GONE
            toggle.setText(if (show) R.string.hide_raw else R.string.view_raw)
        }
        parent.addView(card)
    }

    private fun addMessage(
        parent: LinearLayout,
        title: String,
        body: String,
        tone: Int,
        actionLabel: String? = null,
        action: (() -> Unit)? = null,
    ) {
        val card = LayoutInflater.from(this).inflate(R.layout.item_message, parent, false)
        card.findViewById<TextView>(R.id.msg_title).text = title
        card.findViewById<TextView>(R.id.msg_body).text = body
        card.findViewById<ImageView>(R.id.msg_icon).setColorFilter(color(tone))
        if (actionLabel != null && action != null) {
            card.findViewById<MaterialButton>(R.id.msg_action).apply {
                text = actionLabel
                visibility = View.VISIBLE
                setOnClickListener { action() }
            }
        }
        parent.addView(card)
    }
}
