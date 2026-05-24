package org.dolphinemu.dolphinemu.features.gba

import android.graphics.Bitmap
import android.os.Handler
import android.os.HandlerThread
import java.nio.ByteBuffer
import androidx.core.graphics.createBitmap

object GbaRenderManager {
    private val bitmaps = arrayOfNulls<Bitmap>(4)
    private val frameBuffers = arrayOfNulls<ByteBuffer>(4)
    private val renderThread = HandlerThread("GBA render").apply { start() }
    private val handler = Handler(renderThread.looper)

    @Volatile
    private var activeViews: List<GbaOverlayView> = emptyList()

    @Volatile
    private var attached = false

    fun isAttached() = attached

    private val renderRunnables = Array(4) { slot -> RenderFrameRunnable(slot) }

    fun onFrame(slot: Int, buffer: ByteBuffer) {
        if (!attached || slot !in 0..3) return

        buffer.rewind()
        val frameSize = getFrameSize(buffer.remaining()) ?: return
        val bitmap = getBitmap(slot, frameSize)

        buffer.rewind()
        bitmap.copyPixelsFromBuffer(buffer)

        val runnable = renderRunnables[slot].apply {
            this.frameSize = frameSize
            this.bitmap = bitmap
        }
        handler.post(runnable)
    }

    private class RenderFrameRunnable(private val slot: Int) : Runnable {
        var frameSize: FrameSize? = null
        var bitmap: Bitmap? = null

        override fun run() {
            val currentSize = frameSize ?: return
            val currentBitmap = bitmap ?: return

            if (!attached) return
            val view = activeViews.firstOrNull { it.gbaSlot == slot } ?: return
            if (!view.holder.surface.isValid) return

            view.updateNativeDimensions(currentSize.width, currentSize.height)
            view.drawFrame(currentBitmap)
        }
    }

    fun requestRedraw(slot: Int) {
        if (!attached || slot !in 0..3) return

        handler.post {
            val view = activeViews.firstOrNull { it.gbaSlot == slot } ?: return@post
            val bitmap = bitmaps[slot] ?: return@post

            if (!view.holder.surface.isValid) return@post
            view.drawFrame(bitmap)
        }
    }

    fun attach(views: List<GbaOverlayView>) {
        handler.removeCallbacksAndMessages(null)
        attached = true
        activeViews = views
        views.forEach {
            it.renderManager = this
            if (it.surfaceReady) requestRedraw(it.gbaSlot)
        }
    }

    fun updateViews(views: List<GbaOverlayView>) {
        activeViews = views
        views.forEach { it.renderManager = this }
        views.forEach { if (it.surfaceReady) requestRedraw(it.gbaSlot) }
    }

    private fun getFrameSize(byteCount: Int): FrameSize? =
        when (byteCount) {
            GBA_WIDTH * GBA_HEIGHT * BYTES_PER_PIXEL -> FrameSize(GBA_WIDTH, GBA_HEIGHT)
            GB_WIDTH * GB_HEIGHT * BYTES_PER_PIXEL -> FrameSize(GB_WIDTH, GB_HEIGHT)
            else -> null
        }

    private fun getBitmap(slot: Int, frameSize: FrameSize): Bitmap {
        val (w, h) = frameSize
        val existing = bitmaps[slot]

        if (existing != null && existing.width == w && existing.height == h) {
            return existing
        }

        return createBitmap(w, h).also { bitmaps[slot] = it }
    }

    fun detach() {
        handler.removeCallbacksAndMessages(null)
        activeViews = emptyList()
        attached = false
    }

    private data class FrameSize(val width: Int, val height: Int)

    private const val GBA_WIDTH = 240
    private const val GBA_HEIGHT = 160
    private const val GB_WIDTH = 160
    private const val GB_HEIGHT = 144
    private const val BYTES_PER_PIXEL = 4
}
