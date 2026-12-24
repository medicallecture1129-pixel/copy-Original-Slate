package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.example.model.PenStyle

/**
 * Lightweight, self-contained 24dp Material & SLATE custom stroke vector icons so the APK does not
 * bundle the multi-megabyte `material-icons-extended` dependency.
 */
object AppIcons {
    private fun vec(name: String, autoMirror: Boolean = false, block: PathBuilder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.NonZero
            ) { block() }
        }.build()
    }

    private fun strokeVec(
        name: String,
        strokeWidth: Float = 1.9f,
        autoMirror: Boolean = false,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror
        ).apply {
            block()
        }.build()
    }

    private fun ImageVector.Builder.strokePath(
        width: Float = 1.9f,
        block: PathBuilder.() -> Unit
    ) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathFillType = PathFillType.NonZero
        ) { block() }
    }

    private fun ImageVector.Builder.fillPath(block: PathBuilder.() -> Unit) {
        path(
            fill = SolidColor(Color.Black),
            pathFillType = PathFillType.NonZero
        ) { block() }
    }

    private fun PathBuilder.circleSubpath(cx: Float, cy: Float, r: Float) {
        moveTo(cx + r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, cx - r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, cx + r, cy)
        close()
    }

    private fun PathBuilder.ovalSubpath(cx: Float, cy: Float, rx: Float, ry: Float) {
        moveTo(cx + rx, cy)
        arcTo(rx, ry, 0f, isMoreThanHalf = true, isPositiveArc = true, cx - rx, cy)
        arcTo(rx, ry, 0f, isMoreThanHalf = true, isPositiveArc = true, cx + rx, cy)
        close()
    }

    val Undo: ImageVector by lazy {
        vec("Undo", autoMirror = true) {
            moveTo(12.5f, 8f)
            curveTo(9.85f, 8f, 7.45f, 8.99f, 5.6f, 10.6f)
            lineTo(2f, 7f)
            verticalLineTo(16f)
            horizontalLineTo(11f)
            lineTo(7.38f, 12.38f)
            curveTo(8.77f, 11.22f, 10.54f, 10.5f, 12.5f, 10.5f)
            curveTo(16.04f, 10.5f, 19.05f, 12.81f, 20.1f, 16f)
            lineTo(22.47f, 15.22f)
            curveTo(21.08f, 11.03f, 17.15f, 8f, 12.5f, 8f)
            close()
        }
    }

    val Redo: ImageVector by lazy {
        vec("Redo", autoMirror = true) {
            moveTo(18.4f, 10.6f)
            curveTo(16.55f, 8.99f, 14.15f, 8f, 11.5f, 8f)
            curveTo(6.85f, 8f, 2.92f, 11.03f, 1.54f, 15.22f)
            lineTo(3.9f, 16f)
            curveTo(4.95f, 12.81f, 7.95f, 10.5f, 11.5f, 10.5f)
            curveTo(13.45f, 10.5f, 15.23f, 11.22f, 16.62f, 12.38f)
            lineTo(13f, 16f)
            horizontalLineTo(22f)
            verticalLineTo(7f)
            close()
        }
    }

    val Save: ImageVector by lazy {
        vec("Save") {
            moveTo(17f, 3f)
            horizontalLineTo(5f)
            curveTo(3.89f, 3f, 3f, 3.9f, 3f, 5f)
            verticalLineTo(19f)
            curveTo(3f, 20.1f, 3.89f, 21f, 5f, 21f)
            horizontalLineTo(19f)
            curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
            verticalLineTo(7f)
            close()
            moveTo(12f, 19f)
            curveTo(10.34f, 19f, 9f, 17.66f, 9f, 16f)
            curveTo(9f, 14.34f, 10.34f, 13f, 12f, 13f)
            curveTo(13.66f, 13f, 15f, 14.34f, 15f, 16f)
            curveTo(15f, 17.66f, 13.66f, 19f, 12f, 19f)
            close()
            moveTo(15f, 9f)
            horizontalLineTo(5f)
            verticalLineTo(5f)
            horizontalLineTo(15f)
            close()
        }
    }

    val Folder: ImageVector by lazy {
        vec("Folder") {
            moveTo(10f, 4f)
            horizontalLineTo(4f)
            curveTo(2.9f, 4f, 2.01f, 4.9f, 2.01f, 6f)
            lineTo(2f, 18f)
            curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f)
            horizontalLineTo(20f)
            curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f)
            verticalLineTo(8f)
            curveTo(22f, 6.9f, 21.1f, 6f, 20f, 6f)
            horizontalLineTo(12f)
            close()
        }
    }

    val CreateNewFolder: ImageVector by lazy {
        vec("CreateNewFolder") {
            moveTo(20f, 6f)
            horizontalLineTo(12f)
            lineTo(10f, 4f)
            horizontalLineTo(4f)
            curveTo(2.89f, 4f, 2.01f, 4.89f, 2.01f, 6f)
            lineTo(2f, 18f)
            curveTo(2f, 19.11f, 2.89f, 20f, 4f, 20f)
            horizontalLineTo(20f)
            curveTo(21.11f, 20f, 22f, 19.11f, 22f, 18f)
            verticalLineTo(8f)
            curveTo(22f, 6.89f, 21.11f, 6f, 20f, 6f)
            close()
            moveTo(19f, 14f)
            horizontalLineTo(16f)
            verticalLineTo(17f)
            horizontalLineTo(14f)
            verticalLineTo(14f)
            horizontalLineTo(11f)
            verticalLineTo(12f)
            horizontalLineTo(14f)
            verticalLineTo(9f)
            horizontalLineTo(16f)
            verticalLineTo(12f)
            horizontalLineTo(19f)
            close()
        }
    }

    val History: ImageVector by lazy {
        vec("History") {
            moveTo(13f, 3f)
            curveTo(8.03f, 3f, 4f, 7.03f, 4f, 12f)
            horizontalLineTo(1f)
            lineTo(4.89f, 15.89f)
            lineTo(4.96f, 16.03f)
            lineTo(9f, 12f)
            horizontalLineTo(6f)
            curveTo(6f, 8.13f, 9.13f, 5f, 13f, 5f)
            curveTo(16.87f, 5f, 20f, 8.13f, 20f, 12f)
            curveTo(20f, 15.87f, 16.87f, 19f, 13f, 19f)
            curveTo(11.07f, 19f, 9.32f, 18.21f, 8.06f, 16.94f)
            lineTo(6.64f, 18.36f)
            curveTo(8.27f, 19.99f, 10.51f, 21f, 13f, 21f)
            curveTo(17.97f, 21f, 22f, 16.97f, 22f, 12f)
            curveTo(22f, 7.03f, 17.97f, 3f, 13f, 3f)
            close()
            moveTo(12f, 8f)
            verticalLineTo(13f)
            lineTo(16.28f, 15.54f)
            lineTo(17f, 14.33f)
            lineTo(13.5f, 12.25f)
            verticalLineTo(8f)
            close()
        }
    }

    val Sort: ImageVector by lazy {
        vec("Sort", autoMirror = true) {
            moveTo(3f, 18f)
            horizontalLineTo(9f)
            verticalLineTo(16f)
            horizontalLineTo(3f)
            close()
            moveTo(3f, 6f)
            verticalLineTo(8f)
            horizontalLineTo(21f)
            verticalLineTo(6f)
            close()
            moveTo(3f, 13f)
            horizontalLineTo(15f)
            verticalLineTo(11f)
            horizontalLineTo(3f)
            close()
        }
    }

    val GridView: ImageVector by lazy {
        vec("GridView") {
            moveTo(3f, 3f); verticalLineTo(11f); horizontalLineTo(11f); verticalLineTo(3f); close()
            moveTo(3f, 13f); verticalLineTo(21f); horizontalLineTo(11f); verticalLineTo(13f); close()
            moveTo(13f, 3f); verticalLineTo(11f); horizontalLineTo(21f); verticalLineTo(3f); close()
            moveTo(13f, 13f); verticalLineTo(21f); horizontalLineTo(21f); verticalLineTo(13f); close()
        }
    }

    val ViewList: ImageVector by lazy {
        vec("ViewList") {
            moveTo(4f, 14f); horizontalLineTo(8f); verticalLineTo(10f); horizontalLineTo(4f); close()
            moveTo(4f, 19f); horizontalLineTo(8f); verticalLineTo(15f); horizontalLineTo(4f); close()
            moveTo(4f, 9f); horizontalLineTo(8f); verticalLineTo(5f); horizontalLineTo(4f); close()
            moveTo(9f, 14f); horizontalLineTo(21f); verticalLineTo(10f); horizontalLineTo(9f); close()
            moveTo(9f, 19f); horizontalLineTo(21f); verticalLineTo(15f); horizontalLineTo(9f); close()
            moveTo(9f, 5f); verticalLineTo(9f); horizontalLineTo(21f); verticalLineTo(5f); close()
        }
    }

    val Description: ImageVector by lazy {
        vec("Description") {
            moveTo(14f, 2f)
            horizontalLineTo(6f)
            curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f)
            verticalLineTo(20f)
            curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
            horizontalLineTo(18f)
            curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
            verticalLineTo(8f)
            close()
            moveTo(16f, 18f); horizontalLineTo(8f); verticalLineTo(16f); horizontalLineTo(16f); close()
            moveTo(16f, 14f); horizontalLineTo(8f); verticalLineTo(12f); horizontalLineTo(16f); close()
            moveTo(13f, 9f); verticalLineTo(3.5f); lineTo(18.5f, 9f); close()
        }
    }

    val NoteAdd: ImageVector by lazy {
        vec("NoteAdd") {
            moveTo(14f, 2f)
            horizontalLineTo(6f)
            curveTo(4.9f, 2f, 4.01f, 2.9f, 4.01f, 4f)
            lineTo(4f, 20f)
            curveTo(4f, 21.1f, 4.89f, 22f, 5.99f, 22f)
            horizontalLineTo(18f)
            curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
            verticalLineTo(8f)
            close()
            moveTo(16f, 16f); horizontalLineTo(13f); verticalLineTo(19f); horizontalLineTo(11f); verticalLineTo(16f); horizontalLineTo(8f); verticalLineTo(14f); horizontalLineTo(11f); verticalLineTo(11f); horizontalLineTo(13f); verticalLineTo(14f); horizontalLineTo(16f); close()
            moveTo(13f, 9f); verticalLineTo(3.5f); lineTo(18.5f, 9f); close()
        }
    }

    val FileOpen: ImageVector by lazy {
        vec("FileOpen") {
            moveTo(14f, 2f); horizontalLineTo(6f); curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f); verticalLineTo(20f); curveTo(4f, 21.1f, 4.89f, 22f, 5.99f, 22f); horizontalLineTo(15f); verticalLineTo(20f); horizontalLineTo(6f); verticalLineTo(4f); horizontalLineTo(13f); verticalLineTo(9f); horizontalLineTo(18f); verticalLineTo(14f); horizontalLineTo(20f); verticalLineTo(8f); close()
            moveTo(17f, 21.66f); lineTo(15.59f, 20.24f); lineTo(19.17f, 16.66f); horizontalLineTo(16f); verticalLineTo(14.66f); horizontalLineTo(22.6f); verticalLineTo(21.26f); horizontalLineTo(20.6f); verticalLineTo(18.08f); close()
        }
    }

    val CameraAlt: ImageVector by lazy {
        vec("CameraAlt") {
            moveTo(12f, 9f)
            curveTo(10.34f, 9f, 9f, 10.34f, 9f, 12f)
            curveTo(9f, 13.66f, 10.34f, 15f, 12f, 15f)
            curveTo(13.66f, 15f, 15f, 13.66f, 15f, 12f)
            curveTo(15f, 10.34f, 13.66f, 9f, 12f, 9f)
            close()
            moveTo(9f, 2f); lineTo(7.17f, 4f); horizontalLineTo(4f); curveTo(2.9f, 4f, 2f, 4.9f, 2f, 6f); verticalLineTo(18f); curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f); horizontalLineTo(20f); curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f); verticalLineTo(6f); curveTo(22f, 4.9f, 21.1f, 4f, 20f, 4f); horizontalLineTo(16.83f); lineTo(15f, 2f); close()
            moveTo(12f, 17f); curveTo(9.24f, 17f, 7f, 14.76f, 7f, 12f); curveTo(7f, 9.24f, 9.24f, 7f, 12f, 7f); curveTo(14.76f, 7f, 17f, 9.24f, 17f, 12f); curveTo(17f, 14.76f, 14.76f, 17f, 12f, 17f); close()
        }
    }

    val Image: ImageVector by lazy {
        vec("Image") {
            moveTo(21f, 19f); verticalLineTo(5f); curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f); horizontalLineTo(5f); curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f); verticalLineTo(19f); curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f); horizontalLineTo(19f); curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f); close()
            moveTo(8.5f, 13.5f); lineTo(11f, 16.51f); lineTo(14.5f, 12f); lineTo(19f, 18f); horizontalLineTo(5f); close()
        }
    }

    val DeleteSweep: ImageVector by lazy {
        vec("DeleteSweep") {
            moveTo(15f, 16f); horizontalLineTo(19f); verticalLineTo(18f); horizontalLineTo(15f); close()
            moveTo(15f, 8f); horizontalLineTo(22f); verticalLineTo(10f); horizontalLineTo(15f); close()
            moveTo(15f, 12f); horizontalLineTo(21f); verticalLineTo(14f); horizontalLineTo(15f); close()
            moveTo(3f, 18f); curveTo(3f, 19.1f, 3.9f, 20f, 5f, 20f); horizontalLineTo(11f); curveTo(12.1f, 20f, 13f, 19.1f, 13f, 18f); verticalLineTo(8f); horizontalLineTo(3f); close()
            moveTo(14f, 5f); horizontalLineTo(11f); lineTo(10f, 4f); horizontalLineTo(6f); lineTo(5f, 5f); horizontalLineTo(2f); verticalLineTo(7f); horizontalLineTo(14f); close()
        }
    }

    val DeleteForever: ImageVector by lazy {
        vec("DeleteForever") {
            moveTo(6f, 19f); curveTo(6f, 20.1f, 6.9f, 21f, 8f, 21f); horizontalLineTo(16f); curveTo(17.1f, 21f, 18f, 20.1f, 18f, 19f); verticalLineTo(7f); horizontalLineTo(6f); close()
            moveTo(8.46f, 11.88f); lineTo(9.87f, 10.47f); lineTo(12f, 12.59f); lineTo(14.12f, 10.47f); lineTo(15.53f, 11.88f); lineTo(13.41f, 14f); lineTo(15.53f, 16.12f); lineTo(14.12f, 17.53f); lineTo(12f, 15.41f); lineTo(9.88f, 17.53f); lineTo(8.47f, 16.12f); lineTo(10.59f, 14f); close()
            moveTo(15.5f, 4f); lineTo(14.5f, 3f); horizontalLineTo(9.5f); lineTo(8.5f, 4f); horizontalLineTo(5f); verticalLineTo(6f); horizontalLineTo(19f); verticalLineTo(4f); close()
        }
    }

    val RestoreFromTrash: ImageVector by lazy {
        vec("RestoreFromTrash") {
            moveTo(19f, 4f); horizontalLineTo(15.5f); lineTo(14.5f, 3f); horizontalLineTo(9.5f); lineTo(8.5f, 4f); horizontalLineTo(5f); verticalLineTo(6f); horizontalLineTo(19f); close()
            moveTo(6f, 7f); verticalLineTo(19f); curveTo(6f, 20.1f, 6.9f, 21f, 8f, 21f); horizontalLineTo(16f); curveTo(17.1f, 21f, 18f, 20.1f, 18f, 19f); verticalLineTo(7f); close()
            moveTo(14f, 14f); verticalLineTo(18f); horizontalLineTo(10f); verticalLineTo(14f); horizontalLineTo(8f); lineTo(12f, 10f); lineTo(16f, 14f); close()
        }
    }

    val Restore: ImageVector by lazy { History }

    val CallMerge: ImageVector by lazy {
        vec("CallMerge") {
            moveTo(17f, 20.41f); lineTo(18.41f, 19f); lineTo(15f, 15.59f); lineTo(13.59f, 17f); close()
            moveTo(7.5f, 8f); horizontalLineTo(11f); verticalLineTo(13.59f); lineTo(5.59f, 19f); lineTo(7f, 20.41f); lineTo(13f, 14.41f); verticalLineTo(8f); horizontalLineTo(16.5f); lineTo(12f, 3.5f); close()
        }
    }

    val DriveFileMove: ImageVector by lazy {
        vec("DriveFileMove") {
            moveTo(20f, 6f); horizontalLineTo(12f); lineTo(10f, 4f); horizontalLineTo(4f); curveTo(2.9f, 4f, 2.01f, 4.9f, 2.01f, 6f); lineTo(2f, 18f); curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f); horizontalLineTo(20f); curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f); verticalLineTo(8f); curveTo(22f, 6.9f, 21.1f, 6f, 20f, 6f); close()
            moveTo(12f, 17f); verticalLineTo(14f); horizontalLineTo(8f); verticalLineTo(12f); horizontalLineTo(12f); verticalLineTo(9f); lineTo(16f, 13f); close()
        }
    }

    val ContentCopy: ImageVector by lazy {
        vec("ContentCopy") {
            moveTo(16f, 1f); horizontalLineTo(4f); curveTo(2.9f, 1f, 2f, 1.9f, 2f, 3f); verticalLineTo(17f); horizontalLineTo(4f); verticalLineTo(3f); horizontalLineTo(16f); close()
            moveTo(19f, 5f); horizontalLineTo(8f); curveTo(6.9f, 5f, 6f, 5.9f, 6f, 7f); verticalLineTo(21f); curveTo(6f, 22.1f, 6.9f, 23f, 8f, 23f); horizontalLineTo(19f); curveTo(20.1f, 23f, 21f, 22.1f, 21f, 21f); verticalLineTo(7f); curveTo(21f, 5.9f, 20.1f, 5f, 19f, 5f); close()
            moveTo(19f, 21f); horizontalLineTo(8f); verticalLineTo(7f); horizontalLineTo(19f); close()
        }
    }

    val ContentCut: ImageVector by lazy {
        vec("ContentCut") {
            moveTo(9.64f, 7.64f); curveTo(9.87f, 7.14f, 10f, 6.59f, 10f, 6f); curveTo(10f, 3.79f, 8.21f, 2f, 6f, 2f); curveTo(3.79f, 2f, 2f, 3.79f, 2f, 6f); curveTo(2f, 8.21f, 3.79f, 10f, 6f, 10f); curveTo(6.59f, 10f, 7.14f, 9.87f, 7.64f, 9.64f); lineTo(10f, 12f); lineTo(7.64f, 14.36f); curveTo(7.14f, 14.13f, 6.59f, 14f, 6f, 14f); curveTo(3.79f, 14f, 2f, 15.79f, 2f, 18f); curveTo(2f, 20.21f, 3.79f, 22f, 6f, 22f); curveTo(8.21f, 22f, 10f, 20.21f, 10f, 18f); curveTo(10f, 17.41f, 9.87f, 16.86f, 9.64f, 16.36f); lineTo(12f, 14f); lineTo(19f, 21f); horizontalLineTo(22f); verticalLineTo(20f); close()
            moveTo(6f, 8f); curveTo(4.9f, 8f, 4f, 7.1f, 4f, 6f); curveTo(4f, 4.9f, 4.9f, 4f, 6f, 4f); curveTo(7.1f, 4f, 8f, 4.9f, 8f, 6f); curveTo(8f, 7.1f, 7.1f, 8f, 6f, 8f); close()
            moveTo(6f, 20f); curveTo(4.9f, 20f, 4f, 19.1f, 4f, 18f); curveTo(4f, 16.9f, 4.9f, 16f, 6f, 16f); curveTo(7.1f, 16f, 8f, 16.9f, 8f, 18f); curveTo(8f, 19.1f, 7.1f, 20f, 6f, 20f); close()
            moveTo(19f, 3f); lineTo(13f, 9f); lineTo(15f, 11f); lineTo(22f, 4f); verticalLineTo(3f); close()
        }
    }

    val ContentPaste: ImageVector by lazy {
        vec("ContentPaste") {
            moveTo(19f, 2f); horizontalLineTo(14.82f); curveTo(14.4f, 0.84f, 13.3f, 0f, 12f, 0f); curveTo(10.7f, 0f, 9.6f, 0.84f, 9.18f, 2f); horizontalLineTo(5f); curveTo(3.9f, 2f, 3f, 2.9f, 3f, 4f); verticalLineTo(20f); curveTo(3f, 21.1f, 3.9f, 22f, 5f, 22f); horizontalLineTo(19f); curveTo(20.1f, 22f, 21f, 21.1f, 21f, 20f); verticalLineTo(4f); curveTo(21f, 2.9f, 20.1f, 2f, 19f, 2f); close()
            moveTo(12f, 2f); curveTo(12.55f, 2f, 13f, 2.45f, 13f, 3f); curveTo(13f, 3.55f, 12.55f, 4f, 12f, 4f); curveTo(11.45f, 4f, 11f, 3.55f, 11f, 3f); curveTo(11f, 2.45f, 11.45f, 2f, 12f, 2f); close()
            moveTo(19f, 20f); horizontalLineTo(5f); verticalLineTo(4f); horizontalLineTo(7f); verticalLineTo(7f); horizontalLineTo(17f); verticalLineTo(4f); horizontalLineTo(19f); close()
        }
    }

    val PushPin: ImageVector by lazy {
        vec("PushPin") {
            moveTo(16f, 9f); verticalLineTo(4f); horizontalLineTo(17f); curveTo(17.55f, 4f, 18f, 3.55f, 18f, 3f); curveTo(18f, 2.45f, 17.55f, 2f, 17f, 2f); horizontalLineTo(7f); curveTo(6.45f, 2f, 6f, 2.45f, 6f, 3f); curveTo(6f, 3.55f, 6.45f, 4f, 7f, 4f); horizontalLineTo(8f); verticalLineTo(9f); curveTo(8f, 10.66f, 6.66f, 12f, 5f, 12f); verticalLineTo(14f); horizontalLineTo(10.97f); verticalLineTo(21f); lineTo(11.97f, 22f); lineTo(12.97f, 21f); verticalLineTo(14f); horizontalLineTo(19f); verticalLineTo(12f); curveTo(17.34f, 12f, 16f, 10.66f, 16f, 9f); close()
        }
    }

    val StarBorder: ImageVector by lazy {
        vec("StarBorder") {
            moveTo(22f, 9.24f); lineTo(14.81f, 8.62f); lineTo(12f, 2f); lineTo(9.19f, 8.63f); lineTo(2f, 9.24f); lineTo(7.46f, 13.97f); lineTo(5.82f, 21f); lineTo(12f, 17.27f); lineTo(18.18f, 21f); lineTo(16.55f, 13.97f); close()
            moveTo(12f, 15.4f); lineTo(8.24f, 17.67f); lineTo(9.24f, 13.39f); lineTo(5.92f, 10.51f); lineTo(10.3f, 10.13f); lineTo(12f, 6.1f); lineTo(13.71f, 10.14f); lineTo(18.09f, 10.52f); lineTo(14.77f, 13.4f); lineTo(15.77f, 17.68f); close()
        }
    }

    val ChevronRight: ImageVector by lazy {
        vec("ChevronRight") {
            moveTo(10f, 6f); lineTo(8.59f, 7.41f); lineTo(13.17f, 12f); lineTo(8.59f, 16.59f); lineTo(10f, 18f); lineTo(16f, 12f); close()
        }
    }

    val CheckCircle: ImageVector by lazy {
        vec("CheckCircle") {
            moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f); curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f); curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f); curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f); close()
            moveTo(10f, 17f); lineTo(5f, 12f); lineTo(6.41f, 10.59f); lineTo(10f, 14.17f); lineTo(17.59f, 6.58f); lineTo(19f, 8f); close()
        }
    }

    val Highlight: ImageVector by lazy {
        vec("Highlight") {
            moveTo(6f, 14f); lineTo(9f, 17f); verticalLineTo(22f); horizontalLineTo(15f); verticalLineTo(17f); lineTo(18f, 14f); verticalLineTo(9f); horizontalLineTo(6f); close()
            moveTo(11f, 2f); horizontalLineTo(13f); verticalLineTo(5f); horizontalLineTo(11f); close()
            moveTo(3.5f, 5.88f); lineTo(4.91f, 4.47f); lineTo(7.03f, 6.59f); lineTo(5.62f, 8f); close()
            moveTo(16.96f, 6.59f); lineTo(19.08f, 4.47f); lineTo(20.49f, 5.88f); lineTo(18.37f, 8f); close()
        }
    }

    val AutoFixHigh: ImageVector by lazy {
        vec("AutoFixHigh") {
            moveTo(7.5f, 5.6f); lineTo(10f, 7f); lineTo(8.6f, 4.5f); lineTo(10f, 2f); lineTo(7.5f, 3.4f); lineTo(5f, 2f); lineTo(6.4f, 4.5f); lineTo(5f, 7f); close()
            moveTo(19.5f, 15.4f); lineTo(17f, 14f); lineTo(18.4f, 16.5f); lineTo(17f, 19f); lineTo(19.5f, 17.6f); lineTo(22f, 19f); lineTo(20.6f, 16.5f); lineTo(22f, 14f); close()
            moveTo(22f, 2f); lineTo(19.5f, 3.4f); lineTo(17f, 2f); lineTo(18.4f, 4.5f); lineTo(17f, 7f); lineTo(19.5f, 5.6f); lineTo(22f, 7f); lineTo(20.6f, 4.5f); close()
            moveTo(14.37f, 7.29f); lineTo(2.41f, 19.25f); lineTo(4.75f, 21.59f); lineTo(16.71f, 9.63f); close()
        }
    }

    val Brush: ImageVector by lazy {
        vec("Brush") {
            moveTo(7f, 14f); curveTo(5.34f, 14f, 4f, 15.34f, 4f, 17f); curveTo(4f, 18.31f, 2.84f, 19f, 2f, 19f); curveTo(2.92f, 20.22f, 4.49f, 21f, 6f, 21f); curveTo(8.21f, 21f, 10f, 19.21f, 10f, 17f); curveTo(10f, 15.34f, 8.66f, 14f, 7f, 14f); close()
            moveTo(20.71f, 4.63f); lineTo(19.37f, 3.29f); curveTo(18.98f, 2.9f, 18.35f, 2.9f, 17.96f, 3.29f); lineTo(9f, 12.25f); lineTo(11.75f, 15f); lineTo(20.71f, 6.04f); curveTo(21.1f, 5.65f, 21.1f, 5.02f, 20.71f, 4.63f); close()
        }
    }

    val TextFields: ImageVector by lazy {
        vec("TextFields") {
            moveTo(2.5f, 4f); verticalLineTo(7f); horizontalLineTo(7.5f); verticalLineTo(19f); horizontalLineTo(10.5f); verticalLineTo(7f); horizontalLineTo(15.5f); verticalLineTo(4f); close()
            moveTo(21.5f, 9f); horizontalLineTo(12.5f); verticalLineTo(12f); horizontalLineTo(15.5f); verticalLineTo(19f); horizontalLineTo(18.5f); verticalLineTo(12f); horizontalLineTo(21.5f); close()
        }
    }

    val Comment: ImageVector by lazy {
        vec("Comment") {
            moveTo(21.99f, 4f); curveTo(21.99f, 2.9f, 21.1f, 2f, 20f, 2f); horizontalLineTo(4f); curveTo(2.9f, 2f, 2f, 2.9f, 2f, 4f); verticalLineTo(16f); curveTo(2f, 17.1f, 2.9f, 18f, 4f, 18f); horizontalLineTo(18f); lineTo(22f, 22f); close()
            moveTo(18f, 14f); horizontalLineTo(6f); verticalLineTo(12f); horizontalLineTo(18f); close()
            moveTo(18f, 11f); horizontalLineTo(6f); verticalLineTo(9f); horizontalLineTo(18f); close()
            moveTo(18f, 8f); horizontalLineTo(6f); verticalLineTo(6f); horizontalLineTo(18f); close()
        }
    }

    val Category: ImageVector by lazy {
        vec("Category") {
            moveTo(12f, 2f); lineTo(6.5f, 11f); horizontalLineTo(17.5f); close()
            moveTo(17.5f, 13f); curveTo(15.01f, 13f, 13f, 15.01f, 13f, 17.5f); curveTo(13f, 19.99f, 15.01f, 22f, 17.5f, 22f); curveTo(19.99f, 22f, 22f, 19.99f, 22f, 17.5f); curveTo(22f, 15.01f, 19.99f, 13f, 17.5f, 13f); close()
            moveTo(3f, 21.5f); horizontalLineTo(11f); verticalLineTo(13.5f); horizontalLineTo(3f); close()
        }
    }

    val Gesture: ImageVector by lazy {
        vec("Gesture") {
            moveTo(4.59f, 6.89f); lineTo(6f, 8.31f); curveTo(6.77f, 7.53f, 7.91f, 6.76f, 8.53f, 7.06f); curveTo(9.18f, 7.38f, 8.55f, 8.85f, 8.11f, 9.65f); curveTo(7.44f, 10.89f, 4.92f, 14.37f, 4.92f, 16.59f); curveTo(4.92f, 18.88f, 6.53f, 20.14f, 8.43f, 20.14f); curveTo(10.17f, 20.14f, 11.49f, 18.92f, 12.19f, 17.51f); curveTo(12.66f, 18.59f, 13.48f, 19.44f, 14.7f, 19.44f); curveTo(16.82f, 19.44f, 18.08f, 16.95f, 18.77f, 15.16f); lineTo(16.92f, 14.43f); curveTo(16.33f, 15.93f, 15.54f, 17.44f, 14.7f, 17.44f); curveTo(13.99f, 17.44f, 13.73f, 16.37f, 13.8f, 15.49f); curveTo(14.08f, 14.23f, 14.79f, 12.71f, 14.79f, 11.79f); curveTo(14.79f, 10.67f, 13.85f, 9.8f, 12.71f, 9.8f); curveTo(11.61f, 9.8f, 10.74f, 10.65f, 10.35f, 11.64f); curveTo(10.1f, 12.27f, 9.54f, 14.12f, 9.28f, 15.63f); curveTo(8.88f, 16.71f, 8.18f, 17.64f, 7.64f, 17.64f); curveTo(7.08f, 17.64f, 6.92f, 16.96f, 6.92f, 16.5f); curveTo(6.92f, 15.14f, 8.85f, 12.46f, 9.87f, 10.59f); curveTo(10.89f, 8.71f, 11.49f, 6.53f, 9.7f, 5.26f); curveTo(7.72f, 3.86f, 5.69f, 5.79f, 4.59f, 6.89f); close()
        }
    }

    val CropFree: ImageVector by lazy {
        vec("CropFree") {
            moveTo(3f, 5f); verticalLineTo(9f); horizontalLineTo(5f); verticalLineTo(5f); horizontalLineTo(9f); verticalLineTo(3f); horizontalLineTo(5f); curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f); close()
            moveTo(5f, 15f); horizontalLineTo(3f); verticalLineTo(19f); curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f); horizontalLineTo(9f); verticalLineTo(19f); horizontalLineTo(5f); close()
            moveTo(19f, 19f); horizontalLineTo(15f); verticalLineTo(21f); horizontalLineTo(19f); curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f); verticalLineTo(15f); horizontalLineTo(19f); close()
            moveTo(19f, 3f); horizontalLineTo(15f); verticalLineTo(5f); horizontalLineTo(19f); verticalLineTo(9f); horizontalLineTo(21f); verticalLineTo(5f); curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f); close()
        }
    }

    val Draw: ImageVector by lazy {
        vec("Draw") {
            moveTo(18.85f, 10.39f); lineTo(20.13f, 9.11f); curveTo(20.66f, 8.58f, 20.66f, 7.73f, 20.13f, 7.2f); lineTo(18.8f, 5.87f); curveTo(18.27f, 5.34f, 17.42f, 5.34f, 16.89f, 5.87f); lineTo(15.61f, 7.15f); close()
            moveTo(17.79f, 11.45f); lineTo(11f, 18.24f); verticalLineTo(21f); horizontalLineTo(13.76f); lineTo(20.55f, 14.21f); close()
            moveTo(4f, 17f); curveTo(4f, 18.66f, 5.34f, 20f, 7f, 20f); horizontalLineTo(9f); verticalLineTo(18f); horizontalLineTo(7f); curveTo(6.45f, 18f, 6f, 17.55f, 6f, 17f); curveTo(6f, 16.45f, 6.45f, 16f, 7f, 16f); horizontalLineTo(10f); curveTo(11.66f, 16f, 13f, 14.66f, 13f, 13f); curveTo(13f, 11.34f, 11.66f, 10f, 10f, 10f); horizontalLineTo(6f); verticalLineTo(12f); horizontalLineTo(10f); curveTo(10.55f, 12f, 11f, 12.45f, 11f, 13f); curveTo(11f, 13.55f, 10.55f, 14f, 10f, 14f); horizontalLineTo(7f); curveTo(5.34f, 14f, 4f, 15.34f, 4f, 17f); close()
        }
    }

    val Verified: ImageVector by lazy {
        vec("Verified") {
            moveTo(23f, 12f); lineTo(20.56f, 9.21f); lineTo(20.9f, 5.52f); lineTo(17.29f, 4.7f); lineTo(15.4f, 1.5f); lineTo(12f, 2.96f); lineTo(8.6f, 1.5f); lineTo(6.71f, 4.69f); lineTo(3.1f, 5.5f); lineTo(3.44f, 9.2f); lineTo(1f, 12f); lineTo(3.44f, 14.79f); lineTo(3.1f, 18.49f); lineTo(6.71f, 19.31f); lineTo(8.6f, 22.5f); lineTo(12f, 21.03f); lineTo(15.4f, 22.49f); lineTo(17.29f, 19.3f); lineTo(20.9f, 18.48f); lineTo(20.56f, 14.79f); close()
            moveTo(10.09f, 16.72f); lineTo(6.29f, 12.91f); lineTo(7.77f, 11.43f); lineTo(10.09f, 13.76f); lineTo(15.94f, 7.89f); lineTo(17.42f, 9.37f); close()
        }
    }

    val EmojiEmotions: ImageVector by lazy {
        vec("EmojiEmotions") {
            moveTo(11.99f, 2f); curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f); curveTo(2f, 17.52f, 6.47f, 22f, 11.99f, 22f); curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f); curveTo(22f, 6.48f, 17.52f, 2f, 11.99f, 2f); close()
            moveTo(8.5f, 8f); curveTo(9.33f, 8f, 10f, 8.67f, 10f, 9.5f); curveTo(10f, 10.33f, 9.33f, 11f, 8.5f, 11f); curveTo(7.67f, 11f, 7f, 10.33f, 7f, 9.5f); curveTo(7f, 8.67f, 7.67f, 8f, 8.5f, 8f); close()
            moveTo(12f, 18f); curveTo(9.72f, 18f, 7.77f, 16.54f, 7.05f, 14.5f); horizontalLineTo(16.95f); curveTo(16.23f, 16.54f, 14.28f, 18f, 12f, 18f); close()
            moveTo(15.5f, 11f); curveTo(14.67f, 11f, 14f, 10.33f, 14f, 9.5f); curveTo(14f, 8.67f, 14.67f, 8f, 15.5f, 8f); curveTo(16.33f, 8f, 17f, 8.67f, 17f, 9.5f); curveTo(17f, 10.33f, 16.33f, 11f, 15.5f, 11f); close()
        }
    }

    val Link: ImageVector by lazy {
        vec("Link") {
            moveTo(3.9f, 12f); curveTo(3.9f, 10.29f, 5.29f, 8.9f, 7f, 8.9f); horizontalLineTo(11f); verticalLineTo(7f); horizontalLineTo(7f); curveTo(4.24f, 7f, 2f, 9.24f, 2f, 12f); curveTo(2f, 14.76f, 4.24f, 17f, 7f, 17f); horizontalLineTo(11f); verticalLineTo(15.1f); horizontalLineTo(7f); curveTo(5.29f, 15.1f, 3.9f, 13.71f, 3.9f, 12f); close()
            moveTo(8f, 13f); horizontalLineTo(16f); verticalLineTo(11f); horizontalLineTo(8f); close()
            moveTo(17f, 7f); horizontalLineTo(13f); verticalLineTo(8.9f); horizontalLineTo(17f); curveTo(18.71f, 8.9f, 20.1f, 10.29f, 20.1f, 12f); curveTo(20.1f, 13.71f, 18.71f, 15.1f, 17f, 15.1f); horizontalLineTo(13f); verticalLineTo(17f); horizontalLineTo(17f); curveTo(19.76f, 17f, 22f, 14.76f, 22f, 12f); curveTo(22f, 9.24f, 19.76f, 7f, 17f, 7f); close()
        }
    }

    val ColorLens: ImageVector by lazy {
        vec("ColorLens") {
            moveTo(12f, 3f); curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f); curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f); curveTo(12.83f, 21f, 13.5f, 20.33f, 13.5f, 19.5f); curveTo(13.5f, 19.11f, 13.35f, 18.76f, 13.11f, 18.49f); curveTo(12.88f, 18.23f, 12.73f, 17.88f, 12.73f, 17.5f); curveTo(12.73f, 16.67f, 13.4f, 16f, 14.23f, 16f); horizontalLineTo(16f); curveTo(19.31f, 16f, 22f, 13.31f, 22f, 10f); curveTo(22f, 6.14f, 17.52f, 3f, 12f, 3f); close()
            moveTo(6.5f, 12f); curveTo(5.67f, 12f, 5f, 11.33f, 5f, 10.5f); curveTo(5f, 9.67f, 5.67f, 9f, 6.5f, 9f); curveTo(7.33f, 9f, 8f, 9.67f, 8f, 10.5f); curveTo(8f, 11.33f, 7.33f, 12f, 6.5f, 12f); close()
            moveTo(9.5f, 8f); curveTo(8.67f, 8f, 8f, 7.33f, 8f, 6.5f); curveTo(8f, 5.67f, 8.67f, 5f, 9.5f, 5f); curveTo(10.33f, 5f, 11f, 5.67f, 11f, 6.5f); curveTo(11f, 7.33f, 10.33f, 8f, 9.5f, 8f); close()
            moveTo(14.5f, 8f); curveTo(13.67f, 8f, 13f, 7.33f, 13f, 6.5f); curveTo(13f, 5.67f, 13.67f, 5f, 14.5f, 5f); curveTo(15.33f, 5f, 16f, 5.67f, 16f, 6.5f); curveTo(16f, 7.33f, 15.33f, 8f, 14.5f, 8f); close()
            moveTo(17.5f, 12f); curveTo(16.67f, 12f, 16f, 11.33f, 16f, 10.5f); curveTo(16f, 9.67f, 16.67f, 9f, 17.5f, 9f); curveTo(18.33f, 9f, 19f, 9.67f, 19f, 10.5f); curveTo(19f, 11.33f, 18.33f, 12f, 17.5f, 12f); close()
        }
    }

    val Colorize: ImageVector by lazy {
        vec("Colorize") {
            moveTo(20.71f, 5.63f); lineTo(18.37f, 3.29f); curveTo(17.98f, 2.9f, 17.35f, 2.9f, 16.96f, 3.29f); lineTo(13.84f, 6.41f); lineTo(11.91f, 4.5f); lineTo(10.5f, 5.91f); lineTo(11.92f, 7.33f); lineTo(3f, 16.25f); verticalLineTo(21f); horizontalLineTo(7.75f); lineTo(16.67f, 12.08f); lineTo(18.09f, 13.5f); lineTo(19.5f, 12.09f); lineTo(17.58f, 10.17f); lineTo(20.7f, 7.05f); curveTo(21.1f, 6.65f, 21.1f, 6.02f, 20.71f, 5.63f); close()
            moveTo(6.92f, 19f); lineTo(5f, 17.08f); lineTo(13.06f, 9.02f); lineTo(14.98f, 10.94f); close()
        }
    }

    val GridOn: ImageVector by lazy {
        vec("GridOn") {
            moveTo(20f, 2f); horizontalLineTo(4f); curveTo(2.9f, 2f, 2f, 2.9f, 2f, 4f); verticalLineTo(20f); curveTo(2f, 21.1f, 2.9f, 22f, 4f, 22f); horizontalLineTo(20f); curveTo(21.1f, 22f, 22f, 21.1f, 22f, 20f); verticalLineTo(4f); curveTo(22f, 2.9f, 21.1f, 2f, 20f, 2f); close()
            moveTo(8f, 20f); horizontalLineTo(4f); verticalLineTo(16f); horizontalLineTo(8f); close()
            moveTo(8f, 14f); horizontalLineTo(4f); verticalLineTo(10f); horizontalLineTo(8f); close()
            moveTo(8f, 8f); horizontalLineTo(4f); verticalLineTo(4f); horizontalLineTo(8f); close()
            moveTo(14f, 20f); horizontalLineTo(10f); verticalLineTo(16f); horizontalLineTo(14f); close()
            moveTo(14f, 14f); horizontalLineTo(10f); verticalLineTo(10f); horizontalLineTo(14f); close()
            moveTo(14f, 8f); horizontalLineTo(10f); verticalLineTo(4f); horizontalLineTo(14f); close()
            moveTo(20f, 20f); horizontalLineTo(16f); verticalLineTo(16f); horizontalLineTo(20f); close()
            moveTo(20f, 14f); horizontalLineTo(16f); verticalLineTo(10f); horizontalLineTo(20f); close()
            moveTo(20f, 8f); horizontalLineTo(16f); verticalLineTo(4f); horizontalLineTo(20f); close()
        }
    }

    val Straighten: ImageVector by lazy {
        vec("Straighten") {
            moveTo(21f, 6f); horizontalLineTo(3f); curveTo(1.9f, 6f, 1f, 6.9f, 1f, 8f); verticalLineTo(16f); curveTo(1f, 17.1f, 1.9f, 18f, 3f, 18f); horizontalLineTo(21f); curveTo(22.1f, 18f, 23f, 17.1f, 23f, 16f); verticalLineTo(8f); curveTo(23f, 6.9f, 22.1f, 6f, 21f, 6f); close()
            moveTo(21f, 16f); horizontalLineTo(3f); verticalLineTo(8f); horizontalLineTo(5f); verticalLineTo(12f); horizontalLineTo(7f); verticalLineTo(8f); horizontalLineTo(9f); verticalLineTo(12f); horizontalLineTo(11f); verticalLineTo(8f); horizontalLineTo(13f); verticalLineTo(12f); horizontalLineTo(15f); verticalLineTo(8f); horizontalLineTo(17f); verticalLineTo(12f); horizontalLineTo(19f); verticalLineTo(8f); horizontalLineTo(21f); close()
        }
    }

    val OpenWith: ImageVector by lazy {
        vec("OpenWith") {
            moveTo(10f, 9f); horizontalLineTo(14f); verticalLineTo(6f); horizontalLineTo(17f); lineTo(12f, 1f); lineTo(7f, 6f); horizontalLineTo(10f); close()
            moveTo(9f, 10f); horizontalLineTo(6f); verticalLineTo(7f); lineTo(1f, 12f); lineTo(6f, 17f); verticalLineTo(14f); horizontalLineTo(9f); close()
            moveTo(23f, 12f); lineTo(18f, 7f); verticalLineTo(10f); horizontalLineTo(15f); verticalLineTo(14f); horizontalLineTo(18f); verticalLineTo(17f); close()
            moveTo(14f, 15f); horizontalLineTo(10f); verticalLineTo(18f); horizontalLineTo(7f); lineTo(12f, 23f); lineTo(17f, 18f); horizontalLineTo(14f); close()
        }
    }

    val PanTool: ImageVector by lazy {
        vec("PanTool") {
            moveTo(23f, 5.5f); verticalLineTo(20f); curveTo(23f, 22.2f, 21.2f, 24f, 19f, 24f); horizontalLineTo(11.7f); curveTo(10.62f, 24f, 9.6f, 23.57f, 8.85f, 22.8f); lineTo(1f, 14.83f); lineTo(2.6f, 13.26f); curveTo(3.16f, 12.71f, 4.02f, 12.63f, 4.68f, 13.07f); lineTo(9f, 15.9f); verticalLineTo(4f); curveTo(9f, 3.17f, 9.67f, 2.5f, 10.5f, 2.5f); curveTo(11.33f, 2.5f, 12f, 3.17f, 12f, 4f); verticalLineTo(11f); horizontalLineTo(13f); verticalLineTo(1.5f); curveTo(13f, 0.67f, 13.67f, 0f, 14.5f, 0f); curveTo(15.33f, 0f, 16f, 0.67f, 16f, 1.5f); verticalLineTo(11f); horizontalLineTo(17f); verticalLineTo(2.5f); curveTo(17f, 1.67f, 17.67f, 1f, 18.5f, 1f); curveTo(19.33f, 1f, 20f, 1.67f, 20f, 2.5f); verticalLineTo(11f); horizontalLineTo(21f); verticalLineTo(5.5f); curveTo(21f, 4.67f, 21.67f, 4f, 22.5f, 4f); curveTo(23f, 4f, 23f, 4.67f, 23f, 5.5f); close()
        }
    }

    val FlipToFront: ImageVector by lazy {
        vec("FlipToFront") {
            moveTo(3f, 13f); horizontalLineTo(5f); verticalLineTo(11f); horizontalLineTo(3f); close()
            moveTo(3f, 17f); horizontalLineTo(5f); verticalLineTo(15f); horizontalLineTo(3f); close()
            moveTo(5f, 21f); verticalLineTo(19f); horizontalLineTo(3f); curveTo(3f, 20.1f, 3.89f, 21f, 5f, 21f); close()
            moveTo(3f, 9f); horizontalLineTo(5f); verticalLineTo(7f); horizontalLineTo(3f); close()
            moveTo(15f, 21f); horizontalLineTo(17f); verticalLineTo(19f); horizontalLineTo(15f); close()
            moveTo(19f, 3f); horizontalLineTo(9f); curveTo(7.89f, 3f, 7f, 3.9f, 7f, 5f); verticalLineTo(15f); curveTo(7f, 16.1f, 7.89f, 17f, 9f, 17f); horizontalLineTo(19f); curveTo(20.1f, 17f, 21f, 16.1f, 21f, 15f); verticalLineTo(5f); curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f); close()
            moveTo(19f, 15f); horizontalLineTo(9f); verticalLineTo(5f); horizontalLineTo(19f); close()
            moveTo(11f, 21f); horizontalLineTo(13f); verticalLineTo(19f); horizontalLineTo(11f); close()
            moveTo(7f, 21f); horizontalLineTo(9f); verticalLineTo(19f); horizontalLineTo(7f); close()
        }
    }

    val FlipToBack: ImageVector by lazy {
        vec("FlipToBack") {
            moveTo(9f, 7f); horizontalLineTo(7f); verticalLineTo(9f); horizontalLineTo(9f); close()
            moveTo(9f, 11f); horizontalLineTo(7f); verticalLineTo(13f); horizontalLineTo(9f); close()
            moveTo(9f, 3f); curveTo(7.89f, 3f, 7f, 3.9f, 7f, 5f); horizontalLineTo(9f); close()
            moveTo(13f, 15f); horizontalLineTo(15f); verticalLineTo(17f); horizontalLineTo(13f); close()
            moveTo(19f, 3f); horizontalLineTo(19f); verticalLineTo(5f); horizontalLineTo(21f); curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f); close()
            moveTo(15f, 3f); horizontalLineTo(13f); verticalLineTo(5f); horizontalLineTo(15f); close()
            moveTo(9f, 17f); verticalLineTo(15f); horizontalLineTo(7f); curveTo(7f, 16.1f, 7.89f, 17f, 9f, 17f); close()
            moveTo(19f, 13f); horizontalLineTo(21f); verticalLineTo(11f); horizontalLineTo(19f); close()
            moveTo(19f, 9f); horizontalLineTo(21f); verticalLineTo(7f); horizontalLineTo(19f); close()
            moveTo(19f, 17f); curveTo(20.1f, 17f, 21f, 16.1f, 21f, 15f); horizontalLineTo(19f); close()
            moveTo(5f, 7f); horizontalLineTo(3f); verticalLineTo(19f); curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f); horizontalLineTo(17f); verticalLineTo(19f); horizontalLineTo(5f); close()
        }
    }

    val GroupWork: ImageVector by lazy {
        vec("GroupWork") {
            moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f); curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f); curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f); curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f); close()
            moveTo(8f, 17.5f); curveTo(6.62f, 17.5f, 5.5f, 16.38f, 5.5f, 15f); curveTo(5.5f, 13.62f, 6.62f, 12.5f, 8f, 12.5f); curveTo(9.38f, 12.5f, 10.5f, 13.62f, 10.5f, 15f); curveTo(10.5f, 16.38f, 9.38f, 17.5f, 8f, 17.5f); close()
            moveTo(9.5f, 8f); curveTo(9.5f, 6.62f, 10.62f, 5.5f, 12f, 5.5f); curveTo(13.38f, 5.5f, 14.5f, 6.62f, 14.5f, 8f); curveTo(14.5f, 9.38f, 13.38f, 10.5f, 12f, 10.5f); curveTo(10.62f, 10.5f, 9.5f, 9.38f, 9.5f, 8f); close()
            moveTo(16f, 17.5f); curveTo(14.62f, 17.5f, 13.5f, 16.38f, 13.5f, 15f); curveTo(13.5f, 13.62f, 14.62f, 12.5f, 16f, 12.5f); curveTo(17.38f, 12.5f, 18.5f, 13.62f, 18.5f, 15f); curveTo(18.5f, 16.38f, 17.38f, 17.5f, 16f, 17.5f); close()
        }
    }

    val ArrowUpward: ImageVector by lazy {
        vec("ArrowUpward") {
            moveTo(4f, 12f); lineTo(5.41f, 13.41f); lineTo(11f, 7.83f); verticalLineTo(20f); horizontalLineTo(13f); verticalLineTo(7.83f); lineTo(18.58f, 13.42f); lineTo(20f, 12f); lineTo(12f, 4f); close()
        }
    }

    val ArrowDownward: ImageVector by lazy {
        vec("ArrowDownward") {
            moveTo(20f, 12f); lineTo(18.59f, 10.59f); lineTo(13f, 16.17f); verticalLineTo(4f); horizontalLineTo(11f); verticalLineTo(16.17f); lineTo(5.42f, 10.58f); lineTo(4f, 12f); lineTo(12f, 20f); close()
        }
    }

    val KeyboardArrowLeft: ImageVector by lazy {
        vec("KeyboardArrowLeft", autoMirror = true) {
            moveTo(15.41f, 16.59f); lineTo(10.83f, 12f); lineTo(15.41f, 7.41f); lineTo(14f, 6f); lineTo(8f, 12f); lineTo(14f, 18f); close()
        }
    }

    val KeyboardArrowRight: ImageVector by lazy {
        vec("KeyboardArrowRight", autoMirror = true) {
            moveTo(8.59f, 16.59f); lineTo(13.17f, 12f); lineTo(8.59f, 7.41f); lineTo(10f, 6f); lineTo(16f, 12f); lineTo(10f, 18f); close()
        }
    }

    val Pause: ImageVector by lazy {
        vec("Pause") {
            moveTo(6f, 19f); horizontalLineTo(10f); verticalLineTo(5f); horizontalLineTo(6f); close()
            moveTo(14f, 5f); verticalLineTo(19f); horizontalLineTo(18f); verticalLineTo(5f); close()
        }
    }

    val PlayArrow: ImageVector by lazy {
        vec("PlayArrow") {
            moveTo(8f, 5f); verticalLineTo(19f); lineTo(19f, 12f); close()
        }
    }

    val Stop: ImageVector by lazy {
        vec("Stop") {
            moveTo(6f, 6f); horizontalLineTo(18f); verticalLineTo(18f); horizontalLineTo(6f); close()
        }
    }

    val School: ImageVector by lazy {
        vec("School") {
            moveTo(5f, 13.18f); verticalLineTo(17.18f); lineTo(12f, 21f); lineTo(19f, 17.18f); verticalLineTo(13.18f); lineTo(12f, 17f); close()
            moveTo(12f, 3f); lineTo(1f, 9f); lineTo(12f, 15f); lineTo(21f, 10.09f); verticalLineTo(17f); horizontalLineTo(23f); verticalLineTo(9f); close()
        }
    }

    val Timer: ImageVector by lazy {
        vec("Timer") {
            moveTo(15f, 1f); horizontalLineTo(9f); verticalLineTo(3f); horizontalLineTo(15f); close()
            moveTo(11f, 14f); horizontalLineTo(13f); verticalLineTo(8f); horizontalLineTo(11f); close()
            moveTo(19.03f, 7.39f); lineTo(20.45f, 5.97f); curveTo(20.02f, 5.46f, 19.55f, 4.98f, 19.04f, 4.56f); lineTo(17.62f, 5.98f); curveTo(16.07f, 4.74f, 14.12f, 4f, 12f, 4f); curveTo(7.03f, 4f, 3f, 8.03f, 3f, 13f); curveTo(3f, 17.97f, 7.02f, 22f, 12f, 22f); curveTo(16.97f, 22f, 21f, 17.97f, 21f, 13f); curveTo(21f, 10.88f, 20.26f, 8.93f, 19.03f, 7.39f); close()
            moveTo(12f, 20f); curveTo(8.13f, 20f, 5f, 16.87f, 5f, 13f); curveTo(5f, 9.13f, 8.13f, 6f, 12f, 6f); curveTo(15.87f, 6f, 19f, 9.13f, 19f, 13f); curveTo(19f, 16.87f, 15.87f, 20f, 12f, 20f); close()
        }
    }

    val Backspace: ImageVector by lazy {
        vec("Backspace", autoMirror = true) {
            moveTo(22f, 3f); horizontalLineTo(7f); curveTo(6.31f, 3f, 5.77f, 3.35f, 5.41f, 3.88f); lineTo(0f, 12f); lineTo(5.41f, 20.11f); curveTo(5.77f, 20.64f, 6.31f, 21f, 7f, 21f); horizontalLineTo(22f); curveTo(23.1f, 21f, 24f, 20.1f, 24f, 19f); verticalLineTo(5f); curveTo(24f, 3.9f, 23.1f, 3f, 22f, 3f); close()
            moveTo(19f, 15.59f); lineTo(17.59f, 17f); lineTo(14f, 13.41f); lineTo(10.41f, 17f); lineTo(9f, 15.59f); lineTo(12.59f, 12f); lineTo(9f, 8.41f); lineTo(10.41f, 7f); lineTo(14f, 10.59f); lineTo(17.59f, 7f); lineTo(19f, 8.41f); lineTo(15.41f, 12f); close()
        }
    }

    val Fingerprint: ImageVector by lazy {
        vec("Fingerprint") {
            moveTo(17.81f, 4.47f); curveTo(17.73f, 4.47f, 17.65f, 4.45f, 17.58f, 4.41f); curveTo(15.66f, 3.42f, 14f, 3f, 12.01f, 3f); curveTo(10.02f, 3f, 8.15f, 3.47f, 6.44f, 4.41f); curveTo(6.2f, 4.54f, 5.9f, 4.45f, 5.76f, 4.21f); curveTo(5.63f, 3.97f, 5.72f, 3.67f, 5.96f, 3.53f); curveTo(7.82f, 2.52f, 9.86f, 2f, 12.01f, 2f); curveTo(14.16f, 2f, 15.98f, 2.46f, 18.04f, 3.53f); curveTo(18.29f, 3.66f, 18.38f, 3.96f, 18.25f, 4.2f); curveTo(18.16f, 4.37f, 17.99f, 4.47f, 17.81f, 4.47f); close()
            moveTo(12f, 6f); curveTo(8.69f, 6f, 6f, 8.69f, 6f, 12f); curveTo(6f, 13.71f, 5.69f, 15.32f, 5.13f, 16.82f); lineTo(6.99f, 17.53f); curveTo(7.64f, 15.81f, 8f, 13.95f, 8f, 12f); curveTo(8f, 9.79f, 9.79f, 8f, 12f, 8f); curveTo(14.21f, 8f, 16f, 9.79f, 16f, 12f); curveTo(16f, 14.54f, 15.27f, 16.92f, 14.01f, 18.93f); lineTo(15.7f, 20f); curveTo(17.16f, 17.68f, 18f, 14.94f, 18f, 12f); curveTo(18f, 8.69f, 15.31f, 6f, 12f, 6f); close()
            moveTo(12f, 10f); curveTo(10.9f, 10f, 10f, 10.9f, 10f, 12f); curveTo(10f, 14.77f, 9.21f, 17.34f, 7.83f, 19.51f); lineTo(9.52f, 20.58f); curveTo(11.09f, 18.1f, 12f, 15.16f, 12f, 12f); curveTo(12f, 12f, 12f, 12f, 12f, 12f); close()
        }
    }

    val Crop: ImageVector by lazy {
        vec("Crop") {
            moveTo(17f, 15f); horizontalLineTo(19f); verticalLineTo(7f); curveTo(19f, 5.9f, 18.1f, 5f, 17f, 5f); horizontalLineTo(9f); verticalLineTo(7f); horizontalLineTo(17f); close()
            moveTo(7f, 17f); verticalLineTo(1f); horizontalLineTo(5f); verticalLineTo(5f); horizontalLineTo(1f); verticalLineTo(7f); horizontalLineTo(5f); verticalLineTo(17f); curveTo(5f, 18.1f, 5.9f, 19f, 7f, 19f); horizontalLineTo(17f); verticalLineTo(23f); horizontalLineTo(19f); verticalLineTo(19f); horizontalLineTo(23f); verticalLineTo(17f); close()
        }
    }

    val FilterBAndW: ImageVector by lazy {
        vec("FilterBAndW") {
            moveTo(19f, 3f); horizontalLineTo(5f); curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f); verticalLineTo(19f); curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f); horizontalLineTo(19f); curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f); verticalLineTo(5f); curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f); close()
            moveTo(19f, 19f); lineTo(12f, 11f); verticalLineTo(19f); horizontalLineTo(5f); lineTo(12f, 11f); verticalLineTo(5f); horizontalLineTo(19f); close()
        }
    }

    val Bookmark: ImageVector by lazy {
        vec("Bookmark") {
            moveTo(17f, 3f); horizontalLineTo(7f); curveTo(5.9f, 3f, 5.01f, 3.9f, 5.01f, 5f); lineTo(5f, 21f); lineTo(12f, 18f); lineTo(19f, 21f); verticalLineTo(5f); curveTo(19f, 3.9f, 18.1f, 3f, 17f, 3f); close()
        }
    }

    val BookmarkAdd: ImageVector by lazy {
        vec("BookmarkAdd") {
            moveTo(21f, 7f); horizontalLineTo(19f); verticalLineTo(9f); horizontalLineTo(17f); verticalLineTo(7f); horizontalLineTo(15f); verticalLineTo(5f); horizontalLineTo(17f); verticalLineTo(3f); horizontalLineTo(19f); verticalLineTo(5f); horizontalLineTo(21f); close()
            moveTo(19f, 21f); lineTo(12f, 18f); lineTo(5f, 21f); verticalLineTo(5f); curveTo(5f, 3.9f, 5.9f, 3f, 7f, 3f); horizontalLineTo(14f); verticalLineTo(5f); horizontalLineTo(7f); verticalLineTo(18f); lineTo(12f, 15.82f); lineTo(17f, 18f); verticalLineTo(11f); horizontalLineTo(19f); close()
        }
    }

    val RotateRight: ImageVector by lazy {
        vec("RotateRight") {
            moveTo(15.55f, 5.55f); lineTo(11f, 1f); verticalLineTo(4.07f); curveTo(7.06f, 4.56f, 4f, 7.92f, 4f, 12f); curveTo(4f, 16.08f, 7.05f, 19.44f, 11f, 19.93f); verticalLineTo(17.91f); curveTo(8.16f, 17.43f, 6f, 14.97f, 6f, 12f); curveTo(6f, 9.03f, 8.16f, 6.57f, 11f, 6.09f); verticalLineTo(10f); close()
            moveTo(19.93f, 11f); curveTo(19.76f, 9.61f, 19.2f, 8.3f, 18.36f, 7.21f); lineTo(16.93f, 8.64f); curveTo(17.45f, 9.34f, 17.79f, 10.14f, 17.92f, 11f); close()
            moveTo(13f, 17.91f); verticalLineTo(19.93f); curveTo(14.39f, 19.76f, 15.7f, 19.2f, 16.79f, 18.36f); lineTo(15.36f, 16.93f); curveTo(14.66f, 17.45f, 13.86f, 17.79f, 13f, 17.91f); close()
            moveTo(16.93f, 15.36f); lineTo(18.36f, 16.79f); curveTo(19.2f, 15.7f, 19.76f, 14.39f, 19.93f, 13f); horizontalLineTo(17.91f); curveTo(17.79f, 13.86f, 17.45f, 14.66f, 16.93f, 15.36f); close()
        }
    }

    val SelectAll: ImageVector by lazy {
        vec("SelectAll") {
            moveTo(3f, 5f); horizontalLineTo(5f); verticalLineTo(3f); curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f); close()
            moveTo(3f, 13f); horizontalLineTo(5f); verticalLineTo(11f); horizontalLineTo(3f); close()
            moveTo(7f, 21f); horizontalLineTo(9f); verticalLineTo(19f); horizontalLineTo(7f); close()
            moveTo(3f, 9f); horizontalLineTo(5f); verticalLineTo(7f); horizontalLineTo(3f); close()
            moveTo(13f, 3f); horizontalLineTo(11f); verticalLineTo(5f); horizontalLineTo(13f); close()
            moveTo(19f, 3f); verticalLineTo(5f); horizontalLineTo(21f); curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f); close()
            moveTo(5f, 21f); verticalLineTo(19f); horizontalLineTo(3f); curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f); close()
            moveTo(3f, 17f); horizontalLineTo(5f); verticalLineTo(15f); horizontalLineTo(3f); close()
            moveTo(9f, 3f); horizontalLineTo(7f); verticalLineTo(5f); horizontalLineTo(9f); close()
            moveTo(11f, 21f); horizontalLineTo(13f); verticalLineTo(19f); horizontalLineTo(11f); close()
            moveTo(19f, 13f); horizontalLineTo(21f); verticalLineTo(11f); horizontalLineTo(19f); close()
            moveTo(19f, 21f); curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f); horizontalLineTo(19f); close()
            moveTo(19f, 9f); horizontalLineTo(21f); verticalLineTo(7f); horizontalLineTo(19f); close()
            moveTo(19f, 17f); horizontalLineTo(21f); verticalLineTo(15f); horizontalLineTo(19f); close()
            moveTo(15f, 21f); horizontalLineTo(17f); verticalLineTo(19f); horizontalLineTo(15f); close()
            moveTo(15f, 5f); horizontalLineTo(17f); verticalLineTo(3f); horizontalLineTo(15f); close()
            moveTo(7f, 17f); horizontalLineTo(17f); verticalLineTo(7f); horizontalLineTo(7f); close()
            moveTo(9f, 9f); horizontalLineTo(15f); verticalLineTo(15f); horizontalLineTo(9f); close()
        }
    }

    val AutoAwesome: ImageVector by lazy {
        vec("AutoAwesome") {
            moveTo(19f, 9f); lineTo(20.25f, 6.25f); lineTo(23f, 5f); lineTo(20.25f, 3.75f); lineTo(19f, 1f); lineTo(17.75f, 3.75f); lineTo(15f, 5f); lineTo(17.75f, 6.25f); close()
            moveTo(11.5f, 9.5f); lineTo(9f, 4f); lineTo(6.5f, 9.5f); lineTo(1f, 12f); lineTo(6.5f, 14.5f); lineTo(9f, 20f); lineTo(11.5f, 14.5f); lineTo(17f, 12f); close()
            moveTo(19f, 15f); lineTo(17.75f, 17.75f); lineTo(15f, 19f); lineTo(17.75f, 20.25f); lineTo(19f, 23f); lineTo(20.25f, 20.25f); lineTo(23f, 19f); lineTo(20.25f, 17.75f); close()
        }
    }

    val Mic: ImageVector by lazy {
        vec("Mic") {
            moveTo(12f, 14f); curveTo(13.66f, 14f, 14.99f, 12.66f, 14.99f, 11f); lineTo(15f, 5f); curveTo(15f, 3.34f, 13.66f, 2f, 12f, 2f); curveTo(10.34f, 2f, 9f, 3.34f, 9f, 5f); verticalLineTo(11f); curveTo(9f, 12.66f, 10.34f, 14f, 12f, 14f); close()
            moveTo(17.3f, 11f); curveTo(17.3f, 14f, 14.76f, 16.1f, 12f, 16.1f); curveTo(9.24f, 16.1f, 6.7f, 14f, 6.7f, 11f); horizontalLineTo(5f); curveTo(5f, 14.41f, 7.72f, 17.23f, 11f, 17.72f); verticalLineTo(21f); horizontalLineTo(13f); verticalLineTo(17.72f); curveTo(16.28f, 17.24f, 19f, 14.42f, 19f, 11f); close()
        }
    }

    val FormatBold: ImageVector by lazy {
        vec("FormatBold") {
            moveTo(15.6f, 10.79f); curveTo(16.57f, 10.12f, 17.25f, 9.02f, 17.25f, 8f); curveTo(17.25f, 5.74f, 15.5f, 4f, 13.25f, 4f); horizontalLineTo(7f); verticalLineTo(18f); horizontalLineTo(14.04f); curveTo(16.13f, 18f, 17.75f, 16.3f, 17.75f, 14.21f); curveTo(17.75f, 12.69f, 16.89f, 11.39f, 15.6f, 10.79f); close()
            moveTo(10f, 6.5f); horizontalLineTo(13f); curveTo(13.83f, 6.5f, 14.5f, 7.17f, 14.5f, 8f); curveTo(14.5f, 8.83f, 13.83f, 9.5f, 13f, 9.5f); horizontalLineTo(10f); close()
            moveTo(13.5f, 15.5f); horizontalLineTo(10f); verticalLineTo(12.5f); horizontalLineTo(13.5f); curveTo(14.33f, 12.5f, 15f, 13.17f, 15f, 14f); curveTo(15f, 14.83f, 14.33f, 15.5f, 13.5f, 15.5f); close()
        }
    }

    val FormatItalic: ImageVector by lazy {
        vec("FormatItalic") {
            moveTo(10f, 4f); verticalLineTo(7f); horizontalLineTo(12.21f); lineTo(8.79f, 15f); horizontalLineTo(6f); verticalLineTo(18f); horizontalLineTo(14f); verticalLineTo(15f); horizontalLineTo(11.79f); lineTo(15.21f, 7f); horizontalLineTo(18f); verticalLineTo(4f); close()
        }
    }

    val FormatUnderlined: ImageVector by lazy {
        vec("FormatUnderlined") {
            moveTo(12f, 17f); curveTo(15.31f, 17f, 18f, 14.31f, 18f, 11f); verticalLineTo(3f); horizontalLineTo(15.5f); verticalLineTo(11f); curveTo(15.5f, 12.93f, 13.93f, 14.5f, 12f, 14.5f); curveTo(10.07f, 14.5f, 8.5f, 12.93f, 8.5f, 11f); verticalLineTo(3f); horizontalLineTo(6f); verticalLineTo(11f); curveTo(6f, 14.31f, 8.69f, 17f, 12f, 17f); close()
            moveTo(5f, 19f); verticalLineTo(21f); horizontalLineTo(19f); verticalLineTo(19f); close()
        }
    }

    val Warning: ImageVector by lazy {
        vec("Warning") {
            moveTo(1f, 21f); horizontalLineTo(23f); lineTo(12f, 2f); close()
            moveTo(13f, 18f); horizontalLineTo(11f); verticalLineTo(16f); horizontalLineTo(13f); close()
            moveTo(13f, 14f); horizontalLineTo(11f); verticalLineTo(10f); horizontalLineTo(13f); close()
        }
    }

    val Tune: ImageVector by lazy {
        vec("Tune") {
            moveTo(3f, 17f); verticalLineTo(19f); horizontalLineTo(9f); verticalLineTo(17f); close()
            moveTo(3f, 5f); verticalLineTo(7f); horizontalLineTo(13f); verticalLineTo(5f); close()
            moveTo(13f, 21f); verticalLineTo(19f); horizontalLineTo(21f); verticalLineTo(17f); horizontalLineTo(13f); verticalLineTo(15f); horizontalLineTo(11f); verticalLineTo(21f); close()
            moveTo(7f, 9f); verticalLineTo(11f); horizontalLineTo(3f); verticalLineTo(13f); horizontalLineTo(7f); verticalLineTo(15f); horizontalLineTo(9f); verticalLineTo(9f); close()
            moveTo(21f, 13f); verticalLineTo(11f); horizontalLineTo(11f); verticalLineTo(13f); close()
            moveTo(15f, 9f); horizontalLineTo(17f); verticalLineTo(7f); horizontalLineTo(21f); verticalLineTo(5f); horizontalLineTo(17f); verticalLineTo(3f); horizontalLineTo(15f); close()
        }
    }

    val ExpandMore: ImageVector by lazy {
        vec("ExpandMore") {
            moveTo(16.59f, 8.59f); lineTo(12f, 13.17f); lineTo(7.41f, 8.59f); lineTo(6f, 10f); lineTo(12f, 16f); lineTo(18f, 10f); close()
        }
    }

    val NearMe: ImageVector by lazy {
        vec("NearMe") {
            moveTo(5.5f, 3f)
            lineTo(19.5f, 10.5f)
            lineTo(12.8f, 12.8f)
            lineTo(10.5f, 19.5f)
            close()
        }
    }

    val Fullscreen: ImageVector by lazy {
        vec("Fullscreen") {
            moveTo(7f, 14f); horizontalLineTo(5f); verticalLineTo(19f); horizontalLineTo(10f); verticalLineTo(17f); horizontalLineTo(7f); close()
            moveTo(5f, 10f); horizontalLineTo(7f); verticalLineTo(7f); horizontalLineTo(10f); verticalLineTo(5f); horizontalLineTo(5f); close()
            moveTo(17f, 17f); horizontalLineTo(14f); verticalLineTo(19f); horizontalLineTo(19f); verticalLineTo(14f); horizontalLineTo(17f); close()
            moveTo(14f, 5f); verticalLineTo(7f); horizontalLineTo(17f); verticalLineTo(10f); horizontalLineTo(19f); verticalLineTo(5f); close()
        }
    }

    val FullscreenExit: ImageVector by lazy {
        vec("FullscreenExit") {
            moveTo(5f, 16f); horizontalLineTo(8f); verticalLineTo(19f); horizontalLineTo(10f); verticalLineTo(14f); horizontalLineTo(5f); close()
            moveTo(8f, 8f); horizontalLineTo(5f); verticalLineTo(10f); horizontalLineTo(10f); verticalLineTo(5f); horizontalLineTo(8f); close()
            moveTo(14f, 19f); horizontalLineTo(16f); verticalLineTo(16f); horizontalLineTo(19f); verticalLineTo(14f); horizontalLineTo(14f); close()
            moveTo(16f, 8f); verticalLineTo(5f); horizontalLineTo(14f); verticalLineTo(10f); horizontalLineTo(19f); verticalLineTo(8f); close()
        }
    }

    val FormatAlignLeft: ImageVector by lazy {
        vec("FormatAlignLeft") {
            moveTo(15f, 15f); horizontalLineTo(3f); verticalLineTo(17f); horizontalLineTo(15f); close()
            moveTo(15f, 7f); horizontalLineTo(3f); verticalLineTo(9f); horizontalLineTo(15f); close()
            moveTo(3f, 13f); horizontalLineTo(21f); verticalLineTo(11f); horizontalLineTo(3f); close()
            moveTo(3f, 21f); horizontalLineTo(21f); verticalLineTo(19f); horizontalLineTo(3f); close()
            moveTo(3f, 3f); verticalLineTo(5f); horizontalLineTo(21f); verticalLineTo(3f); close()
        }
    }

    val FormatAlignCenter: ImageVector by lazy {
        vec("FormatAlignCenter") {
            moveTo(7f, 15f); verticalLineTo(17f); horizontalLineTo(17f); verticalLineTo(15f); close()
            moveTo(3f, 21f); horizontalLineTo(21f); verticalLineTo(19f); horizontalLineTo(3f); close()
            moveTo(3f, 13f); horizontalLineTo(21f); verticalLineTo(11f); horizontalLineTo(3f); close()
            moveTo(7f, 7f); verticalLineTo(9f); horizontalLineTo(17f); verticalLineTo(7f); close()
            moveTo(3f, 3f); verticalLineTo(5f); horizontalLineTo(21f); verticalLineTo(3f); close()
        }
    }

    val FormatAlignRight: ImageVector by lazy {
        vec("FormatAlignRight") {
            moveTo(3f, 21f); horizontalLineTo(21f); verticalLineTo(19f); horizontalLineTo(3f); close()
            moveTo(9f, 17f); horizontalLineTo(21f); verticalLineTo(15f); horizontalLineTo(9f); close()
            moveTo(3f, 13f); horizontalLineTo(21f); verticalLineTo(11f); horizontalLineTo(3f); close()
            moveTo(9f, 9f); horizontalLineTo(21f); verticalLineTo(7f); horizontalLineTo(9f); close()
            moveTo(3f, 3f); verticalLineTo(5f); horizontalLineTo(21f); verticalLineTo(3f); close()
        }
    }

    val Eraser: ImageVector by lazy {
        vec("Eraser") {
            moveTo(16.24f, 3.56f)
            lineTo(21.19f, 8.5f)
            curveTo(21.97f, 9.29f, 21.97f, 10.55f, 21.19f, 11.34f)
            lineTo(12f, 20.53f)
            curveTo(11.41f, 21.12f, 10.65f, 21.41f, 9.88f, 21.41f)
            horizontalLineTo(5.64f)
            lineTo(2.81f, 18.58f)
            curveTo(2.03f, 17.8f, 2.03f, 16.54f, 2.81f, 15.75f)
            lineTo(13.41f, 5.15f)
            curveTo(14.2f, 4.37f, 15.46f, 4.37f, 16.24f, 3.56f)
            close()
            moveTo(14.12f, 8.5f)
            lineTo(10.59f, 12.03f)
            lineTo(13.41f, 14.86f)
            lineTo(16.95f, 11.33f)
            close()
        }
    }

    val Layers: ImageVector by lazy {
        vec("Layers") {
            moveTo(11.99f, 18.54f); lineTo(4.62f, 12.81f); lineTo(3f, 14.07f); lineTo(12f, 21.07f); lineTo(21f, 14.07f); lineTo(19.37f, 12.8f); close()
            moveTo(12f, 16f); lineTo(19.36f, 10.27f); lineTo(21f, 9f); lineTo(12f, 2f); lineTo(3f, 9f); lineTo(4.63f, 10.27f); close()
        }
    }

    val Visibility: ImageVector by lazy {
        vec("Visibility") {
            moveTo(12f, 4.5f); curveTo(7f, 4.5f, 2.73f, 7.61f, 1f, 12f); curveTo(2.73f, 16.39f, 7f, 19.5f, 12f, 19.5f); curveTo(17f, 19.5f, 21.27f, 16.39f, 23f, 12f); curveTo(21.27f, 7.61f, 17f, 4.5f, 12f, 4.5f); close()
            moveTo(12f, 17f); curveTo(9.24f, 17f, 7f, 14.76f, 7f, 12f); curveTo(7f, 9.24f, 9.24f, 7f, 12f, 7f); curveTo(14.76f, 7f, 17f, 9.24f, 17f, 12f); curveTo(17f, 14.76f, 14.76f, 17f, 12f, 17f); close()
            moveTo(12f, 9f); curveTo(10.34f, 9f, 9f, 10.34f, 9f, 12f); curveTo(9f, 13.66f, 10.34f, 15f, 12f, 15f); curveTo(13.66f, 15f, 15f, 13.66f, 15f, 12f); curveTo(15f, 10.34f, 13.66f, 9f, 12f, 9f); close()
        }
    }

    val SwapHoriz: ImageVector by lazy {
        vec("SwapHoriz") {
            moveTo(6.99f, 11f); lineTo(3f, 15f); lineTo(6.99f, 19f); verticalLineTo(16f); horizontalLineTo(14f); verticalLineTo(14f); horizontalLineTo(6.99f); verticalLineTo(11f); close()
            moveTo(21f, 9f); lineTo(17.01f, 5f); verticalLineTo(8f); horizontalLineTo(10f); verticalLineTo(10f); horizontalLineTo(17.01f); verticalLineTo(13f); lineTo(21f, 9f); close()
        }
    }

    val Pipette: ImageVector by lazy {
        vec("Pipette") {
            moveTo(20.71f, 5.63f); lineTo(18.37f, 3.29f); curveTo(17.59f, 2.51f, 16.32f, 2.51f, 15.54f, 3.29f); lineTo(12.42f, 6.41f); lineTo(11f, 5f); lineTo(9.59f, 6.41f); lineTo(11f, 7.83f); lineTo(4f, 14.83f); verticalLineTo(20f); horizontalLineTo(9.17f); lineTo(16.17f, 13f); lineTo(17.59f, 14.41f); lineTo(19f, 13f); lineTo(17.59f, 11.59f); lineTo(20.71f, 8.46f); curveTo(21.49f, 7.68f, 21.49f, 6.41f, 20.71f, 5.63f); close()
            moveTo(8.34f, 18f); horizontalLineTo(6f); verticalLineTo(15.66f); lineTo(12.41f, 9.25f); lineTo(14.75f, 11.59f); lineTo(8.34f, 18f); close()
        }
    }

    val PublicWeb: ImageVector by lazy {
        vec("PublicWeb") {
            moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f); curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f); curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f); curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f); close()
            moveTo(11f, 19.93f); curveTo(7.05f, 19.44f, 4f, 16.08f, 4f, 12f); curveTo(4f, 11.38f, 4.08f, 10.79f, 4.21f, 10.21f); lineTo(9f, 15f); verticalLineTo(16f); curveTo(9f, 17.1f, 9.9f, 18f, 11f, 18f); verticalLineTo(19.93f); close()
            moveTo(17.9f, 17.39f); curveTo(17.64f, 16.58f, 16.9f, 16f, 16f, 16f); horizontalLineTo(15f); verticalLineTo(13f); curveTo(15f, 12.45f, 14.55f, 12f, 14f, 12f); horizontalLineTo(8f); verticalLineTo(10f); horizontalLineTo(10f); curveTo(10.55f, 10f, 11f, 9.55f, 11f, 9f); verticalLineTo(7f); horizontalLineTo(13f); curveTo(14.1f, 7f, 15f, 6.1f, 15f, 5f); verticalLineTo(4.59f); curveTo(17.93f, 5.78f, 20f, 8.65f, 20f, 12f); curveTo(20f, 14.08f, 19.2f, 15.97f, 17.9f, 17.39f); close()
        }
    }

    val VolumeUp: ImageVector by lazy {
        vec("VolumeUp") {
            moveTo(3f, 9f); verticalLineTo(15f); horizontalLineTo(7f); lineTo(12f, 20f); verticalLineTo(4f); lineTo(7f, 9f); horizontalLineTo(3f); close()
            moveTo(16.5f, 12f); curveTo(16.5f, 10.23f, 15.48f, 8.71f, 14f, 7.97f); verticalLineTo(16.02f); curveTo(15.48f, 15.29f, 16.5f, 13.77f, 16.5f, 12f); close()
            moveTo(14f, 3.23f); verticalLineTo(5.29f); curveTo(16.89f, 6.15f, 19f, 8.83f, 19f, 12f); curveTo(19f, 15.17f, 16.89f, 17.85f, 14f, 18.71f); verticalLineTo(20.77f); curveTo(18.01f, 19.86f, 21f, 16.28f, 21f, 12f); curveTo(21f, 7.72f, 18.01f, 4.14f, 14f, 3.23f); close()
        }
    }

    val LaptopWindows: ImageVector by lazy {
        vec("LaptopWindows") {
            moveTo(20f, 18f); curveTo(21.1f, 18f, 22f, 17.1f, 22f, 16f); verticalLineTo(6f); curveTo(22f, 4.9f, 21.1f, 4f, 20f, 4f); horizontalLineTo(4f); curveTo(2.9f, 4f, 2f, 4.9f, 2f, 6f); verticalLineTo(16f); curveTo(2f, 17.1f, 2.9f, 18f, 4f, 18f); horizontalLineTo(0f); verticalLineTo(20f); horizontalLineTo(24f); verticalLineTo(18f); horizontalLineTo(20f); close()
            moveTo(4f, 6f); horizontalLineTo(20f); verticalLineTo(16f); horizontalLineTo(4f); verticalLineTo(6f); close()
        }
    }

    val LockOpen: ImageVector by lazy {
        vec("LockOpen") {
            moveTo(12f, 17f)
            curveTo(13.1f, 17f, 14f, 16.1f, 14f, 15f)
            curveTo(14f, 13.9f, 13.1f, 13f, 12f, 13f)
            curveTo(10.9f, 13f, 10f, 13.9f, 10f, 15f)
            curveTo(10f, 16.1f, 10.9f, 17f, 12f, 17f)
            close()
            moveTo(18f, 8f)
            horizontalLineTo(17f)
            verticalLineTo(6f)
            curveTo(17f, 3.24f, 14.76f, 1f, 12f, 1f)
            curveTo(9.24f, 1f, 7f, 3.24f, 7f, 6f)
            horizontalLineTo(8.9f)
            curveTo(8.9f, 4.29f, 10.29f, 2.9f, 12f, 2.9f)
            curveTo(13.71f, 2.9f, 15.1f, 4.29f, 15.1f, 6f)
            verticalLineTo(8f)
            horizontalLineTo(6f)
            curveTo(4.9f, 8f, 4f, 8.9f, 4f, 10f)
            verticalLineTo(20f)
            curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
            horizontalLineTo(18f)
            curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
            verticalLineTo(10f)
            curveTo(20f, 8.9f, 19.1f, 8f, 18f, 8f)
            close()
            moveTo(18f, 20f)
            horizontalLineTo(6f)
            verticalLineTo(10f)
            horizontalLineTo(18f)
            verticalLineTo(20f)
            close()
        }
    }

    val GpsFixed: ImageVector by lazy {
        vec("GpsFixed") {
            moveTo(12f, 8f); curveTo(9.79f, 8f, 8f, 9.79f, 8f, 12f); curveTo(8f, 14.21f, 9.79f, 16f, 12f, 16f); curveTo(14.21f, 16f, 16f, 14.21f, 16f, 12f); curveTo(16f, 9.79f, 14.21f, 8f, 12f, 8f); close()
            moveTo(20.94f, 11f); curveTo(20.48f, 6.83f, 17.17f, 3.52f, 13f, 3.06f); verticalLineTo(1f); horizontalLineTo(11f); verticalLineTo(3.06f); curveTo(6.83f, 3.52f, 3.52f, 6.83f, 3.06f, 11f); horizontalLineTo(1f); verticalLineTo(13f); horizontalLineTo(3.06f); curveTo(3.52f, 17.17f, 6.83f, 20.48f, 11f, 20.94f); verticalLineTo(23f); horizontalLineTo(13f); verticalLineTo(20.94f); curveTo(17.17f, 20.48f, 20.48f, 17.17f, 20.94f, 13f); horizontalLineTo(23f); verticalLineTo(11f); horizontalLineTo(20.94f); close()
            moveTo(12f, 19f); curveTo(8.13f, 19f, 5f, 15.87f, 5f, 12f); curveTo(5f, 8.13f, 8.13f, 5f, 12f, 5f); curveTo(15.87f, 5f, 19f, 8.13f, 19f, 12f); curveTo(19f, 15.87f, 15.87f, 19f, 12f, 19f); close()
        }
    }

    val FormatColorFill: ImageVector by lazy {
        vec("FormatColorFill") {
            moveTo(16.56f, 8.94f); lineTo(7.62f, 0f); lineTo(6.21f, 1.41f); lineTo(8.59f, 3.79f); lineTo(3.44f, 8.94f)
            curveTo(2.85f, 9.53f, 2.85f, 10.47f, 3.44f, 11.06f); lineTo(8.94f, 16.56f)
            curveTo(9.23f, 16.85f, 9.62f, 17f, 10f, 17f); curveTo(10.38f, 17f, 10.77f, 16.85f, 11.06f, 16.56f)
            lineTo(16.56f, 11.06f); curveTo(17.15f, 10.47f, 17.15f, 9.53f, 16.56f, 8.94f); close()
            moveTo(5.21f, 10f); lineTo(10f, 5.21f); lineTo(14.79f, 10f); horizontalLineTo(5.21f); close()
            moveTo(19f, 11.5f); curveTo(19f, 11.5f, 17f, 13.67f, 17f, 15f)
            curveTo(17f, 16.1f, 17.9f, 17f, 19f, 17f); curveTo(20.1f, 17f, 21f, 16.1f, 21f, 15f)
            curveTo(21f, 13.67f, 19f, 11.5f, 19f, 11.5f); close()
            moveTo(2f, 20f); horizontalLineTo(22f); verticalLineTo(23f); horizontalLineTo(2f); close()
        }
    }

    val Videocam: ImageVector by lazy {
        vec("Videocam") {
            moveTo(17f, 10.5f)
            verticalLineTo(7f)
            curveTo(17f, 6.45f, 16.55f, 6f, 16f, 6f)
            horizontalLineTo(4f)
            curveTo(3.45f, 6f, 3f, 6.45f, 3f, 7f)
            verticalLineTo(17f)
            curveTo(3f, 17.55f, 3.45f, 18f, 4f, 18f)
            horizontalLineTo(16f)
            curveTo(16.55f, 18f, 17f, 17.55f, 17f, 17f)
            verticalLineTo(13.5f)
            lineTo(21f, 17.5f)
            verticalLineTo(6.5f)
            lineTo(17f, 10.5f)
            close()
        }
    }

    val Remove: ImageVector by lazy {
        vec("Remove") {
            moveTo(19f, 13f)
            horizontalLineTo(5f)
            verticalLineTo(11f)
            horizontalLineTo(19f)
            verticalLineTo(13f)
            close()
        }
    }

    // ==================== Part 3 Master Vector SVG Catalog ====================

    val HandPan: ImageVector by lazy {
        strokeVec("HandPan") {
            strokePath {
                moveTo(18f, 11.5f); verticalLineTo(6.5f)
                arcTo(1.5f, 1.5f, 0f, false, false, 15f, 6.5f); verticalLineTo(10.5f)
                moveTo(15f, 10f); verticalLineTo(4.5f)
                arcTo(1.5f, 1.5f, 0f, false, false, 12f, 4.5f); verticalLineTo(10f)
                moveTo(12f, 10f); verticalLineTo(5.5f)
                arcTo(1.5f, 1.5f, 0f, false, false, 9f, 5.5f); verticalLineTo(11f)
                moveTo(9f, 11.5f); verticalLineTo(8f)
                arcTo(1.5f, 1.5f, 0f, false, false, 6f, 8f); verticalLineTo(14f)
                arcTo(6f, 6f, 0f, false, false, 12f, 20f); horizontalLineTo(13.5f)
                arcTo(5.5f, 5.5f, 0f, false, false, 19f, 14.5f); verticalLineTo(11.5f)
                arcTo(1.5f, 1.5f, 0f, false, false, 16f, 11.5f)
            }
        }
    }

    val LassoSelect: ImageVector by lazy {
        strokeVec("LassoSelect") {
            // Segmented lasso oval (vector-safe dash segments) + loop knot + tail
            strokePath {
                moveTo(4.6f, 7.6f); curveTo(6.2f, 5.5f, 9.0f, 4.5f, 12.0f, 4.5f)
                moveTo(14.8f, 4.8f); curveTo(17.5f, 5.4f, 19.6f, 7.0f, 20.3f, 9.2f)
                moveTo(20.1f, 12.2f); curveTo(19.2f, 14.4f, 16.6f, 16.0f, 13.5f, 16.4f)
                moveTo(10.3f, 16.4f); curveTo(6.8f, 16.0f, 3.9f, 13.8f, 3.6f, 10.7f)
            }
            strokePath {
                circleSubpath(7.5f, 17.5f, 2.2f)
                moveTo(7.5f, 19.7f)
                curveTo(7.7f, 20.9f, 8.7f, 21.7f, 10f, 21.7f)
            }
        }
    }

    val PenBallpoint: ImageVector by lazy {
        // Real ballpoint: click button, clip, slim barrel, cone, ball tip.
        strokeVec("PenBallpoint") {
            fillPath {
                moveTo(17.2f, 2.6f); lineTo(19.6f, 4.8f); lineTo(10.4f, 15.2f); lineTo(8.0f, 13.0f); close()
                moveTo(8.0f, 13.0f); lineTo(10.4f, 15.2f); lineTo(5.6f, 19.4f); lineTo(4.6f, 18.4f); close()
                circleSubpath(4.7f, 19.6f, 1.0f)
                moveTo(18.9f, 1.8f); lineTo(20.6f, 3.4f); lineTo(19.8f, 4.6f); lineTo(18.1f, 3.0f); close()
            }
            strokePath(1.1f) {
                moveTo(19.9f, 5.6f); lineTo(15.2f, 10.6f)
                moveTo(13.6f, 8.2f); lineTo(15.9f, 10.4f)
                moveTo(9.2f, 13.2f); lineTo(11.2f, 15.0f)
            }
        }
    }

    val PenHardTip: ImageVector by lazy {
        // Real fineliner: slim barrel, colour band, long needle sleeve.
        strokeVec("PenHardTip") {
            fillPath {
                moveTo(16.8f, 2.8f); lineTo(19.2f, 5.0f); lineTo(11.0f, 14.6f); lineTo(8.6f, 12.4f); close()
                moveTo(8.6f, 12.4f); lineTo(11.0f, 14.6f); lineTo(9.4f, 16.6f); lineTo(7.8f, 15.2f); close()
            }
            strokePath(1.4f) {
                moveTo(7.8f, 15.8f); lineTo(4.4f, 19.6f)
                moveTo(14.2f, 6.6f); lineTo(16.6f, 8.8f)
                moveTo(13.4f, 7.6f); lineTo(15.8f, 9.8f)
            }
        }
    }

    val PenFountain: ImageVector by lazy {
        // Real fountain pen: barrel, cap ring, grip, gold nib with slit.
        strokeVec("PenFountain") {
            fillPath {
                moveTo(16.6f, 2.4f); lineTo(19.8f, 5.4f); lineTo(13.4f, 12.6f); lineTo(10.2f, 9.6f); close()
                moveTo(10.2f, 9.6f); lineTo(13.4f, 12.6f); lineTo(12.2f, 14.4f); lineTo(9.8f, 12.0f); close()
                moveTo(9.8f, 12.0f); lineTo(12.2f, 14.4f); lineTo(11.4f, 17.8f); lineTo(4.2f, 20.6f); lineTo(6.6f, 13.8f); close()
            }
            strokePath(1.1f) {
                moveTo(8.6f, 15.2f); lineTo(5.2f, 19.6f)
                circleSubpath(8.4f, 15.4f, 0.9f)
                moveTo(18.6f, 5.8f); lineTo(14.6f, 10.2f)
            }
        }
    }

    val PenPencil: ImageVector by lazy {
        // Real pencil: eraser, ferrule, hex barrel, wood cone, lead.
        strokeVec("PenPencil") {
            fillPath {
                moveTo(16.4f, 2.8f); lineTo(19.4f, 5.6f); lineTo(17.8f, 7.4f); lineTo(14.8f, 4.6f); close()
                moveTo(14.8f, 4.6f); lineTo(17.8f, 7.4f); lineTo(10.2f, 15.8f); lineTo(7.2f, 13.0f); close()
                moveTo(7.2f, 13.0f); lineTo(10.2f, 15.8f); lineTo(5.8f, 18.2f); lineTo(4.4f, 16.8f); close()
                moveTo(5.8f, 18.2f); lineTo(4.0f, 20.4f); lineTo(4.4f, 16.8f); close()
            }
            strokePath(1.0f) {
                moveTo(13.8f, 5.8f); lineTo(16.8f, 8.6f)
                moveTo(12.9f, 6.8f); lineTo(15.9f, 9.6f)
                moveTo(15.6f, 5.2f); lineTo(8.4f, 13.4f)
            }
        }
    }

    val PenMarker: ImageVector by lazy {
        // Real broad marker: wide flat barrel, band, chisel felt tip.
        strokeVec("PenMarker") {
            fillPath {
                moveTo(15.8f, 2.2f); lineTo(20.4f, 6.4f); lineTo(12.6f, 15.2f); lineTo(8.0f, 11.0f); close()
                moveTo(8.0f, 11.0f); lineTo(12.6f, 15.2f); lineTo(10.8f, 17.6f); lineTo(6.8f, 14.0f); close()
                moveTo(6.8f, 14.0f); lineTo(10.8f, 17.6f); lineTo(8.6f, 20.8f); lineTo(3.8f, 17.2f); close()
            }
            strokePath(1.1f) {
                moveTo(11.4f, 8.4f); lineTo(15.8f, 12.4f)
                moveTo(18.4f, 6.2f); lineTo(12.2f, 13.2f)
            }
        }
    }

    val PenBrush: ImageVector by lazy {
        // Real paint brush: tapered handle, ferrule, bristles to a point.
        strokeVec("PenBrush") {
            fillPath {
                moveTo(18.2f, 2.2f); lineTo(20.2f, 4.0f); lineTo(13.6f, 11.8f); lineTo(11.2f, 9.6f); close()
                moveTo(11.2f, 9.6f); lineTo(13.6f, 11.8f); lineTo(11.8f, 13.8f); lineTo(9.6f, 11.8f); close()
                moveTo(9.6f, 11.8f)
                curveTo(7.6f, 13.6f, 5.4f, 16.8f, 3.6f, 20.8f)
                curveTo(7.4f, 19.6f, 10.4f, 16.8f, 11.8f, 13.8f)
                close()
            }
            strokePath(1.0f) {
                moveTo(10.6f, 10.8f); lineTo(12.8f, 12.8f)
                moveTo(9.4f, 13.4f); curveTo(7.8f, 15.6f, 6.2f, 18.0f, 5.2f, 19.8f)
            }
        }
    }

    val PenCalligraphy: ImageVector by lazy {
        // Real dip pen: slender holder, flange, flat broad nib.
        strokeVec("PenCalligraphy") {
            fillPath {
                moveTo(17.4f, 2.4f); lineTo(19.6f, 4.4f); lineTo(13.2f, 11.8f); lineTo(11.0f, 9.8f); close()
                moveTo(10.6f, 9.4f); lineTo(13.6f, 12.2f); lineTo(12.6f, 13.6f); lineTo(9.8f, 11.0f); close()
                moveTo(9.8f, 11.0f); lineTo(12.6f, 13.6f); lineTo(9.6f, 19.6f); lineTo(3.6f, 17.4f); close()
            }
            strokePath(1.0f) {
                moveTo(9.4f, 13.8f); lineTo(7.4f, 18.2f)
                circleSubpath(9.6f, 13.6f, 0.8f)
            }
        }
    }

    fun penStyleIcon(style: PenStyle): ImageVector = when (style) {
        PenStyle.BALLPOINT -> PenBallpoint
        PenStyle.HARD_TIPPED -> PenHardTip
        PenStyle.FOUNTAIN -> PenFountain
        PenStyle.PENCIL -> PenPencil
        PenStyle.MARKER -> PenMarker
        PenStyle.BRUSH -> PenBrush
        PenStyle.CALLIGRAPHY -> PenCalligraphy
    }

    val HighlighterTool: ImageVector by lazy {
        // Real highlighter: wide flat barrel, cap band, chisel tip, mark.
        strokeVec("HighlighterTool") {
            fillPath {
                moveTo(15.6f, 2.4f); lineTo(20.2f, 6.6f); lineTo(12.8f, 15.0f); lineTo(8.2f, 10.8f); close()
                moveTo(8.2f, 10.8f); lineTo(12.8f, 15.0f); lineTo(11.2f, 17.2f); lineTo(7.0f, 13.4f); close()
                moveTo(7.0f, 13.4f); lineTo(11.2f, 17.2f); lineTo(9.4f, 20.0f); lineTo(4.6f, 16.6f); close()
            }
            strokePath(2.2f) {
                moveTo(3.6f, 21.2f); horizontalLineTo(17.0f)
            }
            strokePath(1.0f) {
                moveTo(11.2f, 8.2f); lineTo(15.6f, 12.2f)
            }
        }
    }

    val LaserPointer: ImageVector by lazy {
        // Real laser pointer: slim cylinder, button, beam to a dot.
        strokeVec("LaserPointer") {
            fillPath {
                moveTo(15.4f, 3.0f); lineTo(18.0f, 5.4f); lineTo(11.2f, 13.2f); lineTo(8.6f, 10.8f); close()
                moveTo(8.6f, 10.8f); lineTo(11.2f, 13.2f); lineTo(10.0f, 14.8f); lineTo(7.8f, 12.8f); close()
                circleSubpath(4.2f, 19.8f, 1.9f)
            }
            strokePath(1.3f) {
                moveTo(9.2f, 13.8f); lineTo(5.8f, 18.0f)
                moveTo(13.8f, 7.2f); lineTo(15.6f, 8.8f)
            }
        }
    }

    val EraserStroke: ImageVector by lazy {
        // Real block eraser: top/front/side faces with a paper sleeve.
        strokeVec("EraserStroke") {
            fillPath {
                moveTo(4.5f, 9.5f); lineTo(8.0f, 6.5f); lineTo(19.5f, 6.5f); lineTo(16.0f, 9.5f); close()
                moveTo(16.0f, 9.5f); lineTo(19.5f, 6.5f); lineTo(19.5f, 15.5f); lineTo(16.0f, 18.5f); close()
                moveTo(4.5f, 9.5f); lineTo(16.0f, 9.5f); lineTo(16.0f, 18.5f); lineTo(4.5f, 18.5f); close()
            }
            strokePath(1.2f) {
                moveTo(8.5f, 9.5f); verticalLineTo(18.5f)
                moveTo(12.5f, 9.5f); verticalLineTo(18.5f)
                moveTo(8.5f, 9.5f); lineTo(12.0f, 6.5f)
                moveTo(12.5f, 9.5f); lineTo(16.0f, 6.5f)
                moveTo(3.5f, 21.2f); horizontalLineTo(17.0f)
            }
        }
    }

    val TextTt: ImageVector by lazy {
        strokeVec("TextTt") {
            strokePath(2.0f) {
                moveTo(4f, 6f); horizontalLineTo(16f); moveTo(10f, 6f); verticalLineTo(19f)
                moveTo(14f, 12f); horizontalLineTo(21f); moveTo(17.5f, 12f); verticalLineTo(19f)
            }
        }
    }

    val ShapesTool: ImageVector by lazy {
        strokeVec("ShapesTool") {
            strokePath {
                moveTo(8f, 4f); lineTo(13f, 12f); horizontalLineTo(3f); close()
                circleSubpath(16.5f, 15.5f, 4.5f)
                moveTo(5f, 15f); horizontalLineTo(9f)
                arcTo(1f, 1f, 0f, false, true, 10f, 16f); verticalLineTo(20f)
                arcTo(1f, 1f, 0f, false, true, 9f, 21f); horizontalLineTo(5f)
                arcTo(1f, 1f, 0f, false, true, 4f, 20f); verticalLineTo(16f)
                arcTo(1f, 1f, 0f, false, true, 5f, 15f); close()
            }
        }
    }

    val InsertCircle: ImageVector by lazy {
        strokeVec("InsertCircle") {
            strokePath(2.0f) {
                circleSubpath(12f, 12f, 9f)
                moveTo(12f, 8f); verticalLineTo(16f)
                moveTo(8f, 12f); horizontalLineTo(16f)
            }
        }
    }

    val BookmarkRibbon: ImageVector by lazy {
        strokeVec("BookmarkRibbon") {
            strokePath {
                moveTo(19f, 21f); lineTo(12f, 16f); lineTo(5f, 21f); verticalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 7f, 3f); horizontalLineTo(17f)
                arcTo(2f, 2f, 0f, false, true, 19f, 5f); close()
            }
        }
    }

    val Rotate90: ImageVector by lazy {
        strokeVec("Rotate90") {
            strokePath {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = true, 18f, 5.3f)
                lineTo(21f, 8f)
                moveTo(21f, 3f); verticalLineTo(8f); horizontalLineTo(16f)
            }
        }
    }

    val OpacityEye: ImageVector by lazy {
        strokeVec("OpacityEye") {
            strokePath {
                moveTo(1f, 12f)
                curveTo(3.2f, 7.6f, 7.1f, 4f, 12f, 4f)
                curveTo(16.9f, 4f, 20.8f, 7.6f, 23f, 12f)
                curveTo(20.8f, 16.4f, 16.9f, 20f, 12f, 20f)
                curveTo(7.1f, 20f, 3.2f, 16.4f, 1f, 12f); close()
                circleSubpath(12f, 12f, 3f)
            }
        }
    }

    val NavHomeOutline: ImageVector by lazy {
        strokeVec("NavHomeOutline") {
            strokePath(2.0f) {
                moveTo(3f, 10.5f); lineTo(12f, 3f); lineTo(21f, 10.5f); verticalLineTo(20f)
                arcTo(2f, 2f, 0f, false, true, 19f, 22f); horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 20f); close()
                moveTo(9f, 22f); verticalLineTo(12f); horizontalLineTo(15f); verticalLineTo(22f)
            }
        }
    }

    val NavRecentClock: ImageVector by lazy {
        strokeVec("NavRecentClock") {
            strokePath(2.0f) {
                circleSubpath(12f, 12f, 9f)
                moveTo(12f, 7f); verticalLineTo(12f); lineTo(15f, 14f)
            }
        }
    }

    val NavStarOutline: ImageVector by lazy {
        strokeVec("NavStarOutline") {
            strokePath(2.0f) {
                moveTo(12f, 3f); lineTo(15f, 9f); lineTo(21.5f, 9.8f)
                lineTo(16.8f, 14.3f); lineTo(18f, 20.8f); lineTo(12f, 17.6f)
                lineTo(6f, 20.8f); lineTo(7.2f, 14.3f); lineTo(2.5f, 9.8f); lineTo(9f, 9f); close()
            }
        }
    }

    val SettingsSliders: ImageVector by lazy {
        strokeVec("SettingsSliders") {
            strokePath(2.0f) {
                moveTo(4f, 7f); horizontalLineTo(6.8f); moveTo(11.2f, 7f); horizontalLineTo(20f)
                circleSubpath(9f, 7f, 2.2f)
                moveTo(4f, 17f); horizontalLineTo(12.8f); moveTo(17.2f, 17f); horizontalLineTo(20f)
                circleSubpath(15f, 17f, 2.2f)
            }
        }
    }

    val ThemeSun: ImageVector by lazy {
        strokeVec("ThemeSun") {
            strokePath {
                circleSubpath(12f, 12f, 4f)
                moveTo(12f, 2f); verticalLineTo(4f)
                moveTo(12f, 20f); verticalLineTo(22f)
                moveTo(4.93f, 4.93f); lineTo(6.34f, 6.34f)
                moveTo(17.66f, 17.66f); lineTo(19.07f, 19.07f)
                moveTo(2f, 12f); horizontalLineTo(4f)
                moveTo(20f, 12f); horizontalLineTo(22f)
                moveTo(4.93f, 19.07f); lineTo(6.34f, 17.66f)
                moveTo(17.66f, 6.34f); lineTo(19.07f, 4.93f)
            }
        }
    }

    val ThemeMoon: ImageVector by lazy {
        strokeVec("ThemeMoon") {
            strokePath {
                moveTo(21f, 12.79f)
                arcTo(9f, 9f, 0f, true, true, 11.21f, 3f)
                arcTo(7f, 7f, 0f, false, false, 21f, 12.79f)
                close()
            }
        }
    }

    val ThemeMonitor: ImageVector by lazy {
        strokeVec("ThemeMonitor") {
            strokePath {
                moveTo(4f, 4f); horizontalLineTo(20f); arcTo(2f, 2f, 0f, false, true, 22f, 6f)
                verticalLineTo(15f); arcTo(2f, 2f, 0f, false, true, 20f, 17f); horizontalLineTo(4f)
                arcTo(2f, 2f, 0f, false, true, 2f, 15f); verticalLineTo(6f)
                arcTo(2f, 2f, 0f, false, true, 4f, 4f); close()
                moveTo(8f, 21f); horizontalLineTo(16f)
                moveTo(12f, 17f); verticalLineTo(21f)
            }
        }
    }

    val ExportPdf: ImageVector by lazy {
        strokeVec("ExportPdf") {
            strokePath(2.0f) {
                moveTo(14f, 2f); horizontalLineTo(6f); arcTo(2f, 2f, 0f, false, false, 4f, 4f)
                verticalLineTo(20f); arcTo(2f, 2f, 0f, false, false, 6f, 22f); horizontalLineTo(18f)
                arcTo(2f, 2f, 0f, false, false, 20f, 20f); verticalLineTo(8f); close()
                moveTo(14f, 2f); verticalLineTo(8f); horizontalLineTo(20f)
                moveTo(8f, 14f); horizontalLineTo(16f)
                moveTo(8f, 18f); horizontalLineTo(13f)
            }
        }
    }

    val ExportWord: ImageVector by lazy {
        strokeVec("ExportWord") {
            strokePath(2.0f) {
                moveTo(14f, 2f); horizontalLineTo(6f); arcTo(2f, 2f, 0f, false, false, 4f, 4f)
                verticalLineTo(20f); arcTo(2f, 2f, 0f, false, false, 6f, 22f); horizontalLineTo(18f)
                arcTo(2f, 2f, 0f, false, false, 20f, 20f); verticalLineTo(8f); close()
                moveTo(14f, 2f); verticalLineTo(8f); horizontalLineTo(20f)
                moveTo(8f, 13f); lineTo(9.5f, 17f); lineTo(11f, 14f); lineTo(12.5f, 17f); lineTo(14f, 13f)
            }
        }
    }

    val ExportPowerPoint: ImageVector by lazy {
        strokeVec("ExportPowerPoint") {
            strokePath(2.0f) {
                moveTo(5f, 4f); horizontalLineTo(19f); arcTo(2f, 2f, 0f, false, true, 21f, 6f)
                verticalLineTo(14f); arcTo(2f, 2f, 0f, false, true, 19f, 16f); horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 14f); verticalLineTo(6f)
                arcTo(2f, 2f, 0f, false, true, 5f, 4f); close()
                moveTo(8f, 20f); horizontalLineTo(16f)
                moveTo(12f, 16f); verticalLineTo(20f)
            }
        }
    }

    val ExportImage: ImageVector by lazy {
        strokeVec("ExportImage") {
            strokePath(2.0f) {
                moveTo(6f, 3f); horizontalLineTo(18f); arcTo(3f, 3f, 0f, false, true, 21f, 6f)
                verticalLineTo(18f); arcTo(3f, 3f, 0f, false, true, 18f, 21f); horizontalLineTo(6f)
                arcTo(3f, 3f, 0f, false, true, 3f, 18f); verticalLineTo(6f)
                arcTo(3f, 3f, 0f, false, true, 6f, 3f); close()
                circleSubpath(8.5f, 8.5f, 1.5f)
                moveTo(21f, 15f); lineTo(16f, 10f); lineTo(5f, 21f)
            }
        }
    }

    val DragHandleDots: ImageVector by lazy {
        vec("DragHandleDots") {
            circleSubpath(9f, 6f, 1.5f)
            circleSubpath(15f, 6f, 1.5f)
            circleSubpath(9f, 12f, 1.5f)
            circleSubpath(15f, 12f, 1.5f)
            circleSubpath(9f, 18f, 1.5f)
            circleSubpath(15f, 18f, 1.5f)
        }
    }

    val Work: ImageVector by lazy {
        vec("Work") {
            moveTo(20f, 6f); horizontalLineTo(16f); verticalLineTo(4f)
            curveTo(16f, 2.89f, 15.11f, 2f, 14f, 2f); horizontalLineTo(10f)
            curveTo(8.89f, 2f, 8f, 2.89f, 8f, 4f); verticalLineTo(6f); horizontalLineTo(4f)
            curveTo(2.89f, 6f, 2.01f, 6.89f, 2.01f, 8f); lineTo(2f, 19f)
            curveTo(2f, 20.11f, 2.89f, 21f, 4f, 21f); horizontalLineTo(20f)
            curveTo(21.11f, 21f, 22f, 20.11f, 22f, 19f); verticalLineTo(8f)
            curveTo(22f, 6.89f, 21.11f, 6f, 20f, 6f); close()
            moveTo(14f, 6f); horizontalLineTo(10f); verticalLineTo(4f); horizontalLineTo(14f); close()
        }
    }

    val StarFilled: ImageVector by lazy {
        vec("StarFilled") {
            moveTo(12f, 2f)
            lineTo(15.09f, 8.26f)
            lineTo(22f, 9.27f)
            lineTo(17f, 14.14f)
            lineTo(18.18f, 21.02f)
            lineTo(12f, 17.77f)
            lineTo(5.82f, 21.02f)
            lineTo(7f, 14.14f)
            lineTo(2f, 9.27f)
            lineTo(8.91f, 8.26f)
            close()
        }
    }

    val CalcVector: ImageVector by lazy {
        strokeVec("CalcVector") {
            strokePath(1.9f) {
                moveTo(6f, 2f); horizontalLineTo(18f); arcTo(2f, 2f, 0f, false, true, 20f, 4f)
                verticalLineTo(20f); arcTo(2f, 2f, 0f, false, true, 18f, 22f); horizontalLineTo(6f)
                arcTo(2f, 2f, 0f, false, true, 4f, 20f); verticalLineTo(4f)
                arcTo(2f, 2f, 0f, false, true, 6f, 2f); close()
                moveTo(8f, 6f); horizontalLineTo(16f); verticalLineTo(9f); horizontalLineTo(8f); close()
            }
            fillPath {
                circleSubpath(8f, 13f, 1.1f); circleSubpath(12f, 13f, 1.1f); circleSubpath(16f, 13f, 1.1f)
                circleSubpath(8f, 17f, 1.1f); circleSubpath(12f, 17f, 1.1f); circleSubpath(16f, 17f, 1.1f)
            }
        }
    }

    val MicOff: ImageVector by lazy {
        strokeVec("MicOff") {
            strokePath(1.9f) {
                moveTo(9f, 9f); verticalLineTo(12f)
                arcTo(3f, 3f, 0f, false, false, 15f, 12f)
                moveTo(9.5f, 5.2f); arcTo(3f, 3f, 0f, false, true, 15f, 6f); verticalLineTo(9.5f)
                moveTo(5f, 12f); arcTo(7f, 7f, 0f, false, false, 16.5f, 17.3f)
                moveTo(19f, 12f); arcTo(7f, 7f, 0f, false, true, 18.2f, 15.2f)
                moveTo(12f, 19f); verticalLineTo(22f)
                moveTo(8.5f, 22f); horizontalLineTo(15.5f)
                moveTo(3f, 3f); lineTo(21f, 21f)
            }
        }
    }

    val Devices: ImageVector by lazy {
        strokeVec("Devices") {
            strokePath(1.9f) {
                moveTo(4f, 6f); horizontalLineTo(18f); verticalLineTo(8f)
                moveTo(4f, 6f); verticalLineTo(17f); horizontalLineTo(12f)
                moveTo(2f, 17f); horizontalLineTo(12f)
                moveTo(15f, 9f); horizontalLineTo(21f); verticalLineTo(20f); horizontalLineTo(15f); close()
                moveTo(17.5f, 17.5f); horizontalLineTo(18.5f)
            }
        }
    }

    val Share: ImageVector by lazy {
        strokeVec("Share") {
            strokePath(1.9f) {
                moveTo(8.6f, 13.5f); lineTo(15.4f, 17.5f)
                moveTo(15.4f, 6.5f); lineTo(8.6f, 10.5f)
            }
            fillPath {
                circleSubpath(18f, 5f, 2.5f)
                circleSubpath(6f, 12f, 2.5f)
                circleSubpath(18f, 19f, 2.5f)
            }
        }
    }

    val SyncRefresh: ImageVector by lazy {
        strokeVec("SyncRefresh") {
            strokePath(2.0f) {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, false, false, 6.2f, 5.1f)
                lineTo(3f, 8f)
                moveTo(3f, 3f); verticalLineTo(8f); horizontalLineTo(8f)
                moveTo(3f, 12f)
                arcTo(9f, 9f, 0f, false, false, 17.8f, 18.9f)
                lineTo(21f, 16f)
                moveTo(16f, 16f); horizontalLineTo(21f); verticalLineTo(21f)
            }
        }
    }
}
