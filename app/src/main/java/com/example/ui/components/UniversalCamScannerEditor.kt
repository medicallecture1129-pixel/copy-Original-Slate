package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.pdf.OcrAndAiService
import com.example.ui.theme.AppIcons
import com.example.ui.theme.EnforceImmersiveStickyIfFullscreen
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.SlateAlertDialog
import com.example.ui.theme.slateBorderEffect
import com.example.ui.theme.slateStyledSurface
import com.example.ui.theme.slateThemeBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class CamScannerFilter(val label: String) {
    ORIGINAL("Original"),
    LIGHTEN("Lighten"),
    ENHANCE("Enhance"),
    MAGIC_PRO("Magic Pro"),
    NO_SHADOW("No Shadow"),
    BW("B&W"),
    ECO("Eco"),
    GRAYSCALE("Grayscale")
}

data class CamScannerBatchItem(
    val id: String = UUID.randomUUID().toString(),
    val sourceBitmap: Bitmap,
    val defaultAutoQuad: List<Offset>,
    val quad: List<Offset> = defaultAutoQuad,
    val autoCropEnabled: Boolean = true,
    val rotationDeg: Int = 0,
    val filter: CamScannerFilter = CamScannerFilter.MAGIC_PRO,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val sharpness: Float = 0.25f,
    val signatureBitmap: Bitmap? = null
)

internal val FULL_BOUNDS_QUAD: List<Offset> = listOf(
    Offset(0f, 0f),
    Offset(1f, 0f),
    Offset(1f, 1f),
    Offset(0f, 1f)
)

internal fun pointToSegmentDistance(p: Offset, a: Offset, b: Offset): Float {
    val abx = b.x - a.x
    val aby = b.y - a.y
    val lenSq = abx * abx + aby * aby
    if (lenSq <= 1e-4f) return hypot(p.x - a.x, p.y - a.y)
    val t = (((p.x - a.x) * abx + (p.y - a.y) * aby) / lenSq).coerceIn(0f, 1f)
    val projX = a.x + t * abx
    val projY = a.y + t * aby
    return hypot(p.x - projX, p.y - projY)
}

internal fun rotateBitmapQuarterTurns(src: Bitmap, rotationDeg: Int): Bitmap {
    val normRot = ((rotationDeg % 360) + 360) % 360
    if (normRot == 0) return src
    val m = Matrix().apply { postRotate(normRot.toFloat()) }
    return runCatching {
        Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
    }.getOrDefault(src)
}

internal fun rotateQuadQuarterTurns(quad: List<Offset>, deltaQuarterTurnsCw: Int): List<Offset> {
    if (quad.size != 4) return quad
    var cur = quad
    val steps = ((deltaQuarterTurnsCw % 4) + 4) % 4
    repeat(steps) {
        // +90 CW maps (x, y) -> (1 - y, x), and shifts [TL, TR, BR, BL] -> [old BL, old TL, old TR, old BR]
        cur = listOf(
            Offset(1f - cur[3].y, cur[3].x),
            Offset(1f - cur[0].y, cur[0].x),
            Offset(1f - cur[1].y, cur[1].x),
            Offset(1f - cur[2].y, cur[2].x)
        )
    }
    return cur
}

internal fun decodeRotatedBitmapFromFile(file: File, maxDim: Int = 2048): Bitmap? {
    if (!file.exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) sample *= 2
    val raw = BitmapFactory.decodeFile(
        file.absolutePath,
        BitmapFactory.Options().apply { inSampleSize = sample }
    ) ?: return null
    val orientation = runCatching {
        ExifInterface(file.absolutePath).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    return applyExifTransform(raw, orientation)
}

internal fun decodeRotatedBitmapFromUri(context: Context, uri: Uri, maxDim: Int = 2000): Bitmap? {
    val tmp = File.createTempFile("camscan_uri_", ".img", context.cacheDir)
    return try {
        val copied = context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tmp).use { output ->
                input.copyTo(output, 16 * 1024)
            }
            true
        } ?: false
        if (!copied || tmp.length() <= 0L) null
        else decodeRotatedBitmapFromFile(tmp, maxDim)
    } finally {
        runCatching { tmp.delete() }
    }
}

internal class EdgeSnapMap(
    val w: Int,
    val h: Int,
    val gx: FloatArray,
    val gy: FloatArray,
    val baselineGrad: Float
)

internal fun buildEdgeSnapMap(src: Bitmap): EdgeSnapMap? {
    if (src.width < 24 || src.height < 24) return null
    val w = 160
    val h = (w * src.height.toFloat() / src.width.toFloat()).roundToInt().coerceIn(64, 240)
    val small = Bitmap.createScaledBitmap(src, w, h, true)
    val px = IntArray(w * h)
    small.getPixels(px, 0, w, 0, 0, w, h)
    if (small !== src && !small.isRecycled) small.recycle()

    val lum = FloatArray(w * h) { i ->
        val c = px[i]
        0.299f * ((c shr 16) and 0xFF) + 0.587f * ((c shr 8) and 0xFF) + 0.114f * (c and 0xFF)
    }
    val chMax = FloatArray(w * h) { i ->
        val c = px[i]
        val r = ((c shr 16) and 0xFF).toFloat()
        val g = ((c shr 8) and 0xFF).toFloat()
        val b = (c and 0xFF).toFloat()
        max(lum[i], max(r, max(g, b)))
    }
    val gx = FloatArray(w * h)
    val gy = FloatArray(w * h)
    var sumGrad = 0.0
    var count = 0
    for (y in 1 until h - 1) {
        val r0 = (y - 1) * w
        val r1 = y * w
        val r2 = (y + 1) * w
        for (x in 1 until w - 1) {
            val sxL = -lum[r0 + x - 1] - 2f * lum[r1 + x - 1] - lum[r2 + x - 1] +
                lum[r0 + x + 1] + 2f * lum[r1 + x + 1] + lum[r2 + x + 1]
            val syL = -lum[r0 + x - 1] - 2f * lum[r0 + x] - lum[r0 + x + 1] +
                lum[r2 + x - 1] + 2f * lum[r2 + x] + lum[r2 + x + 1]
            val sxC = -chMax[r0 + x - 1] - 2f * chMax[r1 + x - 1] - chMax[r2 + x - 1] +
                chMax[r0 + x + 1] + 2f * chMax[r1 + x + 1] + chMax[r2 + x + 1]
            val syC = -chMax[r0 + x - 1] - 2f * chMax[r0 + x] - chMax[r0 + x + 1] +
                chMax[r2 + x - 1] + 2f * chMax[r2 + x] + chMax[r2 + x + 1]
            val ax = max(abs(sxL), abs(sxC))
            val ay = max(abs(syL), abs(syC))
            gx[r1 + x] = ax
            gy[r1 + x] = ay
            sumGrad += (ax + ay)
            count++
        }
    }
    val baseline = if (count > 0) (sumGrad / count).toFloat().coerceAtLeast(10f) else 18f
    return EdgeSnapMap(w, h, gx, gy, baseline)
}

internal fun snapEdgeAlongNormal(
    a: Offset,
    b: Offset,
    edgeMap: EdgeSnapMap?,
    searchRadiusNorm: Float = 0.032f
): Pair<Offset, Offset>? {
    if (edgeMap == null) return null
    val dx = b.x - a.x
    val dy = b.y - a.y
    val len = hypot(dx, dy)
    if (len < 0.05f) return null
    // Unit normal perpendicular to edge segment
    val nx = -dy / len
    val ny = dx / len

    val steps = 21
    val samples = 14
    var bestShift = 0f
    var bestScore = -1f
    val minPeak = (edgeMap.baselineGrad * 1.85f).coerceAtLeast(42f)

    for (s in -steps..steps) {
        val shift = (s.toFloat() / steps) * searchRadiusNorm
        var energySum = 0f
        var validSamples = 0
        for (k in 1 until samples) {
            val t = k.toFloat() / samples.toFloat()
            val pxNorm = a.x + dx * t + nx * shift
            val pyNorm = a.y + dy * t + ny * shift
            if (pxNorm !in 0.005f..0.995f || pyNorm !in 0.005f..0.995f) continue
            val ix = (pxNorm * (edgeMap.w - 1)).roundToInt().coerceIn(1, edgeMap.w - 2)
            val iy = (pyNorm * (edgeMap.h - 1)).roundToInt().coerceIn(1, edgeMap.h - 2)
            val idx = iy * edgeMap.w + ix
            // Weight directional gradient perpendicular to edge + nearby 1px tolerance
            val idxN1 = (iy - 1) * edgeMap.w + ix
            val idxP1 = (iy + 1) * edgeMap.w + ix
            val idxL1 = iy * edgeMap.w + (ix - 1)
            val idxR1 = iy * edgeMap.w + (ix + 1)
            val localGx = max(edgeMap.gx[idx], max(edgeMap.gx[idxL1], edgeMap.gx[idxR1]) * 0.85f)
            val localGy = max(edgeMap.gy[idx], max(edgeMap.gy[idxN1], edgeMap.gy[idxP1]) * 0.85f)
            val dirEnergy = abs(nx) * localGx + abs(ny) * localGy
            energySum += dirEnergy
            validSamples++
        }
        if (validSamples >= 6) {
            val avgEnergy = energySum / validSamples
            // Slight bias toward minimal offset when energies are tied
            val distPenalty = abs(shift) * 180f
            val score = avgEnergy - distPenalty
            if (avgEnergy >= minPeak && score > bestScore) {
                bestScore = score
                bestShift = shift
            }
        }
    }

    if (bestScore < 0f) return null
    val ox = nx * bestShift
    val oy = ny * bestShift
    val snappedA = Offset((a.x + ox).coerceIn(0f, 1f), (a.y + oy).coerceIn(0f, 1f))
    val snappedB = Offset((b.x + ox).coerceIn(0f, 1f), (b.y + oy).coerceIn(0f, 1f))
    return snappedA to snappedB
}

