package org.dolphinemu.dolphinemu.features.gba

import android.graphics.Bitmap
import android.os.Handler
import android.os.HandlerThread
import androidx.annotation.Keep
import androidx.core.graphics.createBitmap
import java.nio.ByteBuffer

@Keep
object GbaLibrary {
    @JvmStatic
    external fun resetGbaCore(slot: Int)
    @JvmStatic
    external fun setGbaVolume(slot: Int, volume: Int)
    @JvmStatic
    external fun setGCLeftOffset(offset: Int)
    @JvmStatic
    external fun getGCDrawWidth(): Int

    private val bitmaps = arrayOfNulls<Bitmap>(4)
    private val handler = Handler(HandlerThread("GBA render").apply { start() }.looper)
    @Volatile
    private var activeViews = emptyList<GbaOverlayView>()
    @Volatile
    private var attached = false

    fun isAttached() = attached

    @Keep
    @JvmStatic
    fun onGbaFrameWithBuffer(slot: Int, buffer: ByteBuffer) {
        if (!attached) return
        val view = activeViews.find { it.gbaSlot == slot } ?: return

        buffer.rewind()
        val w = if (buffer.remaining() == 153600) 240 else 160
        val h = if (w == 240) 160 else 144

        val bitmap = bitmaps[slot]?.takeIf { (it.width == w) && (it.height == h) }
            ?: createBitmap(w, h).also { bitmaps[slot] = it }

        bitmap.copyPixelsFromBuffer(buffer)
        handler.post {
            if (attached && view.holder.surface.isValid) {
                view.updateNativeDimensions(w, h)
                view.drawFrame(bitmap)
            }
        }
    }

    fun requestRedraw(slot: Int) = bitmaps[slot]?.let { bmp ->
        activeViews.find { it.gbaSlot == slot }?.let { v ->
            handler.post { if (v.holder.surface.isValid) v.drawFrame(bmp) }
        }
    }

    fun attach(views: List<GbaOverlayView>) {
        attached = true
        updateViews(views)
    }

    fun updateViews(views: List<GbaOverlayView>) {
        activeViews = views
        views.forEach { if (it.surfaceReady) requestRedraw(it.gbaSlot) }
    }

    fun detach() {
        handler.removeCallbacksAndMessages(null)
        attached = false
        activeViews = emptyList()
    }
}
