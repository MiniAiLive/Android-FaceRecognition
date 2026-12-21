package com.miniai.recognition.test

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.miniai.recognition.MiniAiLive
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class Person(
    val id: String,
    val name: String,
    val template: FloatArray,
    val face: String?,
    val createdAt: Long,
)

/** Enrolled people: templates in shared preferences, face crops in app storage. */
class GalleryStore(context: Context) {
    private val prefs = context.getSharedPreferences("gallery", Context.MODE_PRIVATE)
    private val faces = File(context.filesDir, "faces").also { it.mkdirs() }

    @Synchronized
    fun all(): List<Person> {
        val raw = prefs.getString("people", "[]") ?: "[]"
        val array = try {
            JSONArray(raw)
        } catch (_: Exception) {
            JSONArray()
        }
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val values = item.getJSONArray("template")
            val id = item.getString("id")
            Person(
                id,
                item.getString("name"),
                FloatArray(values.length()) { values.getDouble(it).toFloat() },
                item.optString("face").ifBlank { null },
                item.optLong("created", id.toLongOrNull(16) ?: 0L),
            )
        }
    }

    @Synchronized
    fun add(name: String, template: FloatArray, photo: Bitmap, box: MiniAiLive.Box): Person {
        val now = System.currentTimeMillis()
        val id = now.toString(16)
        val file = File(faces, "$id.jpg")
        FileOutputStream(file).use { out ->
            Images.cropFace(photo, box, 256).compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        val person = Person(id, name, template, file.name, now)
        save(all() + person)
        return person
    }

    @Synchronized
    fun remove(id: String) {
        val people = all()
        people.firstOrNull { it.id == id }?.face?.let { File(faces, it).delete() }
        save(people.filterNot { it.id == id })
    }

    fun face(person: Person): Bitmap? {
        val name = person.face ?: return null
        val file = File(faces, name)
        if (!file.isFile) return null
        return BitmapFactory.decodeFile(file.path)
    }

    @Synchronized
    fun clear() {
        faces.listFiles()?.forEach { it.delete() }
        prefs.edit().putString("people", "[]").apply()
    }

    private fun save(people: List<Person>) {
        val array = JSONArray()
        for (person in people) {
            val values = JSONArray()
            person.template.forEach { values.put(it.toDouble()) }
            val item = JSONObject()
                .put("id", person.id)
                .put("name", person.name)
                .put("template", values)
                .put("created", person.createdAt)
            if (person.face != null) item.put("face", person.face)
            array.put(item)
        }
        prefs.edit().putString("people", array.toString()).apply()
    }
}
