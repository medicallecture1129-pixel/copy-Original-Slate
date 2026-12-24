package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb

enum class ResourceDiscipline(val titleEn: String, val titleBn: String) {
    CHEMISTRY("Chemistry", "Chemistry"),
    PHYSICS("Physics", "Physics"),
    MATH("Math", "Math"),
    ENGLISH("English", "English")
}

data class ResourceCatalogItem(
    val id: String,
    val name: String,
    val nameBn: String,
    val discipline: ResourceDiscipline,
    val defaultColorArgb: Int = 0xFF0F172A.toInt()
)

object ResourceCatalog {
    val allItems: List<ResourceCatalogItem> = listOf(
        // Chemistry Lab (15 items per F25 spec)
        ResourceCatalogItem("chem.atomic_structure", "Atomic structure", "Atomic structure", ResourceDiscipline.CHEMISTRY, 0xFF2563EB.toInt()),
        ResourceCatalogItem("chem.periodic_table", "Periodic table", "Periodic table", ResourceDiscipline.CHEMISTRY, 0xFF0F766E.toInt()),
        ResourceCatalogItem("chem.beaker", "Beaker", "Beaker", ResourceDiscipline.CHEMISTRY, 0xFF0284C7.toInt()),
        ResourceCatalogItem("chem.conical_flask", "Conical flask", "Conical flask", ResourceDiscipline.CHEMISTRY, 0xFF0369A1.toInt()),
        ResourceCatalogItem("chem.gas_vessel", "Gas collecting vessel", "Gas collecting vessel", ResourceDiscipline.CHEMISTRY, 0xFF0D9488.toInt()),
        ResourceCatalogItem("chem.test_tube", "Test tube", "Test tube", ResourceDiscipline.CHEMISTRY, 0xFF2563EB.toInt()),
        ResourceCatalogItem("chem.u_tube", "U-tube", "U-tube", ResourceDiscipline.CHEMISTRY, 0xFF4F46E5.toInt()),
        ResourceCatalogItem("chem.round_flask", "Flask", "Flask", ResourceDiscipline.CHEMISTRY, 0xFF0284C7.toInt()),
        ResourceCatalogItem("chem.distillation_flask", "Distillation flask", "Distillation flask", ResourceDiscipline.CHEMISTRY, 0xFF0F766E.toInt()),
        ResourceCatalogItem("chem.acid_burette", "Acid burette", "Acid burette", ResourceDiscipline.CHEMISTRY, 0xFFDC2626.toInt()),
        ResourceCatalogItem("chem.base_burette", "Base burette", "Base burette", ResourceDiscipline.CHEMISTRY, 0xFF2563EB.toInt()),
        ResourceCatalogItem("chem.funnel", "Funnel", "Funnel", ResourceDiscipline.CHEMISTRY, 0xFF334155.toInt()),
        ResourceCatalogItem("chem.spherical_funnel", "Spherical funnel", "Spherical funnel", ResourceDiscipline.CHEMISTRY, 0xFF0284C7.toInt()),
        ResourceCatalogItem("chem.tripod", "Tripod", "Tripod", ResourceDiscipline.CHEMISTRY, 0xFF1E293B.toInt()),
        ResourceCatalogItem("chem.bunsen_burner", "Bunsen burner", "Bunsen burner", ResourceDiscipline.CHEMISTRY, 0xFFD97706.toInt()),

        // Physics (5 items)
        ResourceCatalogItem("phys.prism", "Optical prism", "Optical prism", ResourceDiscipline.PHYSICS, 0xFF7C3AED.toInt()),
        ResourceCatalogItem("phys.circuit_bulb", "Circuit bulb", "Circuit bulb", ResourceDiscipline.PHYSICS, 0xFFD97706.toInt()),
        ResourceCatalogItem("phys.magnet", "Horseshoe magnet", "Horseshoe magnet", ResourceDiscipline.PHYSICS, 0xFFDC2626.toInt()),
        ResourceCatalogItem("phys.pulley", "Pulley system", "Pulley system", ResourceDiscipline.PHYSICS, 0xFF334155.toInt()),
        ResourceCatalogItem("phys.lens", "Convex lens", "Convex lens", ResourceDiscipline.PHYSICS, 0xFF0284C7.toInt()),

        // Math (5 items)
        ResourceCatalogItem("math.axes_xy", "XY Coordinate axes", "XY Coordinate axes", ResourceDiscipline.MATH, 0xFF0F172A.toInt()),
        ResourceCatalogItem("math.cube_3d", "3D Cube", "3D Cube", ResourceDiscipline.MATH, 0xFF2563EB.toInt()),
        ResourceCatalogItem("math.cylinder", "3D Cylinder", "3D Cylinder", ResourceDiscipline.MATH, 0xFF059669.toInt()),
        ResourceCatalogItem("math.cone", "3D Cone", "3D Cone", ResourceDiscipline.MATH, 0xFF9333EA.toInt()),
        ResourceCatalogItem("math.parabola", "Parabola curve", "Parabola curve", ResourceDiscipline.MATH, 0xFFDC2626.toInt()),

        // English / Language (3 items)
        ResourceCatalogItem("eng.story_frame", "Story storyboard frame", "Story storyboard frame", ResourceDiscipline.ENGLISH, 0xFF0F766E.toInt()),
        ResourceCatalogItem("eng.speech_bubble", "Dialogue bubble", "Dialogue bubble", ResourceDiscipline.ENGLISH, 0xFF2563EB.toInt()),
        ResourceCatalogItem("eng.grammar_tree", "Sentence tree", "Sentence tree", ResourceDiscipline.ENGLISH, 0xFF7C3AED.toInt())
    )

