package com.customkeyboard.app.media

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.Animatable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.LruCache
import android.widget.ImageView
import java.io.IOException
import java.nio.ByteBuffer
import java.util.concurrent.Executor

/** Downloads and decodes (animated) GIF previews into ImageViews, with an in-memory byte cache. */
class MediaLoader(private val executor: Executor) {
    private val main = Handler(Looper.getMainLooper())
    private val cache = object : LruCache<String, ByteArray>(CACHE_BYTES) {
        override fun sizeOf(key: String, value: ByteArray) = value.size
    }

    fun load(url: String, target: ImageView, sizePx: Int) {
        target.tag = url
        target.setImageDrawable(null)
        executor.execute {
            val drawable = try {
                val bytes = cache.get(url) ?: Http.get(url, MAX_PREVIEW_BYTES).also { cache.put(url, it) }
                decode(bytes, sizePx)
            } catch (e: IOException) {
                Log.w(TAG, "Preview failed: ${e.javaClass.simpleName}")
                null
            }
            main.post {
                if (target.tag != url) return@post // the cell was reused for another item
                target.setImageDrawable(drawable)
                (drawable as? Animatable)?.start()
            }
        }
    }

    /** Blocking download for sending; call from a worker thread. */
    fun download(url: String): ByteArray = Http.get(url, MAX_SEND_BYTES)

    private fun decode(bytes: ByteArray, sizePx: Int): Drawable? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) { decoder, info, _ ->
                val longest = maxOf(info.size.width, info.size.height, 1)
                if (longest > sizePx) {
                    val scale = sizePx.toFloat() / longest
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1),
                    )
                }
            }
        } else {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { BitmapDrawable(null, it) }
        }

    private companion object {
        const val TAG = "MediaLoader"
        const val CACHE_BYTES = 24 * 1024 * 1024
        const val MAX_PREVIEW_BYTES = 4 * 1024 * 1024
        const val MAX_SEND_BYTES = 8 * 1024 * 1024
    }
}
