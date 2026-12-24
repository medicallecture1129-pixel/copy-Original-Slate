package com.example.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

class PdfRenderCache {
    private val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
    // Zoom re-render-এর বড় bitmap (সর্বোচ্চ ~14Mpx ≈ 56MB) cache-এ না ধরলে
    // প্রতিবার re-render হয়ে ঝাপসা→sharp ঝলক দেখাত; largeHeap আছে বলে
    // cache একটু বড় রাখা হলো।
    private val cacheSizeKb = (maxMemoryKb / 6).coerceIn(16 * 1024, 96 * 1024)

    private val bitmapCache = object : LruCache<String, Bitmap>(cacheSizeKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    private val renderMutex = Mutex()
    private val thumbMutex = Mutex()
    private val thumbRendererLock = Any()
    private var cachedThumbFilePath: String? = null
    private var cachedThumbLastModified: Long = 0L
    private var cachedThumbLength: Long = -1L
    private var cachedThumbPfd: ParcelFileDescriptor? = null
    private var cachedThumbRenderer: PdfRenderer? = null

    /**
     * Render size ঠিক করা: pixel budget ছাড়ালে শুধু height কেটে নয়,
     * width-height দুটোই অনুপাতে কমানো হয়। আগে শুধু height কাটা হতো,
     * ফলে 2800px চওড়া A4 page (2800×3960=11.1Mpx > 10M budget)
     * উল্লম্বভাবে চেপে যেত — লেখা বিকৃত/ঝাপসা লাগত।
     */
    private fun resolveRenderSize(width: Int, ratio: Float, maxPixels: Long): Pair<Int, Int> {
        var w = width.coerceAtLeast(120)
        var h = (w * ratio).toInt().coerceAtLeast(100)
        val pixels = w.toLong() * h.toLong()
        if (pixels > maxPixels) {
            val scale = kotlin.math.sqrt(maxPixels.toDouble() / pixels.toDouble())
            w = (w * scale).toInt().coerceAtLeast(120)
            h = (w * ratio).toInt().coerceAtLeast(100)
        }
        return w to h
    }

    private fun closeThumbRendererLocked() {
        runCatching { cachedThumbRenderer?.close() }
        runCatching { cachedThumbPfd?.close() }
        cachedThumbRenderer = null
        cachedThumbPfd = null
        cachedThumbFilePath = null
        cachedThumbLastModified = 0L
        cachedThumbLength = -1L
    }

    fun invalidateFile(filePath: String) {
        val snapshot = bitmapCache.snapshot()
        snapshot.keys.filter { it.startsWith("$filePath|") }.forEach {
            bitmapCache.remove(it)
        }
        synchronized(thumbRendererLock) {
            if (cachedThumbFilePath == filePath) {
                closeThumbRendererLocked()
            }
        }
    }

    fun clearAll() {
        bitmapCache.evictAll()
        synchronized(thumbRendererLock) {
            closeThumbRendererLocked()
        }
    }

    fun peekCachedPage(
        file: File,
        pageIndex: Int,
        targetWidthPx: Int,
        nightMode: Boolean = false
    ): Bitmap? {
        if (!file.exists() || file.length() == 0L) return null
        val safeWidth = targetWidthPx.coerceIn(120, 3400)
        val key = "${file.absolutePath}|${file.lastModified()}|${file.length()}|$pageIndex|$safeWidth|$nightMode"
        return bitmapCache.get(key)?.takeIf { !it.isRecycled }
    }

    suspend fun getPageAspectRatio(file: File, pageIndex: Int): Float = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext 0.707f
        renderMutex.withLock {
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (pageIndex in 0 until renderer.pageCount) {
                            renderer.openPage(pageIndex).use { page ->
                                if (page.height > 0) page.width.toFloat() / page.height.toFloat() else 0.707f
                            }
                        } else 0.707f
                    }
                }
            }.getOrDefault(0.707f)
        }
    }

    suspend fun renderPage(
        file: File,
        pageIndex: Int,
        targetWidthPx: Int,
        nightMode: Boolean = false
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() == 0L) return@withContext null
        val safeWidth = targetWidthPx.coerceIn(120, 3400)
        val modTime = file.lastModified()
        val filePath = file.absolutePath
        val key = "$filePath|$modTime|${file.length()}|$pageIndex|$safeWidth|$nightMode"
        bitmapCache.get(key)?.takeIf { !it.isRecycled }?.let { return@withContext it }

        val isLightweightThumb = safeWidth <= 560 && !nightMode
        if (isLightweightThumb) {
            return@withContext thumbMutex.withLock {
                bitmapCache.get(key)?.takeIf { !it.isRecycled }?.let { return@withLock it }
                try {
                    synchronized(thumbRendererLock) {
                        // Length too: a same-mtime rewrite (mtime granularity
                        // or a restored timestamp) must not keep serving
                        // pages from the stale renderer/fd.
                        val needsReopen = cachedThumbRenderer == null ||
                            cachedThumbFilePath != filePath ||
                            cachedThumbLastModified != modTime ||
                            cachedThumbLength != file.length()
                        if (needsReopen) {
                            closeThumbRendererLocked()
                            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                            val renderer = PdfRenderer(pfd)
                            cachedThumbPfd = pfd
                            cachedThumbRenderer = renderer
                            cachedThumbFilePath = filePath
                            cachedThumbLastModified = modTime
                            cachedThumbLength = file.length()
                        }
                        val renderer = cachedThumbRenderer ?: return@synchronized null
                        if (pageIndex !in 0 until renderer.pageCount) return@synchronized null
                        renderer.openPage(pageIndex).use { page ->
                            val ratio = if (page.width > 0) page.height.toFloat() / page.width.toFloat() else 1.414f
                            // Thumbnail 1.5x supersample: display-তে downscale
                            // হলে লেখা sharp থাকে, সরাসরি ছোট render upscale/
                            // 1:1 দেখালে ঝাপসা লাগে। Cache key আগের width-ই।
                            val renderWidth = (safeWidth * 3 / 2).coerceAtMost(840)
                            val (thumbW, thumbH) = resolveRenderSize(renderWidth, ratio, 2_200_000L)
                            val cachedThumb = Bitmap.createBitmap(thumbW, thumbH, Bitmap.Config.ARGB_8888)
                            cachedThumb.eraseColor(Color.WHITE)
                            page.render(cachedThumb, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmapCache.put(key, cachedThumb)
                            cachedThumb
                        }
                    }
                } catch (_: OutOfMemoryError) {
                    bitmapCache.evictAll()
                    null
                } catch (_: Throwable) {
                    synchronized(thumbRendererLock) { closeThumbRendererLocked() }
                    null
                }
            }
        }

        renderMutex.withLock {
            bitmapCache.get(key)?.takeIf { !it.isRecycled }?.let { return@withContext it }
            try {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (pageIndex !in 0 until renderer.pageCount) return@withContext null
                        renderer.openPage(pageIndex).use { page ->
                            val ratio = if (page.width > 0) page.height.toFloat() / page.width.toFloat() else 1.414f
                            // ছোট render (thumbnail/cover, night mode-সহ) 1.5x
                            // supersample; বড় page render চাওয়া width-ই।
                            // Budget 14Mpx: 2800px A4 পুরোটা ধরে, 3400px
                            // চাইলে ~3140px-এ নেমে আসে (আগে 2800-তে আটকে
                            // height চেপে যেত) — memory সীমা মাথায় রেখে।
                            val renderWidth = if (safeWidth <= 560) {
                                (safeWidth * 3 / 2).coerceAtMost(840)
                            } else safeWidth
                            val (targetWidth, targetHeight) =
                                resolveRenderSize(renderWidth, ratio, 14_000_000L)
                            val bmp = try {
                                Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                            } catch (_: OutOfMemoryError) {
                                bitmapCache.trimToSize(cacheSizeKb / 3)
                                System.gc()
                                val fallbackW = (targetWidth / 2).coerceAtLeast(360)
                                val fallbackH = (fallbackW * ratio).toInt().coerceAtLeast(360)
                                Bitmap.createBitmap(fallbackW, fallbackH, Bitmap.Config.ARGB_8888)
                            }
                            val canvas = Canvas(bmp)
                            canvas.drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val finalBmp = if (nightMode) {
                                try {
                                    invertBitmapColors(bmp)
                                } catch (_: OutOfMemoryError) {
                                    bitmapCache.evictAll()
                                    bmp
                                }
                            } else bmp
                            if (nightMode && finalBmp !== bmp) bmp.recycle()
                            bitmapCache.put(key, finalBmp)
                            finalBmp
                        }
                    }
                }
            } catch (_: OutOfMemoryError) {
                bitmapCache.evictAll()
                null
            } catch (_: Throwable) {
                null
            }
        }
    }

    private val nightGammaLut = IntArray(256) { v ->
        val lum = v / 255f
        val vNorm = (0.075f + 0.875f * Math.pow((1.0f - lum).toDouble(), 0.70)).toFloat().coerceIn(0.07f, 0.95f)
        val nr = (vNorm * 255f).toInt().coerceIn(18, 241)
        val ng = (vNorm * 255f + 2f).toInt().coerceIn(21, 245)
        val nb = (vNorm * 255f + 5f).toInt().coerceIn(26, 249)
        (nr shl 16) or (ng shl 8) or nb
    }

    private fun invertBitmapColors(src: Bitmap): Bitmap {
        val target = if (src.isMutable) src else src.copy(Bitmap.Config.ARGB_8888, true)
        val w = target.width
        val h = target.height
        val row = IntArray(w)
        val paperDarkRgb = (0x12 shl 16) or (0x15 shl 8) or 0x1C

        for (y in 0 until h) {
            target.getPixels(row, 0, w, 0, y, w, 1)
            for (x in 0 until w) {
                val c = row[x]
                val a = c ushr 24
                if (a == 0) continue
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                val maxC = maxOf(r, g, b)
                val minC = minOf(r, g, b)
                val chroma = maxC - minC

                val outRgb = if (chroma <= 34) {
                    val lumIdx = ((77 * r + 150 * g + 29 * b) ushr 8).coerceIn(0, 255)
                    if (lumIdx >= 240) paperDarkRgb else nightGammaLut[lumIdx]
                } else if (minC > 180 && maxC > 220) {
                    val nr = (20 + (r - minC) * 0.45f).toInt().coerceIn(18, 72)
                    val ng = (24 + (g - minC) * 0.45f).toInt().coerceIn(20, 76)
                    val nb = (32 + (b - minC) * 0.45f).toInt().coerceIn(24, 88)
                    (nr shl 16) or (ng shl 8) or nb
                } else if (maxC < 115) {
                    val boost = (135f / maxC.coerceAtLeast(1)).coerceIn(1f, 2.8f)
                    val nr = (r * boost + 18f).toInt().coerceIn(0, 255)
                    val ng = (g * boost + 18f).toInt().coerceIn(0, 255)
                    val nb = (b * boost + 18f).toInt().coerceIn(0, 255)
                    (nr shl 16) or (ng shl 8) or nb
                } else {
                    (r shl 16) or (g shl 8) or b
                }
                row[x] = (a shl 24) or outRgb
            }
            target.setPixels(row, 0, w, 0, y, w, 1)
        }
        return target
    }
}
