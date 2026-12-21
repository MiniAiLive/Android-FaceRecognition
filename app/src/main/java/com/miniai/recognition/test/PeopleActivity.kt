package com.miniai.recognition.test

import android.app.Activity
import android.net.Uri
import android.os.Bundle
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.miniai.recognition.MiniAiLive

/** The enrolled-people gallery: list, enroll from camera or gallery, remove one or all. */
class PeopleActivity : AppCompatActivity() {

    private lateinit var gallery: GalleryStore
    private var pendingName: String? = null

    private val pickPhoto = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        val name = pendingName
        pendingName = null
        if (uri != null && name != null) enroll(name) { Images.loadUpright(this, uri) }
    }

    private val takePhoto = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val name = pendingName
        pendingName = null
        val path = result.data?.getStringExtra(CameraActivity.RESULT_PATH)
        if (result.resultCode == Activity.RESULT_OK && path != null && name != null) enroll(name) { Images.loadFile(path) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_people)
        applySystemBarInsets()
        Engine.start(this)
        gallery = GalleryStore(this)
        pendingName = savedInstanceState?.getString("pending_name")
        setupToolbar(getString(R.string.people_title))

        findViewById<MaterialButton>(R.id.toolbar_action).apply {
            setIconResource(R.drawable.ic_delete)
            contentDescription = getString(R.string.remove_all)
            setOnClickListener { confirmRemoveAll() }
        }
        findViewById<View>(R.id.btn_enroll).setOnClickListener { openEnrollSheet() }
        render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("pending_name", pendingName)
    }

    private fun render() {
        setBusy(true)
        Engine.run {
            val people = gallery.all().sortedByDescending { it.createdAt }
            val faces = people.associate { it.id to gallery.face(it) }
            runOnUiThread {
                if (!isDestroyed) {
                    setBusy(false)
                    showPeople(people, faces)
                }
            }
        }
    }

    private fun showPeople(people: List<Person>, faces: Map<String, android.graphics.Bitmap?>) {
        val list = findViewById<LinearLayout>(R.id.people_list)
        list.removeAllViews()
        val empty = people.isEmpty()
        findViewById<View>(R.id.people_empty).visibility = if (empty) View.VISIBLE else View.GONE
        findViewById<View>(R.id.people_scroll).visibility = if (empty) View.GONE else View.VISIBLE
        findViewById<View>(R.id.toolbar_action).visibility = if (empty) View.GONE else View.VISIBLE
        findViewById<TextView>(R.id.people_count).text =
            if (people.size == 1) "1 person enrolled" else "${people.size} people enrolled"

        val inflater = LayoutInflater.from(this)
        for (person in people) {
            val row = inflater.inflate(R.layout.item_person, list, false)
            val photo = row.findViewById<ImageView>(R.id.person_photo)
            val face = faces[person.id]
            if (face != null) {
                photo.setImageBitmap(face)
            } else {
                photo.setImageResource(R.drawable.ic_user)
                photo.setPadding(dp(12), dp(12), dp(12), dp(12))
            }
            row.findViewById<TextView>(R.id.person_name).text = person.name
            row.findViewById<TextView>(R.id.person_meta).text = if (person.createdAt > 0) {
                "Enrolled " + DateUtils.getRelativeTimeSpanString(
                    person.createdAt, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS,
                )
            } else {
                "ID ${person.id}"
            }
            row.findViewById<View>(R.id.person_delete).setOnClickListener { confirmRemove(person) }
            list.addView(row)
        }
    }

    private fun setBusy(value: Boolean) {
        findViewById<View>(R.id.people_busy).visibility = if (value) View.VISIBLE else View.GONE
        findViewById<View>(R.id.btn_enroll).isEnabled = !value
    }

    private fun openEnrollSheet() {
        val sheet = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.dialog_enroll, null)
        val layout = view.findViewById<TextInputLayout>(R.id.name_layout)
        val input = view.findViewById<TextInputEditText>(R.id.name_input)

        fun readName(): String? {
            val name = input.text?.toString()?.trim().orEmpty()
            if (name.isEmpty()) {
                layout.error = getString(R.string.enroll_name_required)
                return null
            }
            layout.error = null
            return name
        }

        view.findViewById<View>(R.id.enroll_camera).setOnClickListener {
            val name = readName() ?: return@setOnClickListener
            pendingName = name
            sheet.dismiss()
            takePhoto.launch(CameraActivity.intent(this, getString(R.string.enroll_title)))
        }
        view.findViewById<View>(R.id.enroll_gallery).setOnClickListener {
            val name = readName() ?: return@setOnClickListener
            pendingName = name
            sheet.dismiss()
            pickPhoto.launch("image/*")
        }
        sheet.setContentView(view)
        sheet.show()
        input.requestFocus()
    }

    private fun enroll(name: String, load: () -> android.graphics.Bitmap?) {
        setBusy(true)
        Engine.run {
            val message = try {
                val bitmap = load()
                when {
                    bitmap == null -> "Couldn't open that photo."
                    Engine.state != Engine.State.READY -> Engine.message.ifBlank { "The face engine is not ready." }
                    else -> {
                        val image = MiniAiLive.Image.fromBitmap(bitmap)
                        val faces = MiniAiLive.locateFaces(image)
                        if (faces.isEmpty()) {
                            "No face found. Use a clear, front-facing photo."
                        } else {
                            val face = faces.maxBy { it.box.width * it.box.height }
                            gallery.add(name, MiniAiLive.createTemplate(image, face.box), bitmap, face.box)
                            getString(R.string.enrolled, name)
                        }
                    }
                }
            } catch (error: Exception) {
                Engine.describe(error)
            }
            runOnUiThread {
                if (!isDestroyed) {
                    render()
                    snack(message)
                }
            }
        }
    }

    private fun confirmRemove(person: Person) {
        MaterialAlertDialogBuilder(this)
            .setMessage(getString(R.string.remove_person_confirm, person.name))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.remove) { _, _ ->
                gallery.remove(person.id)
                render()
            }
            .show()
    }

    private fun confirmRemoveAll() {
        MaterialAlertDialogBuilder(this)
            .setMessage(R.string.remove_all_confirm)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.remove_all) { _, _ ->
                gallery.clear()
                render()
            }
            .show()
    }

    private fun snack(message: String) {
        Snackbar.make(findViewById(R.id.btn_enroll), message, Snackbar.LENGTH_LONG)
            .setAnchorView(R.id.btn_enroll)
            .show()
    }
}
