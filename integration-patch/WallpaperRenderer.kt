package com.example.motogyro

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.Choreographer
import android.view.SurfaceHolder
import kotlin.math.max

/** Six transparent planes composited with depth-scaled gyro parallax. */
class WallpaperRenderer(
    context: Context,
    private val holder: SurfaceHolder
) : Choreographer.FrameCallback {

    private val motion = MotionController(context)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val layers: List<Bitmap> = listOf(
        load(context, R.drawable.depth_layer_1),
        load(context, R.drawable.depth_layer_2),
        load(context, R.drawable.depth_layer_3),
        load(context, R.drawable.depth_layer_4),
        load(context, R.drawable.depth_layer_5),
        load(context, R.drawable.glass_reflection)
    )
    private val depth = floatArrayOf(0.45f, 1.2f, 2.4f, 4.2f, 6.2f, 7.0f)
    private var width = holder.surfaceFrame.width().coerceAtLeast(1)
    private var height = holder.surfaceFrame.height().coerceAtLeast(1)
    private var running = false
    private var lastFrameNanos = 0L

    fun resize(w: Int, h: Int) {
        width = w.coerceAtLeast(1)
        height = h.coerceAtLeast(1)
    }

    /** Draw a first complete frame immediately, even before visibility animation starts. */
    fun renderOnce() {
        if (holder.surface.isValid) drawFrame()
    }

    fun start() {
        if (running) return
        running = true
        lastFrameNanos = 0L
        motion.start()
        Choreographer.getInstance().postFrameCallback(this)
    }

    fun stop() {
        if (!running) return
        running = false
        motion.stop()
        Choreographer.getInstance().removeFrameCallback(this)
        lastFrameNanos = 0L
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        val dt = if (lastFrameNanos == 0L) 1f / 60f
            else ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
        lastFrameNanos = frameTimeNanos
        motion.update(dt)
        drawFrame()
        if (running) Choreographer.getInstance().postFrameCallback(this)
    }

    private fun drawFrame() {
        val canvas: Canvas = try {
            holder.lockCanvas()
        } catch (_: Exception) {
            null
        } ?: return

        try {
            canvas.drawColor(android.graphics.Color.BLACK)
            layers.forEachIndexed { index, bitmap -> drawLayer(bitmap, depth[index], canvas) }
        } finally {
            try {
                holder.unlockCanvasAndPost(canvas)
            } catch (_: Exception) {
                // Surface may be torn down while Android is switching preview/apply states.
            }
        }
    }

    private fun drawLayer(bitmap: Bitmap, depthMultiplier: Float, canvas: Canvas) {
        val scale = max(width.toFloat() / bitmap.width, height.toFloat() / bitmap.height) * 1.18f
        val dw = bitmap.width * scale
        val dh = bitmap.height * scale
        val bx = (width - dw) / 2f
        val by = (height - dh) / 2f
        val sx = motion.x * depthMultiplier * width * 0.035f
        val sy = motion.y * depthMultiplier * height * 0.035f
        canvas.drawBitmap(bitmap, null, RectF(bx - sx, by - sy, bx + dw - sx, by + dh - sy), paint)
    }

    private fun load(context: Context, id: Int): Bitmap =
        requireNotNull(BitmapFactory.decodeResource(context.resources, id)) {
            "Could not decode wallpaper layer resource $id"
        }
}
