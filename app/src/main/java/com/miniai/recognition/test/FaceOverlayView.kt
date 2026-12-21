package com.miniai.recognition.test

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.miniai.recognition.MiniAiLive

/**
 * Camera overlay: a dimmed screen with an oval face guide, a progress ring around the oval,
 * and corner brackets around faces reported by the engine.
 *
 * Face boxes arrive in upright image pixels and are mapped the way PreviewView's FILL_CENTER
 * scales the preview, mirrored for the front camera.
 */
class FaceOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    var guideEnabled = true
        set(value) { field = value; invalidate() }

    /** Vertical center of the guide oval as a fraction of the view height. */
    var guideCenterY = 0.42f
        set(value) { field = value; invalidate() }

    var progress = 0f
        set(value) { field = value.coerceIn(0f, 1f); invalidate() }

    var accent = context.color(R.color.accent)
        set(value) { field = value; invalidate() }

    private var boxes: List<MiniAiLive.Box> = emptyList()
    private var sourceWidth = 0
    private var sourceHeight = 0
    private var mirror = false

    private val dim = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.color(R.color.camera_dim) }
    private val guide = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = context.dp(2f)
        color = 0x80FFFFFF.toInt()
    }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = context.dp(5f)
        strokeCap = Paint.Cap.ROUND
    }
    private val bracket = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = context.dp(3f)
        strokeCap = Paint.Cap.ROUND
    }
    private val oval = RectF()
    private val mask = Path()
    private val mapped = RectF()

    fun setFaces(faces: List<MiniAiLive.Box>, imageWidth: Int, imageHeight: Int, mirrored: Boolean) {
        boxes = faces
        sourceWidth = imageWidth
        sourceHeight = imageHeight
        mirror = mirrored
        invalidate()
    }

    fun clearFaces() {
        boxes = emptyList()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (guideEnabled) {
            val ovalWidth = w * 0.70f
            val ovalHeight = minOf(ovalWidth * 1.3f, h * 0.52f)
            val cy = h * guideCenterY
            oval.set((w - ovalWidth) / 2f, cy - ovalHeight / 2f, (w + ovalWidth) / 2f, cy + ovalHeight / 2f)
            mask.reset()
            mask.fillType = Path.FillType.EVEN_ODD
            mask.addRect(0f, 0f, w, h, Path.Direction.CW)
            mask.addOval(oval, Path.Direction.CW)
            canvas.drawPath(mask, dim)
            canvas.drawOval(oval, guide)
            if (progress > 0f) {
                ring.color = accent
                canvas.drawArc(oval, -90f, 360f * progress, false, ring)
            }
        }
        if (boxes.isEmpty() || sourceWidth == 0 || sourceHeight == 0) return
        val scale = maxOf(w / sourceWidth, h / sourceHeight)
        val dx = (w - sourceWidth * scale) / 2f
        val dy = (h - sourceHeight * scale) / 2f
        bracket.color = accent
        for (box in boxes) {
            var left = box.left * scale + dx
            var right = (box.left + box.width) * scale + dx
            if (mirror) {
                val mirroredLeft = w - right
                right = w - left
                left = mirroredLeft
            }
            mapped.set(left, box.top * scale + dy, right, (box.top + box.height) * scale + dy)
            Images.drawBrackets(canvas, mapped, minOf(mapped.width(), mapped.height()) * 0.22f, bracket)
        }
    }
}