internal fun snapCornerToPaperEdge(
    pt: Offset,
    edgeMap: EdgeSnapMap?,
    searchRadiusNorm: Float = 0.030f
): Offset? {
    if (edgeMap == null) return null
    val cx = (pt.x * (edgeMap.w - 1)).roundToInt().coerceIn(1, edgeMap.w - 2)
    val cy = (pt.y * (edgeMap.h - 1)).roundToInt().coerceIn(1, edgeMap.h - 2)
    val rx = (searchRadiusNorm * edgeMap.w).roundToInt().coerceIn(2, 8)
    val ry = (searchRadiusNorm * edgeMap.h).roundToInt().coerceIn(2, 8)
    val minPeak = (edgeMap.baselineGrad * 2.2f).coerceAtLeast(58f)

    var bestX = cx
    var bestY = cy
    var bestScore = -1f
    for (y in (cy - ry).coerceAtLeast(1)..(cy + ry).coerceAtMost(edgeMap.h - 2)) {
        for (x in (cx - rx).coerceAtLeast(1)..(cx + rx).coerceAtMost(edgeMap.w - 2)) {
            val idx = y * edgeMap.w + x
            val mag = edgeMap.gx[idx] + edgeMap.gy[idx]
            val dist = hypot((x - cx).toFloat(), (y - cy).toFloat()) * 4f
            val score = mag - dist
            if (mag >= minPeak && score > bestScore) {
                bestScore = score
                bestX = x
                bestY = y
            }
        }
    }
    if (bestScore < 0f) return null
    return Offset(
        (bestX.toFloat() / (edgeMap.w - 1)).coerceIn(0f, 1f),
        (bestY.toFloat() / (edgeMap.h - 1)).coerceIn(0f, 1f)
    )
}

private fun applyExifTransform(raw: Bitmap, orientation: Int): Bitmap {
    val m = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.preScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.preScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            m.postRotate(90f)
            m.preScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            m.postRotate(270f)
            m.preScale(-1f, 1f)
        }
        else -> return raw
    }
    val rotated = runCatching {
        Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
    }.getOrDefault(raw)
    if (rotated !== raw) raw.recycle()
    return rotated
}

internal fun warpPerspectiveSafe(
    src: Bitmap,
    quad: List<Offset>,
    rotationDeg: Int,
    targetAspect: Float? = null,
    maxDim: Int = 2000
): Bitmap {
    val rotated = rotateBitmapQuarterTurns(src, rotationDeg)
    val shouldRecycleRotated = rotated !== src
    val safeQuad = if (quad.size == 4) quad else FULL_BOUNDS_QUAD
    val sw = rotated.width.toFloat().coerceAtLeast(1f)
    val sh = rotated.height.toFloat().coerceAtLeast(1f)
    val p0 = Offset(safeQuad[0].x * sw, safeQuad[0].y * sh)
    val p1 = Offset(safeQuad[1].x * sw, safeQuad[1].y * sh)
    val p2 = Offset(safeQuad[2].x * sw, safeQuad[2].y * sh)
    val p3 = Offset(safeQuad[3].x * sw, safeQuad[3].y * sh)

    val topEdge = hypot(p1.x - p0.x, p1.y - p0.y)
    val botEdge = hypot(p2.x - p3.x, p2.y - p3.y)
    val leftEdge = hypot(p3.x - p0.x, p3.y - p0.y)
    val rightEdge = hypot(p2.x - p1.x, p2.y - p1.y)

    var outW = max(topEdge, botEdge).roundToInt().coerceAtLeast(64)
    var outH = max(leftEdge, rightEdge).roundToInt().coerceAtLeast(64)
    if (targetAspect != null && targetAspect > 0.1f) {
        outH = (outW / targetAspect).roundToInt().coerceAtLeast(64)
    }
    val longest = max(outW, outH)
    if (longest > maxDim) {
        val scale = maxDim.toFloat() / longest.toFloat()
        outW = (outW * scale).roundToInt().coerceAtLeast(64)
        outH = (outH * scale).roundToInt().coerceAtLeast(64)
    }

    val srcPts = floatArrayOf(p0.x, p0.y, p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
    val dstPts = floatArrayOf(0f, 0f, outW.toFloat(), 0f, outW.toFloat(), outH.toFloat(), 0f, outH.toFloat())
    val warpMatrix = Matrix()
    val ok = warpMatrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)

    val warped = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(warped)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    if (ok) {
        canvas.drawBitmap(rotated, warpMatrix, paint)
    } else {
        canvas.drawBitmap(rotated, null, android.graphics.RectF(0f, 0f, outW.toFloat(), outH.toFloat()), paint)
    }
    if (shouldRecycleRotated && !rotated.isRecycled) rotated.recycle()
    return warped
}

