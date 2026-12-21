package com.miniai.recognition.test

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.RectF
import android.net.Uri
import androidx.camera.core.ImageProxy
import androidx.exifinterface.media.ExifInterface
import com.miniai.recognition.MiniAiLive
import java.io.File

object Images {
    /** Longest side kept for analysis. Big enough for small faces, small enough to stay fast. */
    private const val MAX_SIDE = 1920

    /** Decodes a gallery image, downsampled, with its EXIF orientation applied. The engine expects upright pixels. */
    fun loadUpright(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight)
        }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null
        val orientation = try {
            resolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        return limit(applyExif(bitmap, orientation))
    }

    /** Photos written by [CameraActivity] are already upright. */
    fun loadFile(path: String): Bitmap? {
        val file = File(path)
        if (!file.isFile) return null
        return BitmapFactory.decodeFile(file.path)?.let { limit(it) }
    }

    private fun sampleSize(width: Int, height: Int): Int {
        var sample = 1
        while (width / (sample * 2) >= MAX_SIDE || height / (sample * 2) >= MAX_SIDE) sample *= 2
        return sample
    }

    fun limit(bitmap: Bitmap, side: Int = MAX_SIDE): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= side) return bitmap
        val scale = side.toFloat() / longest
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    }

    private fun applyExif(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { matrix.setRotate(90f); matrix.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> { matrix.setRotate(-90f); matrix.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }
        val upright = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (upright !== bitmap) bitmap.recycle()
        return upright
    }

    /** Rotates a camera frame upright and, for the front camera, mirrors it to match what the user saw. */
    fun upright(bitmap: Bitmap, rotationDegrees: Int, mirror: Boolean): Bitmap {
        if (rotationDegrees == 0 && !mirror) return bitmap
        val matrix = Matrix()
        matrix.postRotate(rotationDegrees.toFloat())
        if (mirror) matrix.postScale(-1f, 1f)
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    /** Square-ish face crop with padding, at most [side] pixels on the long edge. */
    fun cropFace(photo: Bitmap, box: MiniAiLive.Box, side: Int = 192): Bitmap {
        val padX = box.width * 0.35f
        val padY = box.height * 0.35f
        val left = (box.left - padX).toInt().coerceIn(0, photo.width - 1)
        val top = (box.top - padY).toInt().coerceIn(0, photo.height - 1)
        val right = (box.left + box.width + padX).toInt().coerceIn(left + 1, photo.width)
        val bottom = (box.top + box.height + padY).toInt().coerceIn(top + 1, photo.height)
        val crop = Bitmap.createBitmap(photo, left, top, right - left, bottom - top)
        return limit(crop, side)
    }

    /**
     * Draws numbered corner brackets around each face, plus optional landmark points.
     * Stroke and label sizes scale with the photo so they read the same on any resolution.
     */
    fun markFaces(
        bitmap: Bitmap,
        faces: Array<MiniAiLive.Face>,
        colors: List<Int>,
        landmarks: List<List<PointF>> = emptyList(),
    ): Bitmap {
        val out = bitmap.copy(Bitmap.Config.ARGB_8888, true) ?: return bitmap
        val canvas = Canvas(out)
        val unit = maxOf(bitmap.width, bitmap.height) / 400f
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (unit * 2.2f).coerceAtLeast(3f)
            strokeCap = Paint.Cap.ROUND
        }
        val thin = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (unit * 0.8f).coerceAtLeast(1f)
        }
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF38D6F5.toInt() }
        val pill = Paint(Paint.ANTI_ALIAS_FLAG)
        val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = (unit * 9f).coerceAtLeast(16f)
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        faces.forEachIndexed { index, face ->
            val color = colors.getOrElse(index) { 0xFF3D8BFF.toInt() }
            val rect = RectF(face.box.left, face.box.top, face.box.left + face.box.width, face.box.top + face.box.height)
            thin.color = (color and 0x00FFFFFF) or 0x66000000
            canvas.drawRect(rect, thin)
            stroke.color = color
            drawBrackets(canvas, rect, minOf(rect.width(), rect.height()) * 0.22f, stroke)

            val radius = label.textSize * 0.85f
            val cx = rect.left + radius
            val cy = (rect.top - radius - stroke.strokeWidth).coerceAtLeast(radius)
            pill.color = color
            canvas.drawCircle(cx, cy, radius, pill)
            canvas.drawText("${index + 1}", cx, cy - (label.descent() + label.ascent()) / 2f, label)
        }
        val dotRadius = (unit * 1.1f).coerceAtLeast(1.5f)
        landmarks.forEach { points -> points.forEach { canvas.drawCircle(it.x, it.y, dotRadius, dot) } }
        return out
    }

    fun drawBrackets(canvas: Canvas, rect: RectF, length: Float, paint: Paint) {
        val l = rect.left; val t = rect.top; val r = rect.right; val b = rect.bottom
        canvas.drawLine(l, t, l + length, t, paint); canvas.drawLine(l, t, l, t + length, paint)
        canvas.drawLine(r, t, r - length, t, paint); canvas.drawLine(r, t, r, t + length, paint)
        canvas.drawLine(l, b, l + length, b, paint); canvas.drawLine(l, b, l, b - length, paint)
        canvas.drawLine(r, b, r - length, b, paint); canvas.drawLine(r, b, r, b - length, paint)
    }
}

/** Packs a YUV_420_888 camera frame as NV21 (Y plane, then interleaved V/U), honoring row and pixel strides. */
fun ImageProxy.toNv21(): ByteArray {
    val w = width
    val h = height
    val out = ByteArray(w * h + 2 * ((w + 1) / 2) * ((h + 1) / 2))

    val yPlane = planes[0]
    val yBuffer = yPlane.buffer
    val yRow = yPlane.rowStride
    val yPixel = yPlane.pixelStride
    var pos = 0
    for (row in 0 until h) {
        val base = row * yRow
        if (yPixel == 1) {
            yBuffer.position(base)
            yBuffer.get(out, pos, w)
            pos += w
        } else {
            for (col in 0 until w) out[pos++] = yBuffer.get(base + col * yPixel)
        }
    }

    val uPlane = planes[1]
    val vPlane = planes[2]
    val uBuffer = uPlane.buffer
    val vBuffer = vPlane.buffer
    val uRow = uPlane.rowStride
    val vRow = vPlane.rowStride
    val uPixel = uPlane.pixelStride
    val vPixel = vPlane.pixelStride
    val chromaW = (w + 1) / 2
    val chromaH = (h + 1) / 2
    for (row in 0 until chromaH) {
        for (col in 0 until chromaW) {
            out[pos++] = vBuffer.get(row * vRow + col * vPixel)
            out[pos++] = uBuffer.get(row * uRow + col * uPixel)
        }
    }
    return out
}