    fun find(id: String?): ResourceCatalogItem? = allItems.firstOrNull { it.id == id }
}

@Composable
fun ResourceItemVectorPreview(
    resourceId: String,
    tintArgb: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawContext.canvas.nativeCanvas.let { native ->
            ResourceLibraryRenderer.drawResourceOnAndroidCanvas(
                canvas = native,
                resourceId = resourceId,
                bounds = RectF(0f, 0f, size.width, size.height),
                tintArgb = tintArgb,
                alphaFraction = 1f
            )
        }
    }
}

object ResourceLibraryRenderer {

    fun renderToBitmap(resourceId: String, sizePx: Int, tintArgb: Int): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx.coerceAtLeast(16), sizePx.coerceAtLeast(16), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val pad = sizePx * 0.06f
        drawResourceOnAndroidCanvas(
            canvas = canvas,
            resourceId = resourceId,
            bounds = RectF(pad, pad, sizePx - pad, sizePx - pad),
            tintArgb = tintArgb,
            alphaFraction = 1f
        )
        return bmp
    }

    fun drawResourceOnAndroidCanvas(
        canvas: Canvas,
        resourceId: String,
        bounds: RectF,
        tintArgb: Int,
        alphaFraction: Float = 1f
    ) {
        val w = bounds.width().coerceAtLeast(8f)
        val h = bounds.height().coerceAtLeast(8f)
        val l = bounds.left
        val t = bounds.top
        val cx = l + w * 0.5f
        val cy = t + h * 0.5f
        val unit = minOf(w, h)
        val a = (255 * alphaFraction.coerceIn(0f, 1f)).toInt()

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintArgb
            alpha = a
            style = Paint.Style.STROKE
            strokeWidth = (unit * 0.042f).coerceIn(2f, 8f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val thinPaint = Paint(strokePaint).apply {
            strokeWidth = (unit * 0.025f).coerceIn(1.2f, 5f)
        }
        val liquidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF38BDF8.toInt()
            alpha = (a * 0.42f).toInt()
            style = Paint.Style.FILL
        }
        val glassFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            alpha = (a * 0.28f).toInt()
            style = Paint.Style.FILL
        }
        val accentFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintArgb
            alpha = a
            style = Paint.Style.FILL
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintArgb
            alpha = a
            textSize = (unit * 0.14f).coerceIn(8f, 28f)
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }

        when (resourceId) {
            "chem.atomic_structure" -> {
                val rOrbitX = w * 0.40f
                val rOrbitY = h * 0.16f
                for (deg in listOf(0f, 60f, -60f)) {
                    canvas.save()
                    canvas.rotate(deg, cx, cy)
                    canvas.drawOval(RectF(cx - rOrbitX, cy - rOrbitY, cx + rOrbitX, cy + rOrbitY), thinPaint)
                    canvas.drawCircle(cx + rOrbitX * 0.85f, cy, unit * 0.04f, accentFillPaint)
                    canvas.restore()
                }
                canvas.drawCircle(cx, cy, unit * 0.095f, accentFillPaint)
            }

            "chem.periodic_table" -> {
                val gx = l + w * 0.08f
                val gy = t + h * 0.18f
                val gw = w * 0.84f
                val gh = h * 0.64f
                val cols = 9
                val rows = 5
                val cw = gw / cols
                val ch = gh / rows
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        if (r == 0 && c in 1..7) continue
                        if (r in 1..2 && c in 2..5) continue
                        val cell = RectF(gx + c * cw + 1f, gy + r * ch + 1f, gx + (c + 1) * cw - 1f, gy + (r + 1) * ch - 1f)
                        val tintCell = when {
                            c == 0 -> 0xFFFCA5A5.toInt()
                            c >= 7 -> 0xFF93C5FD.toInt()
                            else -> 0xFFBBF7D0.toInt()
                        }
                        val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tintCell; alpha = (a * 0.7f).toInt(); style = Paint.Style.FILL }
                        canvas.drawRect(cell, fillP)
                        canvas.drawRect(cell, thinPaint)
                    }
                }
            }

            "chem.beaker" -> {
                val bl = l + w * 0.24f
                val br = l + w * 0.78f
                val bt = t + h * 0.16f
                val bb = t + h * 0.88f
                val liqT = t + h * 0.52f
                canvas.drawRect(RectF(bl, bt, br, bb), glassFillPaint)
                canvas.drawRect(RectF(bl, liqT, br, bb), liquidPaint)
                val p = Path().apply {
                    moveTo(bl - w * 0.05f, bt)
                    lineTo(bl, bt + h * 0.06f)
                    lineTo(bl, bb)
                    lineTo(br, bb)
                    lineTo(br, bt)
                }
                canvas.drawPath(p, strokePaint)
                for (i in 1..4) {
                    val y = bt + (bb - bt) * (i / 5f)
                    canvas.drawLine(bl + w * 0.06f, y, bl + w * 0.18f, y, thinPaint)
                }
            }

            "chem.conical_flask" -> {
                val neckL = cx - w * 0.10f
                val neckR = cx + w * 0.10f
                val topY = t + h * 0.12f
                val neckB = t + h * 0.38f
                val botL = l + w * 0.18f
                val botR = l + w * 0.82f
                val botY = t + h * 0.88f
                val liqPath = Path().apply {
                    moveTo(l + w * 0.27f, t + h * 0.62f)
                    lineTo(l + w * 0.73f, t + h * 0.62f)
                    lineTo(botR, botY)
                    lineTo(botL, botY)
                    close()
                }
                canvas.drawPath(liqPath, liquidPaint)
                val p = Path().apply {
                    moveTo(neckL - w * 0.03f, topY)
                    lineTo(neckR + w * 0.03f, topY)
                    moveTo(neckL, topY)
                    lineTo(neckL, neckB)
                    lineTo(botL, botY)
                    lineTo(botR, botY)
                    lineTo(neckR, neckB)
                    lineTo(neckR, topY)
                }
                canvas.drawPath(p, strokePaint)
            }

            "chem.gas_vessel" -> {
                val vl = l + w * 0.25f
                val vr = l + w * 0.75f
                val vt = t + h * 0.16f
                val vb = t + h * 0.88f
                canvas.drawRoundRect(RectF(vl, vt, vr, vb), unit * 0.08f, unit * 0.08f, glassFillPaint)
                canvas.drawRoundRect(RectF(vl, vt, vr, vb), unit * 0.08f, unit * 0.08f, strokePaint)
                canvas.drawLine(vl - w * 0.04f, vt, vr + w * 0.04f, vt, strokePaint)
                // Curved delivery tube
                val tube = Path().apply {
                    moveTo(cx, vt - h * 0.05f)
                    lineTo(cx, t + h * 0.45f)
                    moveTo(cx, vt - h * 0.05f)
                    quadTo(l + w * 0.85f, vt - h * 0.08f, l + w * 0.86f, t + h * 0.65f)
                }
                canvas.drawPath(tube, thinPaint)
            }

            "chem.test_tube" -> {
                val tl = cx - w * 0.12f
                val tr = cx + w * 0.12f
                val tt = t + h * 0.12f
                val tb = t + h * 0.88f
                val rad = w * 0.12f
                val liqRect = RectF(tl, t + h * 0.50f, tr, tb)
                canvas.drawRoundRect(liqRect, rad, rad, liquidPaint)
                val body = RectF(tl, tt, tr, tb)
                canvas.drawRoundRect(body, rad, rad, strokePaint)
                canvas.drawLine(tl - w * 0.05f, tt, tr + w * 0.05f, tt, strokePaint)
            }

            "chem.u_tube" -> {
                val lw = w * 0.14f
                val leftCx = l + w * 0.30f
                val rightCx = l + w * 0.70f
                val topY = t + h * 0.14f
                val bendY = t + h * 0.64f
                val outerR = RectF(leftCx - lw / 2f, bendY - w * 0.20f, rightCx + lw / 2f, t + h * 0.88f)
                canvas.drawLine(leftCx - lw / 2f, topY, leftCx - lw / 2f, bendY, strokePaint)
                canvas.drawLine(leftCx + lw / 2f, topY, leftCx + lw / 2f, bendY, strokePaint)
                canvas.drawLine(rightCx - lw / 2f, topY, rightCx - lw / 2f, bendY, strokePaint)
                canvas.drawLine(rightCx + lw / 2f, topY, rightCx + lw / 2f, bendY, strokePaint)
                canvas.drawArc(outerR, 0f, 180f, false, strokePaint)
                val innerR = RectF(leftCx + lw / 2f, bendY - w * 0.12f, rightCx - lw / 2f, t + h * 0.76f)
                canvas.drawArc(innerR, 0f, 180f, false, strokePaint)
            }

            "chem.round_flask" -> {
                val bulbR = unit * 0.28f
                val bulbCy = t + h * 0.60f
                canvas.drawCircle(cx, bulbCy, bulbR, glassFillPaint)
                canvas.drawArc(RectF(cx - bulbR, bulbCy - bulbR, cx + bulbR, bulbCy + bulbR), 10f, 160f, false, liquidPaint)
                canvas.drawCircle(cx, bulbCy, bulbR, strokePaint)
                val nl = cx - unit * 0.08f
                val nr = cx + unit * 0.08f
                canvas.drawLine(nl, t + h * 0.10f, nl, bulbCy - bulbR * 0.90f, strokePaint)
                canvas.drawLine(nr, t + h * 0.10f, nr, bulbCy - bulbR * 0.90f, strokePaint)
                canvas.drawLine(nl - unit * 0.04f, t + h * 0.10f, nr + unit * 0.04f, t + h * 0.10f, strokePaint)
            }

            "chem.distillation_flask" -> {
                val bulbR = unit * 0.26f
                val bulbCx = l + w * 0.42f
                val bulbCy = t + h * 0.62f
                canvas.drawCircle(bulbCx, bulbCy, bulbR, glassFillPaint)
                canvas.drawCircle(bulbCx, bulbCy, bulbR, strokePaint)
                val nl = bulbCx - unit * 0.07f
                val nr = bulbCx + unit * 0.07f
                canvas.drawLine(nl, t + h * 0.10f, nl, bulbCy - bulbR * 0.90f, strokePaint)
                canvas.drawLine(nr, t + h * 0.10f, nr, bulbCy - bulbR * 0.90f, strokePaint)
                canvas.drawLine(nl - unit * 0.04f, t + h * 0.10f, nr + unit * 0.04f, t + h * 0.10f, strokePaint)
                // Side arm
                canvas.drawLine(nr, t + h * 0.24f, l + w * 0.88f, t + h * 0.42f, strokePaint)
            }

            "chem.acid_burette", "chem.base_burette" -> {
                val bl = cx - w * 0.08f
                val br = cx + w * 0.08f
                val bt = t + h * 0.08f
                val bb = t + h * 0.68f
                canvas.drawRect(RectF(bl, t + h * 0.24f, br, bb), liquidPaint)
                canvas.drawRect(RectF(bl, bt, br, bb), strokePaint)
                for (i in 1..6) {
                    val y = bt + (bb - bt) * (i / 7f)
                    canvas.drawLine(bl, y, cx, y, thinPaint)
                }
                // Stopcock / valve
                if (resourceId == "chem.acid_burette") {
                    canvas.drawLine(bl - w * 0.12f, t + h * 0.74f, br + w * 0.12f, t + h * 0.74f, strokePaint)
                    canvas.drawCircle(cx, t + h * 0.74f, unit * 0.06f, accentFillPaint)
                } else {
                    canvas.drawCircle(cx, t + h * 0.74f, unit * 0.055f, strokePaint)
                }
                canvas.drawLine(cx, bb, cx, t + h * 0.92f, strokePaint)
                canvas.drawText(if (resourceId == "chem.acid_burette") "H+" else "OH-", cx + w * 0.24f, t + h * 0.35f, labelPaint)
            }

            "chem.funnel" -> {
                val p = Path().apply {
                    moveTo(l + w * 0.16f, t + h * 0.18f)
                    lineTo(l + w * 0.84f, t + h * 0.18f)
                    lineTo(cx + w * 0.05f, t + h * 0.56f)
                    lineTo(cx + w * 0.05f, t + h * 0.90f)
                    lineTo(cx - w * 0.05f, t + h * 0.84f)
                    lineTo(cx - w * 0.05f, t + h * 0.56f)
                    close()
                }
                canvas.drawPath(p, glassFillPaint)
                canvas.drawPath(p, strokePaint)
            }

            "chem.spherical_funnel" -> {
                val r = unit * 0.24f
                val fy = t + h * 0.42f
                canvas.drawCircle(cx, fy, r, glassFillPaint)
                canvas.drawCircle(cx, fy, r, strokePaint)
                canvas.drawLine(cx - unit * 0.07f, t + h * 0.10f, cx + unit * 0.07f, t + h * 0.10f, strokePaint)
                canvas.drawLine(cx - unit * 0.05f, t + h * 0.10f, cx - unit * 0.05f, fy - r * 0.9f, strokePaint)
                canvas.drawLine(cx + unit * 0.05f, t + h * 0.10f, cx + unit * 0.05f, fy - r * 0.9f, strokePaint)
                canvas.drawLine(cx, fy + r, cx, t + h * 0.90f, strokePaint)
                canvas.drawLine(cx - w * 0.10f, t + h * 0.76f, cx + w * 0.10f, t + h * 0.76f, strokePaint)
            }

            "chem.tripod" -> {
                val ringY = t + h * 0.28f
                canvas.drawOval(RectF(l + w * 0.20f, ringY - h * 0.06f, l + w * 0.80f, ringY + h * 0.06f), strokePaint)
                canvas.drawLine(l + w * 0.26f, ringY + h * 0.04f, l + w * 0.14f, t + h * 0.88f, strokePaint)
                canvas.drawLine(cx, ringY + h * 0.06f, cx, t + h * 0.88f, strokePaint)
                canvas.drawLine(l + w * 0.74f, ringY + h * 0.04f, l + w * 0.86f, t + h * 0.88f, strokePaint)
            }

            "chem.bunsen_burner" -> {
                val flameP = Path().apply {
                    moveTo(cx, t + h * 0.08f)
                    quadTo(cx + w * 0.14f, t + h * 0.24f, cx + w * 0.06f, t + h * 0.36f)
                    lineTo(cx - w * 0.06f, t + h * 0.36f)
                    quadTo(cx - w * 0.14f, t + h * 0.24f, cx, t + h * 0.08f)
                    close()
                }
                val flamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF97316.toInt(); alpha = a; style = Paint.Style.FILL }
                canvas.drawPath(flameP, flamePaint)
                canvas.drawRect(RectF(cx - w * 0.06f, t + h * 0.36f, cx + w * 0.06f, t + h * 0.78f), strokePaint)
                canvas.drawLine(l + w * 0.22f, t + h * 0.86f, l + w * 0.78f, t + h * 0.86f, strokePaint)
                canvas.drawLine(cx - w * 0.12f, t + h * 0.78f, cx + w * 0.12f, t + h * 0.78f, strokePaint)
            }

            "phys.prism" -> {
                val p = Path().apply {
                    moveTo(cx, t + h * 0.18f)
                    lineTo(l + w * 0.82f, t + h * 0.82f)
                    lineTo(l + w * 0.18f, t + h * 0.82f)
                    close()
                }
                canvas.drawPath(p, glassFillPaint)
                canvas.drawPath(p, strokePaint)
                canvas.drawLine(l + w * 0.05f, t + h * 0.56f, l + w * 0.34f, t + h * 0.50f, thinPaint)
                val spectrum = listOf(0xFFEF4444.toInt(), 0xFFF59E0B.toInt(), 0xFF22C55E.toInt(), 0xFF3B82F6.toInt())
                spectrum.forEachIndexed { idx, col ->
                    val spPaint = Paint(thinPaint).apply { color = col; alpha = a }
                    canvas.drawLine(l + w * 0.65f, t + h * 0.50f, l + w * 0.94f, t + h * (0.44f + idx * 0.09f), spPaint)
                }
            }

            "phys.circuit_bulb" -> {
                canvas.drawCircle(cx, t + h * 0.42f, unit * 0.24f, glassFillPaint)
                canvas.drawCircle(cx, t + h * 0.42f, unit * 0.24f, strokePaint)
                canvas.drawLine(cx - unit * 0.08f, t + h * 0.66f, cx - unit * 0.08f, t + h * 0.46f, thinPaint)
                canvas.drawLine(cx + unit * 0.08f, t + h * 0.66f, cx + unit * 0.08f, t + h * 0.46f, thinPaint)
                canvas.drawLine(cx - unit * 0.08f, t + h * 0.46f, cx + unit * 0.08f, t + h * 0.46f, thinPaint)
                canvas.drawRect(RectF(cx - unit * 0.10f, t + h * 0.68f, cx + unit * 0.10f, t + h * 0.84f), strokePaint)
            }

            "phys.magnet" -> {
                val r = unit * 0.30f
                val arcRect = RectF(cx - r, t + h * 0.14f, cx + r, t + h * 0.74f)
                canvas.drawArc(arcRect, 180f, 180f, false, strokePaint)
                canvas.drawLine(cx - r, t + h * 0.44f, cx - r, t + h * 0.84f, strokePaint)
                canvas.drawLine(cx + r, t + h * 0.44f, cx + r, t + h * 0.84f, strokePaint)
                canvas.drawText("N", cx - r, t + h * 0.95f, labelPaint)
                canvas.drawText("S", cx + r, t + h * 0.95f, labelPaint)
            }

            "phys.pulley" -> {
                val wr = unit * 0.20f
                canvas.drawCircle(cx, t + h * 0.32f, wr, strokePaint)
                canvas.drawLine(cx, t + h * 0.08f, cx, t + h * 0.32f, thinPaint)
                canvas.drawLine(cx - wr, t + h * 0.32f, cx - wr, t + h * 0.80f, thinPaint)
                canvas.drawLine(cx + wr, t + h * 0.32f, cx + wr, t + h * 0.84f, thinPaint)
                canvas.drawRect(RectF(cx - wr - w * 0.09f, t + h * 0.76f, cx - wr + w * 0.09f, t + h * 0.92f), strokePaint)
            }

            "phys.lens" -> {
                val p = Path().apply {
                    moveTo(cx, t + h * 0.12f)
                    quadTo(cx + w * 0.32f, cy, cx, t + h * 0.88f)
                    quadTo(cx - w * 0.32f, cy, cx, t + h * 0.12f)
                    close()
                }
                canvas.drawPath(p, glassFillPaint)
                canvas.drawPath(p, strokePaint)
                canvas.drawLine(l + w * 0.08f, cy, l + w * 0.92f, cy, thinPaint)
            }

            "math.axes_xy" -> {
                canvas.drawLine(cx, t + h * 0.10f, cx, t + h * 0.90f, strokePaint)
                canvas.drawLine(l + w * 0.10f, cy, l + w * 0.90f, cy, strokePaint)
                canvas.drawText("Y", cx + w * 0.08f, t + h * 0.18f, labelPaint)
                canvas.drawText("X", l + w * 0.88f, cy - h * 0.06f, labelPaint)
            }

            "math.cube_3d" -> {
                val f = RectF(l + w * 0.16f, t + h * 0.30f, l + w * 0.68f, t + h * 0.84f)
                val b = RectF(l + w * 0.34f, t + h * 0.14f, l + w * 0.86f, t + h * 0.68f)
                canvas.drawRect(f, glassFillPaint)
                canvas.drawRect(f, strokePaint)
                canvas.drawRect(b, thinPaint)
                canvas.drawLine(f.left, f.top, b.left, b.top, strokePaint)
                canvas.drawLine(f.right, f.top, b.right, b.top, strokePaint)
                canvas.drawLine(f.left, f.bottom, b.left, b.bottom, thinPaint)
                canvas.drawLine(f.right, f.bottom, b.right, b.bottom, strokePaint)
            }

            "math.cylinder" -> {
                val topOval = RectF(l + w * 0.22f, t + h * 0.14f, l + w * 0.78f, t + h * 0.30f)
                val botOval = RectF(l + w * 0.22f, t + h * 0.72f, l + w * 0.78f, t + h * 0.88f)
                canvas.drawOval(topOval, glassFillPaint)
                canvas.drawOval(topOval, strokePaint)
                canvas.drawArc(botOval, 0f, 180f, false, strokePaint)
                canvas.drawLine(topOval.left, topOval.centerY(), botOval.left, botOval.centerY(), strokePaint)
                canvas.drawLine(topOval.right, topOval.centerY(), botOval.right, botOval.centerY(), strokePaint)
            }

            "math.cone" -> {
                val base = RectF(l + w * 0.20f, t + h * 0.72f, l + w * 0.80f, t + h * 0.88f)
                canvas.drawOval(base, glassFillPaint)
                canvas.drawArc(base, 0f, 180f, false, strokePaint)
                canvas.drawLine(cx, t + h * 0.12f, base.left, base.centerY(), strokePaint)
                canvas.drawLine(cx, t + h * 0.12f, base.right, base.centerY(), strokePaint)
            }

            "math.parabola" -> {
                canvas.drawLine(cx, t + h * 0.10f, cx, t + h * 0.90f, thinPaint)
                canvas.drawLine(l + w * 0.10f, t + h * 0.80f, l + w * 0.90f, t + h * 0.80f, thinPaint)
                val curve = Path().apply {
                    moveTo(l + w * 0.18f, t + h * 0.16f)
                    quadTo(cx, t + h * 1.44f, l + w * 0.82f, t + h * 0.16f)
                }
                canvas.drawPath(curve, strokePaint)
            }

            "eng.story_frame" -> {
                val r = RectF(l + w * 0.12f, t + h * 0.16f, l + w * 0.88f, t + h * 0.84f)
                canvas.drawRoundRect(r, unit * 0.08f, unit * 0.08f, glassFillPaint)
                canvas.drawRoundRect(r, unit * 0.08f, unit * 0.08f, strokePaint)
                canvas.drawLine(r.left + w * 0.10f, t + h * 0.42f, r.right - w * 0.10f, t + h * 0.42f, thinPaint)
                canvas.drawLine(r.left + w * 0.10f, t + h * 0.62f, r.right - w * 0.16f, t + h * 0.62f, thinPaint)
            }

            "eng.speech_bubble" -> {
                val r = RectF(l + w * 0.12f, t + h * 0.16f, l + w * 0.88f, t + h * 0.68f)
                canvas.drawRoundRect(r, unit * 0.16f, unit * 0.16f, glassFillPaint)
                canvas.drawRoundRect(r, unit * 0.16f, unit * 0.16f, strokePaint)
                val tail = Path().apply {
                    moveTo(l + w * 0.30f, r.bottom)
                    lineTo(l + w * 0.22f, t + h * 0.88f)
                    lineTo(l + w * 0.45f, r.bottom)
                }
                canvas.drawPath(tail, strokePaint)
            }

            "eng.grammar_tree" -> {
                canvas.drawText("S", cx, t + h * 0.20f, labelPaint)
                canvas.drawLine(cx, t + h * 0.24f, l + w * 0.28f, t + h * 0.56f, strokePaint)
                canvas.drawLine(cx, t + h * 0.24f, l + w * 0.72f, t + h * 0.56f, strokePaint)
                canvas.drawText("NP", l + w * 0.28f, t + h * 0.74f, labelPaint)
                canvas.drawText("VP", l + w * 0.72f, t + h * 0.74f, labelPaint)
            }

            else -> {
                canvas.drawRect(RectF(l + w * 0.15f, t + h * 0.15f, l + w * 0.85f, t + h * 0.85f), strokePaint)
            }
        }
    }
}