internal fun applyCamScannerEffect(
    warped: Bitmap,
    filter: CamScannerFilter,
    brightness: Float = 0f,
    contrast: Float = 1f,
    sharpness: Float = 0.25f,
    applyToneAdjustments: Boolean = true,
    recycleInput: Boolean = false
): Bitmap {
    var working = when (filter) {
        CamScannerFilter.ORIGINAL -> warped.copy(Bitmap.Config.ARGB_8888, true)
        CamScannerFilter.LIGHTEN -> {
            val out = Bitmap.createBitmap(warped.width, warped.height, Bitmap.Config.ARGB_8888)
            val cm = ColorMatrix(
                floatArrayOf(
                    1.14f, 0f, 0f, 0f, 24f,
                    0f, 1.14f, 0f, 0f, 24f,
                    0f, 0f, 1.14f, 0f, 24f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(cm)
            }
            android.graphics.Canvas(out).drawBitmap(warped, 0f, 0f, p)
            out
        }
        CamScannerFilter.ENHANCE -> {
            val copy = warped.copy(Bitmap.Config.ARGB_8888, true)
            applyIlluminationDocEnhance(copy, gridSize = 12, boostColor = false, shadowAggressive = false, recycleSrc = true)
        }
        CamScannerFilter.MAGIC_PRO -> {
            val copy = warped.copy(Bitmap.Config.ARGB_8888, true)
            applyIlluminationDocEnhance(copy, gridSize = 12, boostColor = true, shadowAggressive = false, recycleSrc = true)
        }
        CamScannerFilter.NO_SHADOW -> {
            val copy = warped.copy(Bitmap.Config.ARGB_8888, true)
            applyIlluminationDocEnhance(copy, gridSize = 16, boostColor = false, shadowAggressive = true, recycleSrc = true)
        }
        CamScannerFilter.BW -> {
            val copy = warped.copy(Bitmap.Config.ARGB_8888, true)
            val noShadow = applyIlluminationDocEnhance(copy, gridSize = 14, boostColor = false, shadowAggressive = true, recycleSrc = true)
            applyAdaptiveLocalThreshold(noShadow, ecoMode = false, recycleSrc = true)
        }
        CamScannerFilter.ECO -> {
            val copy = warped.copy(Bitmap.Config.ARGB_8888, true)
            val clean = applyIlluminationDocEnhance(copy, gridSize = 14, boostColor = false, shadowAggressive = true, recycleSrc = true)
            applyAdaptiveLocalThreshold(clean, ecoMode = true, recycleSrc = true)
        }
        CamScannerFilter.GRAYSCALE -> {
            val copy = warped.copy(Bitmap.Config.ARGB_8888, true)
            val balanced = applyIlluminationDocEnhance(copy, gridSize = 10, boostColor = false, shadowAggressive = false, recycleSrc = true)
            val grayOut = Bitmap.createBitmap(balanced.width, balanced.height, Bitmap.Config.ARGB_8888)
            val gray = ColorMatrix().apply { setSaturation(0f) }
            val tone = ColorMatrix(
                floatArrayOf(
                    1.06f, 0f, 0f, 0f, -6f,
                    0f, 1.06f, 0f, 0f, -6f,
                    0f, 0f, 1.06f, 0f, -6f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            gray.postConcat(tone)
            val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(gray)
            }
            android.graphics.Canvas(grayOut).drawBitmap(balanced, 0f, 0f, p)
            if (balanced !== grayOut) balanced.recycle()
            grayOut
        }
    }

    if (recycleInput && working !== warped && !warped.isRecycled) {
        warped.recycle()
    }

    if (sharpness > 0.05f) {
        working = applyVariableSharpness(working, sharpness.coerceIn(0f, 1f), recycleSrc = true)
    }

    if (applyToneAdjustments && (abs(brightness) > 0.01f || abs(contrast - 1f) > 0.01f)) {
        val adjOut = Bitmap.createBitmap(working.width, working.height, Bitmap.Config.ARGB_8888)
        val cVal = contrast.coerceIn(0.4f, 2.2f)
        val t = 128f * (1f - cVal) + brightness.coerceIn(-0.6f, 0.6f) * 140f
        val toneMat = ColorMatrix(
            floatArrayOf(
                cVal, 0f, 0f, 0f, t,
                0f, cVal, 0f, 0f, t,
                0f, 0f, cVal, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )
        )
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(toneMat)
        }
        android.graphics.Canvas(adjOut).drawBitmap(working, 0f, 0f, p)
        if (working !== adjOut) working.recycle()
        working = adjOut
    }

    return working
}

internal fun applyIlluminationDocEnhance(
    bmp: Bitmap,
    gridSize: Int,
    boostColor: Boolean,
    shadowAggressive: Boolean,
    recycleSrc: Boolean
): Bitmap {
    val w = bmp.width
    val h = bmp.height
    if (w < 16 || h < 16) return bmp
    val pixels = IntArray(w * h)
    bmp.getPixels(pixels, 0, w, 0, 0, w, h)

    val gw = gridSize.coerceIn(8, 20)
    val gh = gridSize.coerceIn(8, 20)
    val bgR = FloatArray(gw * gh) { 242f }
    val bgG = FloatArray(gw * gh) { 242f }
    val bgB = FloatArray(gw * gh) { 242f }

    for (gy in 0 until gh) {
        val y0 = gy * h / gh
        val y1 = ((gy + 1) * h / gh).coerceAtMost(h)
        for (gx in 0 until gw) {
            val x0 = gx * w / gw
            val x1 = ((gx + 1) * w / gw).coerceAtMost(w)
            var bestLum = 0
            var bestC = 0xFFFFFFFF.toInt()
            val stepY = ((y1 - y0) / 8).coerceAtLeast(1)
            val stepX = ((x1 - x0) / 8).coerceAtLeast(1)
            var y = y0
            while (y < y1) {
                var x = x0
                while (x < x1) {
                    val c = pixels[y * w + x]
                    val r = (c shr 16) and 0xFF
                    val g = (c shr 8) and 0xFF
                    val b = c and 0xFF
                    val lum = (r * 3 + g * 6 + b) / 10
                    if (lum > bestLum) {
                        bestLum = lum
                        bestC = c
                    }
                    x += stepX
                }
                y += stepY
            }
            val minFloor = if (shadowAggressive) 78 else 115
            val idx = gy * gw + gx
            bgR[idx] = ((bestC shr 16) and 0xFF).coerceIn(minFloor, 255).toFloat()
            bgG[idx] = ((bestC shr 8) and 0xFF).coerceIn(minFloor, 255).toFloat()
            bgB[idx] = (bestC and 0xFF).coerceIn(minFloor, 255).toFloat()
        }
    }

    val gain = when {
        shadowAggressive -> 1.09f
        boostColor -> 1.06f
        else -> 1.02f
    }
    val paperCutoff = if (shadowAggressive) 206f else 224f
    val contrastSlope = if (shadowAggressive) 1.28f else 1.18f

    for (y in 0 until h) {
        val fy = ((y.toFloat() / h) * (gh - 1)).coerceIn(0f, (gh - 1.001f))
        val gy0 = fy.toInt()
        val ty = fy - gy0
        val gy1 = (gy0 + 1).coerceAtMost(gh - 1)
        val row = y * w
        for (x in 0 until w) {
            val fx = ((x.toFloat() / w) * (gw - 1)).coerceIn(0f, (gw - 1.001f))
            val gx0 = fx.toInt()
            val tx = fx - gx0
            val gx1 = (gx0 + 1).coerceAtMost(gw - 1)

            val i00 = gy0 * gw + gx0
            val i10 = gy0 * gw + gx1
            val i01 = gy1 * gw + gx0
            val i11 = gy1 * gw + gx1

            val refR = (bgR[i00] * (1f - tx) + bgR[i10] * tx) * (1f - ty) + (bgR[i01] * (1f - tx) + bgR[i11] * tx) * ty
            val refG = (bgG[i00] * (1f - tx) + bgG[i10] * tx) * (1f - ty) + (bgG[i01] * (1f - tx) + bgG[i11] * tx) * ty
            val refB = (bgB[i00] * (1f - tx) + bgB[i10] * tx) * (1f - ty) + (bgB[i01] * (1f - tx) + bgB[i11] * tx) * ty

            val c = pixels[row + x]
            var nr = ((c shr 16) and 0xFF) / refR * 255f * gain
            var ng = ((c shr 8) and 0xFF) / refG * 255f * gain
            var nb = (c and 0xFF) / refB * 255f * gain

            val lum = (nr + ng + nb) / 3f
            if (lum > paperCutoff) {
                val denom = (255f - paperCutoff).coerceAtLeast(1f)
                val boost = ((lum - paperCutoff) / denom).coerceIn(0f, 1f)
                nr += (255f - nr) * boost
                ng += (255f - ng) * boost
                nb += (255f - nb) * boost
            } else {
                nr = paperCutoff - (paperCutoff - nr) * contrastSlope
                ng = paperCutoff - (paperCutoff - ng) * contrastSlope
                nb = paperCutoff - (paperCutoff - nb) * contrastSlope
                if (boostColor) {
                    val avg = (nr + ng + nb) / 3f
                    nr = avg + (nr - avg) * 1.24f
                    ng = avg + (ng - avg) * 1.24f
                    nb = avg + (nb - avg) * 1.24f
                }
            }
            val rI = nr.roundToInt().coerceIn(0, 255)
            val gI = ng.roundToInt().coerceIn(0, 255)
            val bI = nb.roundToInt().coerceIn(0, 255)
            pixels[row + x] = (c and 0xFF000000.toInt()) or (rI shl 16) or (gI shl 8) or bI
        }
    }

    val out = if (bmp.isMutable) {
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        bmp
    } else {
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
            it.setPixels(pixels, 0, w, 0, 0, w, h)
            if (recycleSrc && !bmp.isRecycled) bmp.recycle()
        }
    }
    return out
}

/**
 * O(W*H) Integral-Image Bradley Adaptive Local Thresholding for razor-sharp black-on-white
 * document scans (B&W) and ink-saving crisp charcoal/white scans (Eco) even across deep folds.
 */
internal fun applyAdaptiveLocalThreshold(bmp: Bitmap, ecoMode: Boolean, recycleSrc: Boolean): Bitmap {
    val w = bmp.width
    val h = bmp.height
    if (w < 8 || h < 8) return bmp
    val pixels = IntArray(w * h)
    bmp.getPixels(pixels, 0, w, 0, 0, w, h)

    val lum = IntArray(w * h)
    val integral = LongArray((w + 1) * (h + 1))
    val iw = w + 1
    for (y in 0 until h) {
        val rowOff = y * w
        val intRow = (y + 1) * iw
        val intPrev = y * iw
        var rowSum = 0L
        for (x in 0 until w) {
            val c = pixels[rowOff + x]
            val l = (((c shr 16) and 0xFF) * 3 + ((c shr 8) and 0xFF) * 6 + (c and 0xFF)) / 10
            lum[rowOff + x] = l
            rowSum += l.toLong()
            integral[intRow + x + 1] = integral[intPrev + x + 1] + rowSum
        }
    }

    val radius = (min(w, h) / 26).coerceIn(10, 44)
    val tBias = if (ecoMode) 0.145f else 0.125f
    val softBand = if (ecoMode) 18f else 14f
    val inkFloorVal = if (ecoMode) 52f else 12f

    for (y in 0 until h) {
        val y0 = (y - radius).coerceAtLeast(0)
        val y1 = (y + radius).coerceAtMost(h - 1)
        val rowOff = y * w
        val rowTop = y0 * iw
        val rowBot = (y1 + 1) * iw
        for (x in 0 until w) {
            val x0 = (x - radius).coerceAtLeast(0)
            val x1 = (x + radius).coerceAtMost(w - 1)
            val area = ((x1 - x0 + 1) * (y1 - y0 + 1)).toFloat().coerceAtLeast(1f)
            val sum = integral[rowBot + x1 + 1] - integral[rowBot + x0] - integral[rowTop + x1 + 1] + integral[rowTop + x0]
            val localMean = sum.toFloat() / area

            val pxLum = lum[rowOff + x].toFloat()
            val thresh = (localMean * (1f - tBias)).coerceIn(48f, 226f)
            val c = pixels[rowOff + x]

            val alphaMask = when {
                pxLum < 52f -> 0f
                pxLum > 234f && pxLum >= localMean * 0.94f -> 1f
                pxLum <= thresh - softBand -> 0f
                pxLum >= thresh + softBand -> 1f
                else -> ((pxLum - (thresh - softBand)) / (2f * softBand)).coerceIn(0f, 1f)
            }

            if (ecoMode) {
                // Keep subtle dark ink (charcoal 52..255) & preserve colored highlighter ink when saturated
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val sat = max(r, max(g, b)) - min(r, min(g, b))
                if (alphaMask < 0.85f && sat > 42) {
                    val liftFactor = 0.25f + 0.75f * alphaMask
                    val nr = (r + (255 - r) * (liftFactor * 0.35f)).roundToInt().coerceIn(0, 255)
                    val ng = (g + (255 - g) * (liftFactor * 0.35f)).roundToInt().coerceIn(0, 255)
                    val nb = (b + (255 - b) * (liftFactor * 0.35f)).roundToInt().coerceIn(0, 255)
                    pixels[rowOff + x] = (c and 0xFF000000.toInt()) or (nr shl 16) or (ng shl 8) or nb
                } else {
                    val v = (inkFloorVal + (255f - inkFloorVal) * alphaMask).roundToInt().coerceIn(0, 255)
                    pixels[rowOff + x] = (c and 0xFF000000.toInt()) or (v shl 16) or (v shl 8) or v
                }
            } else {
                val v = (inkFloorVal + (255f - inkFloorVal) * alphaMask).roundToInt().coerceIn(0, 255)
                pixels[rowOff + x] = (c and 0xFF000000.toInt()) or (v shl 16) or (v shl 8) or v
            }
        }
    }

    return if (bmp.isMutable) {
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        bmp
    } else {
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
            it.setPixels(pixels, 0, w, 0, 0, w, h)
            if (recycleSrc && !bmp.isRecycled) bmp.recycle()
        }
    }
}

