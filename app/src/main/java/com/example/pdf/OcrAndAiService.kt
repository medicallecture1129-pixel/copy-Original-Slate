package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import com.example.model.AnnotationType
import com.example.model.PageAnnotation
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class AiStudyTask {
    SUMMARIZE,
    TRANSLATE_BN_EN,
    EXPLAIN_SIMPLE,
    GENERATE_MCQ
}

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

/**
 * 100% Offline ML Kit OCR & Handwriting Recognition service (Zero Firebase dependencies).
 */
object OcrAndAiService {

    /**
     * Offline ML Kit OCR on a rendered PDF page bitmap.
     * Latin-script only: the bundled ML Kit model cannot read Bengali.
     * UI surfaces that show OCR results must say so.
     */
    suspend fun recognizeTextFromBitmap(bitmap: Bitmap): String = withContext(Dispatchers.Default) {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val image = InputImage.fromBitmap(bitmap, 0)
            suspendCancellableCoroutine { cont ->
                recognizer.process(image)
                    .addOnSuccessListener { result ->
                        if (cont.isActive) cont.resume(result.text)
                    }
                    .addOnFailureListener { e ->
                        if (cont.isActive) cont.resumeWithException(e)
                    }
            }
        } finally {
            // Each getClient() allocates a native pipeline; without close()
            // every OCR call leaked it for the life of the process.
            runCatching { recognizer.close() }
        }
    }

    /**
     * Handwriting-to-Text conversion: renders user's ink strokes onto a crisp white bitmap
     * and runs offline ML Kit OCR.
     */
    suspend fun recognizeHandwritingStrokes(inkStrokes: List<PageAnnotation>): String {
        val strokes = inkStrokes.filter {
            it.type == AnnotationType.INK_STROKE && it.points.size >= 2
        }
        if (strokes.isEmpty()) return ""
        val bmp = Bitmap.createBitmap(1200, 800, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        strokes.forEach { stroke ->
            val path = Path()
            path.moveTo(stroke.points[0].x * 1200f, stroke.points[0].y * 800f)
            for (i in 1 until stroke.points.size) {
                path.lineTo(stroke.points[i].x * 1200f, stroke.points[i].y * 800f)
            }
            canvas.drawPath(path, paint)
        }
        return try {
            recognizeTextFromBitmap(bmp)
        } finally {
            bmp.recycle()
        }
    }

    /**
     * Completely offline local study helper using extracted page text / ML Kit OCR (no cloud calls).
     */
    suspend fun runAiStudyTaskStream(
        task: AiStudyTask,
        pageText: String,
        pageBitmap: Bitmap?,
        isBanglaUi: Boolean,
        onChunk: (AiUiState) -> Unit
    ) {
        onChunk(AiUiState.Loading)
        val sourceText = if (pageText.isNotBlank()) {
            pageText
        } else if (pageBitmap != null) {
            runCatching { recognizeTextFromBitmap(pageBitmap) }.getOrDefault("")
        } else {
            ""
        }
        if (sourceText.isBlank()) {
            onChunk(
                AiUiState.Error(
                    if (isBanglaUi) "এই পেজ থেকে কোনো টেক্সট পাওয়া যায়নি।" else "No readable text found on this page."
                )
            )
            return
        }

        val sentences = sourceText
            .replace("\r\n", "\n")
            .split(Regex("(?<=[.।!?\\n])\\s+"))
            .map { it.trim() }
            .filter { it.length >= 8 }

        val output = when (task) {
            AiStudyTask.SUMMARIZE -> {
                val bullets = sentences.take(5).ifEmpty { listOf(sourceText.take(280)) }
                buildString {
                    appendLine(if (isBanglaUi) "মূল পয়েন্টসমূহ (অফলাইন সামারি):" else "Key Points (Offline Summary):")
                    bullets.forEach { appendLine("• $it") }
                }.trim()
            }
            AiStudyTask.TRANSLATE_BN_EN -> {
                val header = if (isBanglaUi) "শনাক্তকৃত টেক্সট (OCR):" else "Extracted Page Text:"
                "$header\n\n${sourceText.take(1500)}"
            }
            AiStudyTask.EXPLAIN_SIMPLE -> {
                val lines = sentences.take(6).ifEmpty { listOf(sourceText.take(360)) }
                lines.joinToString("\n\n")
            }
            AiStudyTask.GENERATE_MCQ -> {
                val keyLines = sentences.take(3).ifEmpty { listOf(sourceText.take(120)) }
                buildString {
                    keyLines.forEachIndexed { idx, line ->
                        appendLine("${idx + 1}. ${line.take(90)}...")
                        appendLine("   [Review key concept from page]")
                    }
                }.trim()
            }
        }
        onChunk(AiUiState.Success(output))
    }
}
