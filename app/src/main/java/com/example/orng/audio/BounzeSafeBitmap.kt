package com.example.orng.audio

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import java.io.InputStream
import kotlin.math.max
import kotlin.math.roundToInt

object BounzeSafeBitmap {

    fun calcSampleSize(rawW: Int, rawH: Int, maxPx: Int): Int {
        if (rawW <= 0 || rawH <= 0 || maxPx <= 0) return 1
        var sample = 1
        while ((rawW / sample) > maxPx * 2 || (rawH / sample) > maxPx * 2) {
            sample *= 2
        }
        if ((rawW / sample) > maxPx || (rawH / sample) > maxPx) {
            sample *= 2
        }
        return sample.coerceAtLeast(1)
    }

    fun decodeByteArray(bytes: ByteArray?, maxPx: Int = 512): Bitmap? {
        if (bytes == null || bytes.isEmpty()) return null
        return try {
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = calcSampleSize(
                    bounds.outWidth,
                    bounds.outHeight,
                    maxPx
                )
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } catch (_: OutOfMemoryError) {
            try {
                val low = BitmapFactory.Options().apply {
                    inSampleSize = 4
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, low)
            } catch (_: Throwable) {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun decodeFile(path: String?, maxPx: Int = 512): Bitmap? {
        if (path.isNullOrBlank()) return null
        return try {
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(path, bounds)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = calcSampleSize(
                    bounds.outWidth,
                    bounds.outHeight,
                    maxPx
                )
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(path, opts)
        } catch (_: OutOfMemoryError) {
            try {
                val low = BitmapFactory.Options().apply {
                    inSampleSize = 4
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                BitmapFactory.decodeFile(path, low)
            } catch (_: Throwable) {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun decodeStream(stream: InputStream?, maxPx: Int = 512): Bitmap? {
        if (stream == null) return null
        return try {
            val maxBytes = 12 * 1024 * 1024
            val buf = ByteArray(16384)
            val out = ByteArrayOutputStream()
            var total = 0
            while (true) {
                val read = stream.read(buf)
                if (read <= 0) break
                total += read
                if (total > maxBytes) return null
                out.write(buf, 0, read)
            }
            decodeByteArray(out.toByteArray(), maxPx)
        } catch (_: Throwable) {
            null
        }
    }

    fun createScaledBounded(
        src: Bitmap,
        reqW: Int,
        reqH: Int,
        filter: Boolean = true,
        maxPx: Int = 512
    ): Bitmap {
        val safeW = reqW.coerceAtLeast(1)
        val safeH = reqH.coerceAtLeast(1)
        val big = max(safeW, safeH)
        val scale = if (big > maxPx) maxPx.toFloat() / big else 1f
        val tw = (safeW * scale).roundToInt().coerceAtLeast(1)
        val th = (safeH * scale).roundToInt().coerceAtLeast(1)
        return try {
            Bitmap.createScaledBitmap(src, tw, th, filter)
        } catch (_: Throwable) {
            src
        }
    }
}