internal fun applyVariableSharpness(bmp: Bitmap, amount: Float, recycleSrc: Boolean): Bitmap {
    val w = bmp.width
    val h = bmp.height
    if (w < 8 || h < 8 || amount <= 0.05f) return bmp
    val k = (amount * 0.45f).coerceIn(0f, 0.48f)
    val centerW = 1f + 4f * k
    val srcRowPrev = IntArray(w)
    val srcRowCur = IntArray(w)
    val srcRowNext = IntArray(w)
    val outRow = IntArray(w)

    val res = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    bmp.getPixels(srcRowPrev, 0, w, 0, 0, w, 1)
    res.setPixels(srcRowPrev, 0, w, 0, 0, w, 1)
    bmp.getPixels(srcRowCur, 0, w, 0, 1, w, 1)

    for (y in 1 until h - 1) {
        bmp.getPixels(srcRowNext, 0, w, 0, y + 1, w, 1)
        outRow[0] = srcRowCur[0]
        outRow[w - 1] = srcRowCur[w - 1]
        for (x in 1 until w - 1) {
            val c = srcRowCur[x]
            val u = srcRowPrev[x]
            val d = srcRowNext[x]
            val l = srcRowCur[x - 1]
            val r = srcRowCur[x + 1]

            val rOut = (((c shr 16) and 0xFF) * centerW - (((u shr 16) and 0xFF) + ((d shr 16) and 0xFF) + ((l shr 16) and 0xFF) + ((r shr 16) and 0xFF)) * k)
                .roundToInt().coerceIn(0, 255)
            val gOut = (((c shr 8) and 0xFF) * centerW - (((u shr 8) and 0xFF) + ((d shr 8) and 0xFF) + ((l shr 8) and 0xFF) + ((r shr 8) and 0xFF)) * k)
                .roundToInt().coerceIn(0, 255)
            val bOut = ((c and 0xFF) * centerW - ((u and 0xFF) + (d and 0xFF) + (l and 0xFF) + (r and 0xFF)) * k)
                .roundToInt().coerceIn(0, 255)
            outRow[x] = (c and 0xFF000000.toInt()) or (rOut shl 16) or (gOut shl 8) or bOut
        }
        res.setPixels(outRow, 0, w, 0, y, w, 1)
        System.arraycopy(srcRowCur, 0, srcRowPrev, 0, w)
        System.arraycopy(srcRowNext, 0, srcRowCur, 0, w)
    }
    bmp.getPixels(srcRowNext, 0, w, 0, h - 1, w, 1)
    res.setPixels(srcRowNext, 0, w, 0, h - 1, w, 1)
    if (recycleSrc && !bmp.isRecycled) bmp.recycle()
    return res
}

internal fun compositeSignatureOverlay(docBmp: Bitmap, sigBmp: Bitmap?): Bitmap {
    if (sigBmp == null || sigBmp.isRecycled) return docBmp
    val out = if (docBmp.isMutable) docBmp else docBmp.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = android.graphics.Canvas(out)
    val targetW = (out.width * 0.28f).roundToInt().coerceAtLeast(48)
    val sigRatio = sigBmp.height.toFloat() / sigBmp.width.coerceAtLeast(1).toFloat()
    val targetH = (targetW * sigRatio).roundToInt().coerceAtLeast(24)
    val left = (out.width - targetW - out.width * 0.06f).roundToInt().coerceAtLeast(8)
    val top = (out.height - targetH - out.height * 0.06f).roundToInt().coerceAtLeast(8)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    canvas.drawBitmap(sigBmp, null, android.graphics.Rect(left, top, left + targetW, top + targetH), paint)
    if (out !== docBmp && !docBmp.isRecycled) docBmp.recycle()
    return out
}

internal fun saveBitmapsToPicturesSlate(context: Context, bitmaps: List<Bitmap>, prefix: String = "SLATE_Scan"): Int {
    var savedCount = 0
    val stamp = System.currentTimeMillis()
    bitmaps.forEachIndexed { idx, bmp ->
        val fileName = "${prefix}_${stamp}_${idx + 1}.jpg"
        val saved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/SLATE")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                runCatching {
                    resolver.openOutputStream(uri)?.use { out ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
                    }
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }.isSuccess
            } else false
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "SLATE")
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, fileName)
            runCatching {
                FileOutputStream(outFile).use { out ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
                }
            }.isSuccess
        }
        if (saved) savedCount++
    }
    return savedCount
}

/**
 * Wrapper dialog used by Flow 3 (PDF Editor -> Insert Gallery Images) to send picked files
 * through the full 2-step CamScanner Perspective Crop & Effect Editor before inserting onto the PDF page.
 */
@Composable
fun CamScannerFilesEditorDialog(
    files: List<File>,
    isFullscreen: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (List<Bitmap>) -> Unit
) {
    val batchItems = remember { mutableStateListOf<CamScannerBatchItem>() }
    var isDecoding by remember { mutableStateOf(true) }

    LaunchedEffect(files) {
        isDecoding = true
        val decoded = withContext(Dispatchers.IO) {
            files.mapNotNull { f ->
                val bmp = decodeRotatedBitmapFromFile(f, maxDim = 2000) ?: return@mapNotNull null
                val quad = withContext(Dispatchers.Default) { detectDocumentQuad(bmp) }
                CamScannerBatchItem(
                    sourceBitmap = bmp,
                    defaultAutoQuad = quad,
                    quad = quad,
                    autoCropEnabled = true,
                    filter = CamScannerFilter.ORIGINAL
                )
            }
        }
        batchItems.clear()
        batchItems.addAll(decoded)
        isDecoding = false
        if (decoded.isEmpty()) onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = !isFullscreen)
    ) {
        EnforceImmersiveStickyIfFullscreen(isFullscreen)
        if (isDecoding) {
            Box(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        "Preparing image studio...",
                        color = MaterialTheme.colorScheme.onBackground,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else if (batchItems.isNotEmpty()) {
            UniversalCamScannerEditor(
                items = batchItems,
                title = "Adjust & Filter",
                confirmLabel = "Insert",
                isFullscreen = isFullscreen,
                onConfirm = onConfirm,
                onCancel = onDismiss
            )
        }
    }
}

/**
 * Universal CamScanner-style 2-Step Picture Crop & Document Effect Editor.
 * Step 1: Dark perspective crop canvas with >= 48dp corner & full edge-line touch handles,
 *         2.4x Zoom Loupe, Auto edge-detection toggle (ON/OFF), rotate -90/+90, and batch strip.
 * Step 2: Effect Editor with Original / Lighten / Enhance / Magic Pro / No Shadow / B&W presets,
 *         GPU live Brightness/Contrast + off-thread proxy Sharpness/Filter, Compare toggle,
 *         offline ML Kit Extract Text (OCR), quick Signature pad, and Save JPG / Confirm.
 */
@Composable
fun UniversalCamScannerEditor(
    items: SnapshotStateList<CamScannerBatchItem>,
    title: String = "Document Studio",
    showTitleInput: Boolean = false,
    documentTitle: String = "",
    onDocumentTitleChange: (String) -> Unit = {},
    confirmLabel: String = "Done",
    allowSaveGallery: Boolean = false,
    allowAddMore: Boolean = false,
    onAddMore: (() -> Unit)? = null,
    isFullscreen: Boolean = false,
    onConfirm: (List<Bitmap>) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current

    if (items.isEmpty()) {
        onCancel()
        return
    }

    var selectedIdx by remember { mutableIntStateOf(0) }
    val safeIdx = selectedIdx.coerceIn(0, items.lastIndex)
    val cur = items[safeIdx]

    var step by remember { mutableIntStateOf(0) } // 0 = Crop, 1 = Effect Editor
    var showAdjustSliders by remember { mutableStateOf(false) }
    var isComparingOriginal by remember { mutableStateOf(false) }
    var isProcessingFinal by remember { mutableStateOf(false) }
    var isExtractingOcr by remember { mutableStateOf(false) }
    var extractedOcrText by remember { mutableStateOf<String?>(null) }
    var showSignaturePad by remember { mutableStateOf(false) }
    var isSavingGallery by remember { mutableStateOf(false) }

    val cs = MaterialTheme.colorScheme
    val slateTheme = LocalSlateTheme.current
    val appAccent = slateTheme.accent
    val onAppAccent = slateTheme.accentFg
    val appBg = Color.Transparent
    val barBg = slateTheme.solidDockBg
    val cardBg = slateTheme.solidSurface2
    val canvasBg = cs.surfaceContainerLowest
    val snapHighlight = slateTheme.secondary
    val hitRadiusPx = with(density) { max(48.dp.toPx(), 108f) }

    BackHandler {
        when {
            extractedOcrText != null -> extractedOcrText = null
            showSignaturePad -> showSignaturePad = false
            step == 1 -> step = 0
            else -> onCancel()
        }
    }

    fun updateCurrent(transform: (CamScannerBatchItem) -> CamScannerBatchItem) {
        if (safeIdx in items.indices) {
            items[safeIdx] = transform(items[safeIdx])
        }
    }

    val rotatedCropDisplayBmp = remember(cur.id, cur.sourceBitmap, cur.rotationDeg) {
        rotateBitmapQuarterTurns(cur.sourceBitmap, cur.rotationDeg)
    }

    // Build directional Sobel edge map for magnetic page-border snapping
    val edgeSnapMap by produceState<EdgeSnapMap?>(initialValue = null, rotatedCropDisplayBmp) {
        value = withContext(Dispatchers.Default) {
            buildEdgeSnapMap(rotatedCropDisplayBmp)
        }
    }

    // Off-thread proxy warp + filter for Step 2 (brightness/contrast applied via GPU ColorFilter while scrubbing)
    var debouncedSharpness by remember { mutableFloatStateOf(cur.sharpness) }
    LaunchedEffect(cur.id, cur.sharpness) {
        delay(80)
        debouncedSharpness = cur.sharpness
    }

    val warpedProxyBmp by produceState<Bitmap?>(
        initialValue = null,
        key1 = step,
        key2 = cur.id,
        key3 = Triple(cur.quad, cur.rotationDeg, safeIdx)
    ) {
        if (step != 1) {
            value = null
        } else {
            value = withContext(Dispatchers.Default) {
                warpPerspectiveSafe(
                    src = cur.sourceBitmap,
                    quad = cur.quad,
                    rotationDeg = cur.rotationDeg,
                    targetAspect = null,
                    maxDim = 1100
                )
            }
        }
    }

    val effectProxyBmp by produceState<Bitmap?>(
        initialValue = null,
        key1 = warpedProxyBmp,
        key2 = cur.filter,
        key3 = debouncedSharpness
    ) {
        val base = warpedProxyBmp
        if (base == null || step != 1) {
            value = null
        } else {
            value = withContext(Dispatchers.Default) {
                applyCamScannerEffect(
                    warped = base,
                    filter = cur.filter,
                    brightness = 0f,
                    contrast = 1f,
                    sharpness = debouncedSharpness,
                    applyToneAdjustments = false,
                    recycleInput = false
                )
            }
        }
    }

    // Live tiny filter preview thumbnails for the bottom strip (matching CamScanner-style thumbnail cards)
    val filterThumbnails by produceState<Map<CamScannerFilter, Bitmap>>(
        initialValue = emptyMap(),
        key1 = warpedProxyBmp
    ) {
        val base = warpedProxyBmp
        if (base == null || base.isRecycled) {
            value = emptyMap()
        } else {
            value = withContext(Dispatchers.Default) {
                val tw = 112
                val th = (tw * base.height.toFloat() / base.width.coerceAtLeast(1).toFloat())
                    .roundToInt().coerceIn(72, 168)
                val tinyBase = Bitmap.createScaledBitmap(base, tw, th, true)
                val map = LinkedHashMap<CamScannerFilter, Bitmap>()
                CamScannerFilter.entries.forEach { flt ->
                    map[flt] = applyCamScannerEffect(
                        warped = tinyBase,
                        filter = flt,
                        brightness = 0f,
                        contrast = 1f,
                        sharpness = 0.2f,
                        applyToneAdjustments = false,
                        recycleInput = false
                    )
                }
                if (tinyBase !== base && !tinyBase.isRecycled) tinyBase.recycle()
                map
            }
        }
    }

    val gpuToneFilter = remember(cur.brightness, cur.contrast, isComparingOriginal) {
        if (isComparingOriginal || (abs(cur.brightness) <= 0.01f && abs(cur.contrast - 1f) <= 0.01f)) {
            null
        } else {
            val cVal = cur.contrast.coerceIn(0.4f, 2.2f)
            val t = 128f * (1f - cVal) + cur.brightness.coerceIn(-0.6f, 0.6f) * 140f
            ColorFilter.colorMatrix(
                androidx.compose.ui.graphics.ColorMatrix(
                    floatArrayOf(
                        cVal, 0f, 0f, 0f, t,
                        0f, cVal, 0f, 0f, t,
                        0f, 0f, cVal, 0f, t,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .slateThemeBackground()
            .then(if (isFullscreen) Modifier else Modifier.statusBarsPadding().navigationBarsPadding())
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar matching app's Material 3 surface styling
            Surface(color = barBg, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = {
                            if (step == 1) step = 0 else onCancel()
                        }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = cs.onSurface
                            )
                        }
                        Text(
                            text = if (step == 0) {
                                if (items.size > 1) "Crop (${safeIdx + 1}/${items.size})" else "Crop & Align"
                            } else title,
                            color = cs.onSurface,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (step == 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Auto Snap",
                                color = if (cur.autoCropEnabled) appAccent else cs.onSurfaceVariant,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Switch(
                                checked = cur.autoCropEnabled,
                                onCheckedChange = { enableAuto ->
                                    updateCurrent {
                                        it.copy(
                                            autoCropEnabled = enableAuto,
                                            quad = if (enableAuto) it.defaultAutoQuad else FULL_BOUNDS_QUAD
                                        )
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = onAppAccent,
                                    checkedTrackColor = appAccent,
                                    uncheckedThumbColor = cs.outline,
                                    uncheckedTrackColor = cs.surfaceContainerHighest
                                )
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isComparingOriginal) appAccent else cardBg,
                            border = BorderStroke(1.dp, if (isComparingOriginal) appAccent else cs.outlineVariant),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onPress = {
                                            isComparingOriginal = true
                                            tryAwaitRelease()
                                            isComparingOriginal = false
                                        },
                                        onTap = {
                                            isComparingOriginal = !isComparingOriginal
                                        }
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.SwapHoriz,
                                    contentDescription = null,
                                    tint = if (isComparingOriginal) onAppAccent else cs.onSurface,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isComparingOriginal) "Original" else "Compare",
                                    color = if (isComparingOriginal) onAppAccent else cs.onSurface,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            if (showTitleInput) {
                OutlinedTextField(
                    value = documentTitle,
                    onValueChange = onDocumentTitleChange,
                    label = { Text("PDF File Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = appAccent,
                        unfocusedBorderColor = cs.outlineVariant,
                        cursorColor = appAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            // Main Canvas Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(appBg)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (step == 0) {
                    var boxSize by remember { mutableStateOf(IntSize.Zero) }
                    var activeDragHandle by remember { mutableIntStateOf(-1) }
                    var loupeFocalNorm by remember { mutableStateOf<Offset?>(null) }
                    var rawDragQuad by remember { mutableStateOf<List<Offset>?>(null) }
                    var snappedHandleIdx by remember { mutableIntStateOf(-1) }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(canvasBg)
                            .border(1.dp, cs.outlineVariant, RoundedCornerShape(16.dp))
                            .onSizeChanged { boxSize = it },
                        contentAlignment = Alignment.Center
                    ) {
                        val bW = boxSize.width.toFloat().coerceAtLeast(1f)
                        val bH = boxSize.height.toFloat().coerceAtLeast(1f)
                        val imgAspect = rotatedCropDisplayBmp.width.toFloat() / rotatedCropDisplayBmp.height.coerceAtLeast(1).toFloat()
                        val boxAspect = bW / bH
                        val dispW = if (boxAspect > imgAspect) bH * imgAspect else bW
                        val dispH = if (boxAspect > imgAspect) bH else bW / imgAspect
                        val dispLeft = (bW - dispW) * 0.5f
                        val dispTop = (bH - dispH) * 0.5f

                        Image(
                            bitmap = rotatedCropDisplayBmp.asImageBitmap(),
                            contentDescription = "Document Crop Canvas",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(safeIdx, dispLeft, dispTop, dispW, dispH, hitRadiusPx, edgeSnapMap, cur.autoCropEnabled) {
                                    detectDragGestures(
                                        onDragStart = { startPos ->
                                            val q = items[safeIdx].quad
                                            rawDragQuad = q.toList()
                                            snappedHandleIdx = -1
                                            val ptsPx = q.map { Offset(dispLeft + it.x * dispW, dispTop + it.y * dispH) }

                                            // Priority 1: 4 corner handles
                                            var bestIdx = -1
                                            var bestDist = hitRadiusPx
                                            for (i in 0..3) {
                                                val d = hypot(ptsPx[i].x - startPos.x, ptsPx[i].y - startPos.y)
                                                if (d <= bestDist) {
                                                    bestDist = d
                                                    bestIdx = i
                                                }
                                            }
                                            // Priority 2: 4 mid-edge / full-line handles
                                            if (bestIdx < 0) {
                                                var bestEdgeDist = hitRadiusPx
                                                for (i in 0..3) {
                                                    val a = ptsPx[i]
                                                    val b = ptsPx[(i + 1) % 4]
                                                    val segD = pointToSegmentDistance(startPos, a, b)
                                                    if (segD <= bestEdgeDist) {
                                                        bestEdgeDist = segD
                                                        bestIdx = 4 + i
                                                    }
                                                }
                                            }
                                            activeDragHandle = bestIdx
                                            loupeFocalNorm = when (bestIdx) {
                                                in 0..3 -> q[bestIdx]
                                                in 4..7 -> {
                                                    val e = bestIdx - 4
                                                    Offset(
                                                        (q[e].x + q[(e + 1) % 4].x) * 0.5f,
                                                        (q[e].y + q[(e + 1) % 4].y) * 0.5f
                                                    )
                                                }
                                                else -> null
                                            }
                                        },
                                        onDrag = { change, drag ->
                                            if (activeDragHandle < 0) return@detectDragGestures
                                            change.consume()
                                            val dxN = drag.x / dispW
                                            val dyN = drag.y / dispH
                                            val curPage = items[safeIdx]
                                            val baseRaw = (rawDragQuad ?: curPage.quad).toMutableList()
                                            val displayQuad = baseRaw.toMutableList()
                                            var didSnapNow = false

                                            if (activeDragHandle in 0..3) {
                                                val pt = baseRaw[activeDragHandle]
                                                val moved = Offset(
                                                    (pt.x + dxN).coerceIn(0f, 1f),
                                                    (pt.y + dyN).coerceIn(0f, 1f)
                                                )
                                                baseRaw[activeDragHandle] = moved
                                                val snappedPt = if (curPage.autoCropEnabled) {
                                                    snapCornerToPaperEdge(moved, edgeSnapMap)
                                                } else null
                                                val finalPt = snappedPt ?: moved
                                                didSnapNow = snappedPt != null
                                                displayQuad[activeDragHandle] = finalPt
                                                loupeFocalNorm = finalPt
                                            } else if (activeDragHandle in 4..7) {
                                                val idxA = activeDragHandle - 4
                                                val idxB = (idxA + 1) % 4
                                                val a = baseRaw[idxA]
                                                val b = baseRaw[idxB]
                                                val na = Offset((a.x + dxN).coerceIn(0f, 1f), (a.y + dyN).coerceIn(0f, 1f))
                                                val nb = Offset((b.x + dxN).coerceIn(0f, 1f), (b.y + dyN).coerceIn(0f, 1f))
                                                baseRaw[idxA] = na
                                                baseRaw[idxB] = nb

                                                val snappedPair = if (curPage.autoCropEnabled) {
                                                    snapEdgeAlongNormal(na, nb, edgeSnapMap)
                                                } else null
                                                if (snappedPair != null) {
                                                    displayQuad[idxA] = snappedPair.first
                                                    displayQuad[idxB] = snappedPair.second
                                                    loupeFocalNorm = Offset(
                                                        (snappedPair.first.x + snappedPair.second.x) * 0.5f,
                                                        (snappedPair.first.y + snappedPair.second.y) * 0.5f
                                                    )
                                                    didSnapNow = true
                                                } else {
                                                    displayQuad[idxA] = na
                                                    displayQuad[idxB] = nb
                                                    loupeFocalNorm = Offset((na.x + nb.x) * 0.5f, (na.y + nb.y) * 0.5f)
                                                }
                                            }

                                            if (didSnapNow && snappedHandleIdx != activeDragHandle) {
                                                snappedHandleIdx = activeDragHandle
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            } else if (!didSnapNow) {
                                                snappedHandleIdx = -1
                                            }
                                            rawDragQuad = baseRaw
                                            items[safeIdx] = curPage.copy(quad = displayQuad)
                                        },
                                        onDragEnd = {
                                            activeDragHandle = -1
                                            loupeFocalNorm = null
                                            rawDragQuad = null
                                            snappedHandleIdx = -1
                                        },
                                        onDragCancel = {
                                            activeDragHandle = -1
                                            loupeFocalNorm = null
                                            rawDragQuad = null
                                            snappedHandleIdx = -1
                                        }
                                    )
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val ptsPx = cur.quad.map { Offset(dispLeft + it.x * dispW, dispTop + it.y * dispH) }
                                val overlayPath = Path().apply {
                                    fillType = PathFillType.EvenOdd
                                    addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
                                    moveTo(ptsPx[0].x, ptsPx[0].y)
                                    lineTo(ptsPx[1].x, ptsPx[1].y)
                                    lineTo(ptsPx[2].x, ptsPx[2].y)
                                    lineTo(ptsPx[3].x, ptsPx[3].y)
                                    close()
                                }
                                drawPath(overlayPath, Color.Black.copy(alpha = 0.46f))

                                val quadPath = Path().apply {
                                    moveTo(ptsPx[0].x, ptsPx[0].y)
                                    lineTo(ptsPx[1].x, ptsPx[1].y)
                                    lineTo(ptsPx[2].x, ptsPx[2].y)
                                    lineTo(ptsPx[3].x, ptsPx[3].y)
                                    close()
                                }
                                drawPath(quadPath, Color.White.copy(alpha = 0.7f), style = Stroke(width = 4.6.dp.toPx()))
                                drawPath(quadPath, appAccent, style = Stroke(width = 2.8.dp.toPx()))

                                // Mid-edge capsule bars (snap glow when aligned to paper border)
                                for (i in 0..3) {
                                    val a = ptsPx[i]
                                    val b = ptsPx[(i + 1) % 4]
                                    val len = hypot(b.x - a.x, b.y - a.y).coerceAtLeast(1f)
                                    val ux = (b.x - a.x) / len
                                    val uy = (b.y - a.y) / len
                                    val mid = Offset((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f)
                                    val halfBar = min(16.dp.toPx(), len * 0.24f)
                                    val barStart = Offset(mid.x - ux * halfBar, mid.y - uy * halfBar)
                                    val barEnd = Offset(mid.x + ux * halfBar, mid.y + uy * halfBar)
                                    val isSelEdge = activeDragHandle == (4 + i)
                                    val isSnappedEdge = snappedHandleIdx == (4 + i)
                                    if (isSnappedEdge) {
                                        drawLine(
                                            color = snapHighlight,
                                            start = a,
                                            end = b,
                                            strokeWidth = 3.8.dp.toPx()
                                        )
                                    }
                                    drawLine(
                                        color = Color.White,
                                        start = barStart,
                                        end = barEnd,
                                        strokeWidth = if (isSelEdge) 10.dp.toPx() else 8.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                    drawLine(
                                        color = if (isSnappedEdge) snapHighlight else if (isSelEdge) cs.secondary else appAccent,
                                        start = barStart,
                                        end = barEnd,
                                        strokeWidth = if (isSelEdge) 6.dp.toPx() else 4.5.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }

                                // 4 corner handles
                                ptsPx.forEachIndexed { idx, pt ->
                                    val isSel = activeDragHandle == idx
                                    val isSnappedCorner = snappedHandleIdx == idx
                                    drawCircle(
                                        color = Color.White,
                                        radius = if (isSel) 15.dp.toPx() else 12.dp.toPx(),
                                        center = pt
                                    )
                                    drawCircle(
                                        color = if (isSnappedCorner) snapHighlight else if (isSel) cs.secondary else appAccent,
                                        radius = if (isSel) 11.dp.toPx() else 8.5.dp.toPx(),
                                        center = pt
                                    )
                                }
                            }

                            if (snappedHandleIdx >= 0) {
                                Surface(
                                    color = snapHighlight.copy(alpha = 0.92f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)
                                ) {
                                    Text(
                                        text = "Page Edge Snapped",
                                        color = cs.onTertiary,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // 2.4x Zoom Loupe opposite the active corner/edge
                            loupeFocalNorm?.let { focal ->
                                val loupeOnRight = focal.x < 0.5f
                                val srcSize = (min(rotatedCropDisplayBmp.width, rotatedCropDisplayBmp.height) * 0.16f)
                                    .roundToInt().coerceIn(48, 360)
                                val sx = (focal.x * rotatedCropDisplayBmp.width - srcSize * 0.5f)
                                    .roundToInt().coerceIn(0, (rotatedCropDisplayBmp.width - srcSize).coerceAtLeast(0))
                                val sy = (focal.y * rotatedCropDisplayBmp.height - srcSize * 0.5f)
                                    .roundToInt().coerceIn(0, (rotatedCropDisplayBmp.height - srcSize).coerceAtLeast(0))
                                val loupeBmp = remember(rotatedCropDisplayBmp, sx, sy, srcSize) {
                                    runCatching {
                                        Bitmap.createBitmap(
                                            rotatedCropDisplayBmp,
                                            sx,
                                            sy,
                                            srcSize.coerceAtMost(rotatedCropDisplayBmp.width - sx),
                                            srcSize.coerceAtMost(rotatedCropDisplayBmp.height - sy)
                                        )
                                    }.getOrNull()
                                }
                                if (loupeBmp != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = barBg,
                                        border = BorderStroke(2.5.dp, if (snappedHandleIdx >= 0) snapHighlight else appAccent),
                                        shadowElevation = 8.dp,
                                        modifier = Modifier
                                            .align(if (loupeOnRight) Alignment.TopEnd else Alignment.TopStart)
                                            .padding(10.dp)
                                            .size(110.dp)
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            Image(
                                                bitmap = loupeBmp.asImageBitmap(),
                                                contentDescription = "Zoom Loupe",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                                            )
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                val cx = size.width * 0.5f
                                                val cy = size.height * 0.5f
                                                val crossColor = if (snappedHandleIdx >= 0) snapHighlight else appAccent
                                                drawLine(crossColor, Offset(cx - 14f, cy), Offset(cx + 14f, cy), 2.2f)
                                                drawLine(crossColor, Offset(cx, cy - 14f), Offset(cx, cy + 14f), 2.2f)
                                                drawCircle(cs.secondary, radius = 4f, center = Offset(cx, cy))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Step 2: Effect Editor Preview
                    val showBmp = if (isComparingOriginal) warpedProxyBmp else (effectProxyBmp ?: warpedProxyBmp)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(canvasBg)
                            .border(1.dp, cs.outlineVariant, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (showBmp == null) {
                            CircularProgressIndicator(color = appAccent)
                        } else {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Image(
                                    bitmap = showBmp.asImageBitmap(),
                                    contentDescription = "Processed Preview",
                                    contentScale = ContentScale.Fit,
                                    colorFilter = gpuToneFilter,
                                    modifier = Modifier.fillMaxSize().padding(4.dp)
                                )
                                cur.signatureBitmap?.let { sig ->
                                    if (!sig.isRecycled) {
                                        Image(
                                            bitmap = sig.asImageBitmap(),
                                            contentDescription = "Signature",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(20.dp)
                                                .size(width = 110.dp, height = 56.dp)
                                        )
                                    }
                                }
                                if (isComparingOriginal) {
                                    Surface(
                                        color = cs.inverseSurface.copy(alpha = 0.88f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp)
                                    ) {
                                        Text(
                                            "Original Crop",
                                            color = cs.inverseOnSurface,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Batch Thumbnail Strip (when multiple pages or allowAddMore)
            if (items.size > 1 || allowAddMore) {
                Surface(color = cs.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            itemsIndexed(items, key = { _, it -> it.id }) { idx, item ->
                                val isSel = idx == safeIdx
                                Surface(
                                    onClick = { selectedIdx = idx },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        width = if (isSel) 2.2.dp else 1.dp,
                                        color = if (isSel) appAccent else cs.outlineVariant
                                    )
                                ) {
                                    Box(modifier = Modifier.size(50.dp, 64.dp)) {
                                        Image(
                                            bitmap = item.sourceBitmap.asImageBitmap(),
                                            contentDescription = "Page ${idx + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            color = cs.inverseSurface.copy(alpha = 0.78f),
                                            shape = RoundedCornerShape(4.dp),
                                            modifier = Modifier.align(Alignment.BottomStart).padding(2.dp)
                                        ) {
                                            Text(
                                                "${idx + 1}",
                                                color = cs.inverseOnSurface,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                        if (items.size > 1) {
                                            Surface(
                                                onClick = {
                                                    items.removeAt(idx)
                                                    selectedIdx = selectedIdx.coerceAtMost(items.lastIndex.coerceAtLeast(0))
                                                },
                                                color = cs.error,
                                                shape = CircleShape,
                                                modifier = Modifier.align(Alignment.TopEnd).padding(2.dp).size(18.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.Default.Delete,
                                                        contentDescription = "Remove",
                                                        tint = cs.onError,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (allowAddMore && onAddMore != null) {
                                item(key = "add_more_page") {
                                    Surface(
                                        onClick = onAddMore,
                                        shape = RoundedCornerShape(10.dp),
                                        color = cardBg,
                                        border = BorderStroke(1.dp, cs.outlineVariant),
                                        modifier = Modifier.size(50.dp, 64.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Add", tint = appAccent, modifier = Modifier.size(20.dp))
                                            Text("Add", color = cs.onSurface, fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }
                        if (items.size > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    enabled = safeIdx > 0,
                                    onClick = {
                                        val moved = items.removeAt(safeIdx)
                                        items.add(safeIdx - 1, moved)
                                        selectedIdx = safeIdx - 1
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        "← Move Left",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (safeIdx > 0) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.4f)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                TextButton(
                                    enabled = safeIdx < items.lastIndex,
                                    onClick = {
                                        val moved = items.removeAt(safeIdx)
                                        items.add(safeIdx + 1, moved)
                                        selectedIdx = safeIdx + 1
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        "Move Right →",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (safeIdx < items.lastIndex) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.4f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Step 2: Live Thumbnail Filter Carousel + Expandable Tone Sliders
            if (step == 1) {
                Surface(color = barBg, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)) {
                        AnimatedVisibility(visible = showAdjustSliders) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                AdjustSliderRow(
                                    label = "Brightness",
                                    valueText = "${(cur.brightness * 100).roundToInt()}",
                                    value = cur.brightness,
                                    range = -0.45f..0.45f,
                                    accent = appAccent,
                                    onChange = { v -> updateCurrent { it.copy(brightness = v) } }
                                )
                                AdjustSliderRow(
                                    label = "Contrast",
                                    valueText = "${(cur.contrast * 100).roundToInt()}%",
                                    value = cur.contrast,
                                    range = 0.55f..1.85f,
                                    accent = appAccent,
                                    onChange = { v -> updateCurrent { it.copy(contrast = v) } }
                                )
                                AdjustSliderRow(
                                    label = "Sharpness",
                                    valueText = "${(cur.sharpness * 100).roundToInt()}%",
                                    value = cur.sharpness,
                                    range = 0f..1f,
                                    accent = appAccent,
                                    onChange = { v -> updateCurrent { it.copy(sharpness = v) } }
                                )
                            }
                        }

                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(CamScannerFilter.entries, key = { _, flt -> flt.name }) { _, flt ->
                                val isSel = cur.filter == flt
                                val thumbBmp = filterThumbnails[flt]
                                Surface(
                                    onClick = {
                                        if (isSel) {
                                            showAdjustSliders = !showAdjustSliders
                                        } else {
                                            updateCurrent { it.copy(filter = flt) }
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = cardBg,
                                    border = BorderStroke(
                                        width = if (isSel) 2.2.dp else 1.dp,
                                        color = if (isSel) appAccent else cs.outlineVariant
                                    ),
                                    modifier = Modifier.size(width = 68.dp, height = 84.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        if (thumbBmp != null && !thumbBmp.isRecycled) {
                                            Image(
                                                bitmap = thumbBmp.asImageBitmap(),
                                                contentDescription = flt.label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier.fillMaxSize().background(canvasBg),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CircularProgressIndicator(
                                                    color = appAccent,
                                                    strokeWidth = 1.5.dp,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        if (isSel) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(appAccent.copy(alpha = 0.24f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = appAccent.copy(alpha = 0.92f),
                                                    modifier = Modifier.padding(bottom = 14.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = AppIcons.Tune,
                                                        contentDescription = "Adjust filter",
                                                        tint = onAppAccent,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp).size(15.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .background(
                                                    if (isSel) appAccent.copy(alpha = 0.92f)
                                                    else Color.Black.copy(alpha = 0.62f)
                                                )
                                                .padding(horizontal = 3.dp, vertical = 3.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = flt.label,
                                                color = if (isSel) onAppAccent else Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Action Bar
            HorizontalDivider(color = cs.outlineVariant)
            Surface(color = barBg, modifier = Modifier.fillMaxWidth()) {
                if (step == 0) {
                    val isFullQuad = cur.quad == FULL_BOUNDS_QUAD
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CamBottomToolButton(AppIcons.Rotate90, "Left", tint = cs.onSurface) {
                            updateCurrent {
                                it.copy(
                                    rotationDeg = (it.rotationDeg + 270) % 360,
                                    quad = rotateQuadQuarterTurns(it.quad, 3),
                                    defaultAutoQuad = rotateQuadQuarterTurns(it.defaultAutoQuad, 3)
                                )
                            }
                        }
                        CamBottomToolButton(AppIcons.Rotate90, "Right", tint = cs.onSurface) {
                            updateCurrent {
                                it.copy(
                                    rotationDeg = (it.rotationDeg + 90) % 360,
                                    quad = rotateQuadQuarterTurns(it.quad, 1),
                                    defaultAutoQuad = rotateQuadQuarterTurns(it.defaultAutoQuad, 1)
                                )
                            }
                        }
                        CamBottomToolButton(
                            icon = if (isFullQuad) AppIcons.CropFree else AppIcons.Fullscreen,
                            label = if (isFullQuad) "Auto Crop" else "All",
                            tint = if (isFullQuad) appAccent else cs.onSurface
                        ) {
                            updateCurrent {
                                if (isFullQuad) {
                                    it.copy(quad = it.defaultAutoQuad, autoCropEnabled = true)
                                } else {
                                    it.copy(quad = FULL_BOUNDS_QUAD, autoCropEnabled = false)
                                }
                            }
                        }
                        Button(
                            onClick = { step = 1 },
                            colors = ButtonDefaults.buttonColors(containerColor = appAccent, contentColor = onAppAccent),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Next ", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next", modifier = Modifier.size(16.dp))
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CamBottomToolButton(AppIcons.Rotate90, "Left", tint = cs.onSurface) {
                                updateCurrent {
                                    it.copy(
                                        rotationDeg = (it.rotationDeg + 270) % 360,
                                        quad = rotateQuadQuarterTurns(it.quad, 3),
                                        defaultAutoQuad = rotateQuadQuarterTurns(it.defaultAutoQuad, 3)
                                    )
                                }
                            }
                            CamBottomToolButton(AppIcons.Crop, "Markup", tint = cs.onSurface) {
                                step = 0
                            }
                            CamBottomToolButton(
                                icon = AppIcons.TextFields,
                                label = if (isExtractingOcr) "OCR..." else "Extract Text",
                                tint = cs.onSurface,
                                enabled = !isExtractingOcr
                            ) {
                                val ocrSrc = effectProxyBmp ?: warpedProxyBmp ?: cur.sourceBitmap
                                isExtractingOcr = true
                                scope.launch {
                                    val recognized = withContext(Dispatchers.Default) {
                                        OcrAndAiService.recognizeTextFromBitmap(ocrSrc)
                                    }
                                    isExtractingOcr = false
                                    extractedOcrText = recognized.ifBlank { "No text detected on this page." }
                                }
                            }
                            CamBottomToolButton(
                                icon = AppIcons.Draw,
                                label = if (cur.signatureBitmap != null) "Signed" else "Sign",
                                tint = if (cur.signatureBitmap != null) appAccent else cs.onSurface
                            ) {
                                showSignaturePad = true
                            }
                            if (allowSaveGallery) {
                                CamBottomToolButton(
                                    icon = AppIcons.Save,
                                    label = "Save JPG",
                                    tint = cs.onSurface,
                                    enabled = !isSavingGallery && !isProcessingFinal
                                ) {
                                    isSavingGallery = true
                                    val snapshot = items.toList()
                                    scope.launch {
                                        val saved = withContext(Dispatchers.Default) {
                                            val rendered = processBatchForOutput(snapshot, maxDim = 2000)
                                            val count = saveBitmapsToPicturesSlate(context, rendered)
                                            rendered.forEach { if (!it.isRecycled) it.recycle() }
                                            count
                                        }
                                        isSavingGallery = false
                                        Toast.makeText(context, "Saved $saved image(s) to Pictures/SLATE", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        Button(
                            enabled = !isProcessingFinal,
                            onClick = {
                                isProcessingFinal = true
                                val snapshot = items.toList()
                                scope.launch {
                                    val finalBitmaps = withContext(Dispatchers.Default) {
                                        processBatchForOutput(snapshot, maxDim = 2000)
                                    }
                                    isProcessingFinal = false
                                    onConfirm(finalBitmaps)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = appAccent, contentColor = onAppAccent),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = confirmLabel, modifier = Modifier.size(18.dp))
                            if (confirmLabel.isNotBlank()) {
                                val badge = if (items.size > 1) " ${confirmLabel} (${items.size})" else " $confirmLabel"
                                Text(badge, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        if (isProcessingFinal) {
            Box(
                modifier = Modifier.fillMaxSize().background(cs.scrim.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(shape = RoundedCornerShape(16.dp), color = barBg, border = BorderStroke(1.dp, appAccent)) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = appAccent)
                        Text(
                            "Enhancing ${items.size} page(s)...",
                            color = cs.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        extractedOcrText?.let { ocrText ->
            SlateAlertDialog(
                onDismissRequest = { extractedOcrText = null },
                title = { Text("Extracted Text (OCR)") },
                text = {
                    Column(modifier = Modifier.height(260.dp).verticalScroll(rememberScrollState())) {
                        Text(ocrText, fontSize = 13.sp, lineHeight = 19.sp)
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        clipboardManager.setText(AnnotatedString(ocrText))
                        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                        extractedOcrText = null
                    }) { Text("Copy") }
                },
                dismissButton = {
                    TextButton(onClick = { extractedOcrText = null }) { Text("Close") }
                }
            )
        }

        if (showSignaturePad) {
            QuickSignaturePadDialog(
                onDismiss = { showSignaturePad = false },
                onClearSignature = {
                    updateCurrent { it.copy(signatureBitmap = null) }
                    showSignaturePad = false
                },
                onSaveSignature = { sigBmp ->
                    updateCurrent { it.copy(signatureBitmap = sigBmp) }
                    showSignaturePad = false
                }
            )
        }
    }
}

private fun processBatchForOutput(items: List<CamScannerBatchItem>, maxDim: Int = 2000): List<Bitmap> {
    return items.map { item ->
        val warped = warpPerspectiveSafe(
            src = item.sourceBitmap,
            quad = item.quad,
            rotationDeg = item.rotationDeg,
            targetAspect = null,
            maxDim = maxDim
        )
        val filtered = applyCamScannerEffect(
            warped = warped,
            filter = item.filter,
            brightness = item.brightness,
            contrast = item.contrast,
            sharpness = item.sharpness,
            applyToneAdjustments = true,
            recycleInput = true
        )
        compositeSignatureOverlay(filtered, item.signatureBitmap)
    }
}

@Composable
private fun AdjustSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.width(68.dp)
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier.weight(1f).height(24.dp)
        )
        Text(
            valueText,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.width(42.dp)
        )
    }
}

@Composable
private fun CamBottomToolButton(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val disabledColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) tint else disabledColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = if (enabled) tint else disabledColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickSignaturePadDialog(
    onDismiss: () -> Unit,
    onClearSignature: () -> Unit,
    onSaveSignature: (Bitmap) -> Unit
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var padSize by remember { mutableStateOf(IntSize(600, 260)) }

    val slateTheme = LocalSlateTheme.current
    Dialog(onDismissRequest = onDismiss) {
        val sigRadius = slateTheme.radii.cardDp.coerceAtMost(22f).dp
        val sigShape = RoundedCornerShape(sigRadius)
        Surface(
            shape = sigShape,
            color = Color.Transparent,
            contentColor = slateTheme.text,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .slateStyledSurface(shape = sigShape, baseColor = slateTheme.popupBg, accentColor = slateTheme.accent, isPopupOrDock = true)
                .slateBorderEffect(cornerRadiusDp = sigRadius, borderColor = slateTheme.dockBorder, glowColor = slateTheme.accent)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sign Document", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(12.dp))
                        .onSizeChanged { padSize = it }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { start -> activeStroke = listOf(start) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activeStroke = activeStroke + change.position
                                },
                                onDragEnd = {
                                    if (activeStroke.size > 1) strokes.add(activeStroke)
                                    activeStroke = emptyList()
                                },
                                onDragCancel = { activeStroke = emptyList() }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        (strokes + listOf(activeStroke)).forEach { pts ->
                            if (pts.size < 2) return@forEach
                            val p = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                            }
                            drawPath(
                                path = p,
                                color = Color(0xFF0F172A),
                                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                    if (strokes.isEmpty() && activeStroke.isEmpty()) {
                        Text(
                            "Draw signature here",
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = {
                        strokes.clear()
                        activeStroke = emptyList()
                        onClearSignature()
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Clear")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDismiss) { Text("Cancel") }
                        Button(
                            enabled = strokes.isNotEmpty(),
                            onClick = {
                                val w = padSize.width.coerceAtLeast(300)
                                val h = padSize.height.coerceAtLeast(150)
                                val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                val canvas = android.graphics.Canvas(out)
                                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = android.graphics.Color.BLACK
                                    style = Paint.Style.STROKE
                                    strokeWidth = 7f
                                    strokeCap = Paint.Cap.ROUND
                                    strokeJoin = Paint.Join.ROUND
                                }
                                strokes.forEach { pts ->
                                    if (pts.size >= 2) {
                                        val ap = android.graphics.Path()
                                        ap.moveTo(pts.first().x, pts.first().y)
                                        for (i in 1 until pts.size) ap.lineTo(pts[i].x, pts[i].y)
                                        canvas.drawPath(ap, paint)
                                    }
                                }
                                onSaveSignature(out)
                            }
                        ) { Text("Apply") }
                    }
                }
            }
        }
    }
}
