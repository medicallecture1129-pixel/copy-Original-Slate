package com.example.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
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
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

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
 * 100% Offline ML Kit OCR, Handwriting Recognition, and Local NLP Study Engine.
 */
object OcrAndAiService {

    /**
     * Offline ML Kit OCR on a bitmap with adaptive upscaling, luminance-contrast preprocessing,
     * quiet-zone white border padding, and reading-order text block sorting.
     */
    suspend fun recognizeTextFromBitmap(bitmap: Bitmap): String = withContext(Dispatchers.Default) {
        val prepared = preprocessBitmapForOcr(bitmap)
        val shouldRecyclePrepared = prepared !== bitmap
        try {
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val image = InputImage.fromBitmap(prepared, 0)
            suspendCancellableCoroutine { cont ->
                recognizer.process(image)
                    .addOnSuccessListener { result ->
                        if (!cont.isActive) return@addOnSuccessListener
                        val ordered = reconstructReadingOrder(result)
                        cont.resume(ordered.ifBlank { result.text })
                    }
                    .addOnFailureListener { e ->
                        if (cont.isActive) cont.resumeWithException(e)
                    }
            }
        } finally {
            if (shouldRecyclePrepared && !prepared.isRecycled) {
                prepared.recycle()
            }
        }
    }

    private fun preprocessBitmapForOcr(src: Bitmap): Bitmap {
        val sw = src.width.coerceAtLeast(1)
        val sh = src.height.coerceAtLeast(1)
        val minDim = min(sw, sh)
        val maxDim = max(sw, sh)
        val scale = when {
            maxDim < 1200 -> (1400f / maxDim).coerceAtMost(3.0f)
            minDim < 720 -> (900f / minDim).coerceAtMost(2.5f)
            maxDim > 2600 -> 2400f / maxDim
            else -> 1f
        }
        val tw = (sw * scale).roundToInt().coerceIn(32, 2600)
        val th = (sh * scale).roundToInt().coerceIn(32, 2600)
        val margin = 24
        val out = Bitmap.createBitmap(tw + margin * 2, th + margin * 2, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        val cm = ColorMatrix().apply {
            setSaturation(0.18f)
            val contrast = 1.24f
            val translate = (-0.5f * contrast + 0.5f) * 255f + 6f
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, translate,
                        0f, contrast, 0f, 0f, translate,
                        0f, 0f, contrast, 0f, translate,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        val dstRect = android.graphics.Rect(margin, margin, margin + tw, margin + th)
        canvas.drawBitmap(src, null, dstRect, paint)
        return out
    }

    private fun reconstructReadingOrder(result: com.google.mlkit.vision.text.Text): String {
        val blocks = result.textBlocks
        if (blocks.isEmpty()) return result.text.trim()
        val lineTolerancePx = 24
        val sortedBlocks = blocks.sortedWith(
            Comparator { a, b ->
                val ra = a.boundingBox ?: return@Comparator 0
                val rb = b.boundingBox ?: return@Comparator 0
                val bucketA = ra.top / lineTolerancePx
                val bucketB = rb.top / lineTolerancePx
                if (kotlin.math.abs(ra.top - rb.top) <= lineTolerancePx && bucketA == bucketB) {
                    ra.left.compareTo(rb.left)
                } else {
                    val yCmp = ra.top.compareTo(rb.top)
                    if (yCmp != 0) yCmp else ra.left.compareTo(rb.left)
                }
            }
        )
        return sortedBlocks
            .mapNotNull { block ->
                val cleaned = block.lines.joinToString("\n") { it.text.trim() }.trim()
                cleaned.takeIf { it.isNotEmpty() }
            }
            .joinToString("\n\n")
            .trim()
    }

    /**
     * Handwriting-to-Text conversion: tightly crops to the union bounding box of selected ink strokes,
     * preserves natural aspect ratio, renders smooth quadratic Bezier strokes + dots onto a crisp
     * white bitmap with quiet margins, and runs offline ML Kit OCR.
     */
    suspend fun recognizeHandwritingStrokes(inkStrokes: List<PageAnnotation>): String {
        val strokes = inkStrokes.filter {
            it.type == AnnotationType.INK_STROKE && it.points.isNotEmpty()
        }
        if (strokes.isEmpty()) return ""

        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (stroke in strokes) {
            for (pt in stroke.points) {
                if (pt.x < minX) minX = pt.x
                if (pt.y < minY) minY = pt.y
                if (pt.x > maxX) maxX = pt.x
                if (pt.y > maxY) maxY = pt.y
            }
        }
        if (!minX.isFinite() || !minY.isFinite()) return ""

        // Assume typical A4-ish page aspect (1 : 1.414) for normalized point proportions
        val spanX = (maxX - minX).coerceAtLeast(0.025f)
        val spanY = ((maxY - minY) * 1.414f).coerceAtLeast(0.025f)
        val rawAspect = (spanX / spanY).coerceIn(0.25f, 8.0f)

        val contentW: Int
        val contentH: Int
        if (rawAspect >= 1f) {
            contentW = 1280
            contentH = (1280f / rawAspect).roundToInt().coerceIn(220, 1280)
        } else {
            contentH = 1280
            contentW = (1280f * rawAspect).roundToInt().coerceIn(220, 1280)
        }
        val pad = 64
        val bmpW = contentW + pad * 2
        val bmpH = contentH + pad * 2
        val normSpanY = (maxY - minY).coerceAtLeast(0.025f / 1.414f)

        fun mapX(nx: Float): Float = pad + ((nx - minX) / spanX) * contentW
        fun mapY(ny: Float): Float = pad + ((ny - minY) / normSpanY) * contentH

        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val avgDim = (contentW + contentH) * 0.5f
        val strokePx = (avgDim * 0.0085f).coerceIn(4.5f, 9.5f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.FILL
        }

        for (stroke in strokes) {
            val pts = stroke.points
            if (pts.size == 1) {
                canvas.drawCircle(mapX(pts[0].x), mapY(pts[0].y), strokePx * 0.6f, dotPaint)
                continue
            }
            val path = Path()
            var sx = mapX(pts[0].x)
            var sy = mapY(pts[0].y)
            path.moveTo(sx, sy)
            for (i in 1 until pts.size - 1) {
                val cx = mapX(pts[i].x)
                val cy = mapY(pts[i].y)
                val nx = mapX(pts[i + 1].x)
                val ny = mapY(pts[i + 1].y)
                val ex = (cx + nx) * 0.5f
                val ey = (cy + ny) * 0.5f
                path.quadTo(cx, cy, ex, ey)
                sx = ex
                sy = ey
            }
            val last = pts.last()
            path.lineTo(mapX(last.x), mapY(last.y))
            canvas.drawPath(path, paint)
        }

        return try {
            recognizeTextFromBitmap(bmp)
                .replace(Regex("[ \t]+"), " ")
                .replace(Regex("\n{3,}"), "\n\n")
                .trim()
        } finally {
            if (!bmp.isRecycled) bmp.recycle()
        }
    }

    /**
     * Completely offline local study helper using extracted page text / ML Kit OCR + local NLP.
     */
    suspend fun runAiStudyTaskStream(
        task: AiStudyTask,
        pageText: String,
        pageBitmap: Bitmap?,
        isBanglaUi: Boolean,
        onChunk: (AiUiState) -> Unit
    ) {
        onChunk(AiUiState.Loading)
        val sourceText = withContext(Dispatchers.Default) {
            if (pageText.isNotBlank()) {
                pageText
            } else if (pageBitmap != null) {
                runCatching { recognizeTextFromBitmap(pageBitmap) }.getOrDefault("")
            } else {
                ""
            }
        }
        if (sourceText.isBlank()) {
            onChunk(
                AiUiState.Error(
                    if (isBanglaUi) "এই পেজ থেকে কোনো টেক্সট পাওয়া যায়নি।" else "No readable text found on this page."
                )
            )
            return
        }

        val output = withContext(Dispatchers.Default) {
            when (task) {
                AiStudyTask.SUMMARIZE -> buildTfIdfSummary(sourceText, isBanglaUi)
                AiStudyTask.TRANSLATE_BN_EN -> buildOfflineTranslation(sourceText, isBanglaUi)
                AiStudyTask.EXPLAIN_SIMPLE -> buildSimpleExplanation(sourceText, isBanglaUi)
                AiStudyTask.GENERATE_MCQ -> buildOfflineMcqQuiz(sourceText, isBanglaUi)
            }
        }
        onChunk(AiUiState.Success(output))
    }

    // -----------------------------------------------------------------------------------------
    // Offline NLP: Extractive Summarizer (TF-IDF + TextRank-style sentence centrality)
    // -----------------------------------------------------------------------------------------

    private fun extractCleanSentences(text: String): List<String> {
        val rawLines = text.replace("\r\n", "\n")
            .replace("\r", "\n")
            .split('\n')
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.isNotBlank() }

        val merged = buildString {
            for (line in rawLines) {
                if (isNotEmpty()) {
                    val prev = last()
                    if (prev == '.' || prev == '।' || prev == '?' || prev == '!' || line.length < 48) {
                        append('\n')
                    } else {
                        append(' ')
                    }
                }
                append(line)
            }
        }

        return merged
            .split(Regex("(?<=[.।!?])\\s+|\\n+"))
            .map { it.trim() }
            .filter { it.length >= 10 }
            .distinctBy { it.lowercase() }
    }

    private fun tokenizeContentWords(sentence: String): List<String> {
        return Regex("[\\p{L}\\p{M}\\p{N}]{2,}")
            .findAll(sentence.lowercase())
            .map { it.value }
            .filter { it !in EN_STOPWORDS && it !in BN_STOPWORDS }
            .toList()
    }

    private fun buildTfIdfSummary(sourceText: String, isBanglaUi: Boolean): String {
        val sentences = extractCleanSentences(sourceText)
        if (sentences.isEmpty()) {
            val title = if (isBanglaUi) "মূল সারসংক্ষেপ:" else "Key Summary:"
            return "$title\n• ${sourceText.trim().take(320)}"
        }
        val tokenized = sentences.map { tokenizeContentWords(it) }
        val wordFreq = mutableMapOf<String, Int>()
        val docFreq = mutableMapOf<String, Int>()
        tokenized.forEach { tokens ->
            tokens.forEach { wordFreq[it] = (wordFreq[it] ?: 0) + 1 }
            tokens.toSet().forEach { docFreq[it] = (docFreq[it] ?: 0) + 1 }
        }
        val nDocs = sentences.size.coerceAtLeast(1).toDouble()
        val tfidfWeights = mutableMapOf<String, Double>()
        for ((w, tf) in wordFreq) {
            val df = docFreq[w] ?: 1
            val idf = ln((nDocs + 1.0) / (df + 0.5)) + 1.0
            tfidfWeights[w] = tf * idf
        }

        val cueWords = setOf(
            "important", "definition", "defined", "means", "therefore", "thus", "result",
            "formula", "equation", "theorem", "law", "principle", "summary", "conclusion",
            "key", "main", "causes", "effects", "সংজ্ঞা", "সূত্র", "গুরুত্বপূর্ণ", "অতএব", "কারণ", "উপসংহার"
        )

        val scores = DoubleArray(sentences.size)
        for (i in sentences.indices) {
            val tokens = tokenized[i]
            if (tokens.isEmpty()) continue
            val tfidfSum = tokens.sumOf { tfidfWeights[it] ?: 0.0 } / kotlin.math.sqrt(tokens.size.toDouble() + 2.0)
            val posBonus = if (i == 0) 1.35 else if (i == sentences.lastIndex) 1.15 else if (i < 3) 1.12 else 1.0
            val cueBonus = if (tokens.any { it in cueWords } || sentences[i].contains(':') || sentences[i].contains('=')) 1.25 else 1.0
            val lenPenalty = if (sentences[i].length > 260) 0.85 else if (sentences[i].length < 24) 0.72 else 1.0

            // Centrality similarity against other sentences
            val tokenSet = tokens.toSet()
            var centrality = 0.0
            for (j in sentences.indices) {
                if (i == j) continue
                val other = tokenized[j].toSet()
                if (other.isEmpty()) continue
                val overlap = tokenSet.count { it in other }
                if (overlap > 0) {
                    centrality += overlap / (ln(tokenSet.size + 2.0) + ln(other.size + 2.0))
                }
            }
            scores[i] = (tfidfSum + centrality * 0.65) * posBonus * cueBonus * lenPenalty
        }

        val pickCount = min(5, sentences.size)
        val chosenIndices = scores.indices
            .sortedByDescending { scores[it] }
            .take(pickCount)
            .sorted()

        val topKeywords = wordFreq.entries
            .filter { it.key.length >= 3 && !it.key.all { ch -> ch.isDigit() } }
            .sortedByDescending { it.value * (if (it.key.length >= 5) 1.3 else 1.0) }
            .take(6)
            .map { it.key }

        return buildString {
            appendLine(if (isBanglaUi) "মূল সারসংক্ষেপ (অফলাইন):" else "Key Summary (Offline):")
            appendLine()
            chosenIndices.forEach { idx ->
                appendLine("• ${sentences[idx]}")
            }
            if (topKeywords.isNotEmpty()) {
                appendLine()
                append(
                    if (isBanglaUi) "গুরুত্বপূর্ণ শব্দসমূহ: " else "Key Concepts: "
                )
                append(topKeywords.joinToString(", "))
            }
        }.trim()
    }

    // -----------------------------------------------------------------------------------------
    // Offline NLP: Structured Concept Explanation
    // -----------------------------------------------------------------------------------------

    private fun buildSimpleExplanation(sourceText: String, isBanglaUi: Boolean): String {
        val sentences = extractCleanSentences(sourceText)
        if (sentences.isEmpty()) return sourceText.take(400)

        val definitions = sentences.filter { s ->
            s.contains('=') ||
                s.contains(':') ||
                s.contains(" is defined as ", ignoreCase = true) ||
                s.contains(" is a ", ignoreCase = true) ||
                s.contains(" are ", ignoreCase = true) ||
                s.contains(" means ", ignoreCase = true) ||
                s.contains(" refers to ", ignoreCase = true) ||
                s.contains(" হলো ") ||
                s.contains(" বলে ") ||
                s.contains(" বোঝায় ")
        }.take(4)

        val explanationPoints = sentences
            .filter { it !in definitions }
            .take(5)

        val firstHeading = sourceText.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.length in 4..72 }
            ?: sentences.first().take(64)

        return buildString {
            appendLine(if (isBanglaUi) "বিষয়: $firstHeading" else "Topic: $firstHeading")
            appendLine()
            if (definitions.isNotEmpty()) {
                appendLine(if (isBanglaUi) "মূল সংজ্ঞা ও সূত্র:" else "Core Definitions & Formulas:")
                definitions.forEach { appendLine("▸ $it") }
                appendLine()
            }
            if (explanationPoints.isNotEmpty()) {
                appendLine(if (isBanglaUi) "সহজ ব্যাখ্যা (ধাপে ধাপে):" else "Simple Step-by-Step Breakdown:")
                explanationPoints.forEachIndexed { i, pt ->
                    appendLine("${i + 1}. $pt")
                }
                appendLine()
            }
            val keywords = tokenizeContentWords(sourceText)
                .groupingBy { it }.eachCount().entries
                .sortedByDescending { it.value }
                .take(4)
                .joinToString(", ") { it.key }
            if (keywords.isNotBlank()) {
                append(
                    if (isBanglaUi) {
                        "পড়ার টিপস: এই মূল শব্দগুলো ($keywords) মনে রাখলে পুরো অংশটি সহজে ব্যাখ্যা করতে পারবেন।"
                    } else {
                        "Study Tip: Focus on how ($keywords) connect together to recall the full concept."
                    }
                )
            }
        }.trim()
    }

    // -----------------------------------------------------------------------------------------
    // Offline NLP: Bilingual En <-> Bn Phrase & Word Glossary Translator
    // -----------------------------------------------------------------------------------------

    private fun buildOfflineTranslation(sourceText: String, isBanglaUi: Boolean): String {
        val sample = sourceText.trim().take(1800)
        val banglaCount = sample.count { it in '\u0980'..'\u09FF' }
        val latinCount = sample.count { it in 'a'..'z' || it in 'A'..'Z' }
        val isSourceBangla = banglaCount > latinCount / 2 && banglaCount >= 4

        val translatedLines = sample.split('\n').map { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) "" else {
                if (isSourceBangla) translateBnToEnLine(trimmed) else translateEnToBnLine(trimmed)
            }
        }.joinToString("\n").trim()

        val title = when {
            isSourceBangla && isBanglaUi -> "বাংলা → ইংরেজি (অফলাইন অনুবাদ):"
            isSourceBangla -> "Bangla → English (Offline Translation):"
            isBanglaUi -> "ইংরেজি → বাংলা (অফলাইন অনুবাদ):"
            else -> "English → Bangla (Offline Translation):"
        }
        return buildString {
            appendLine(title)
            appendLine()
            appendLine(translatedLines)
            appendLine()
            appendLine(if (isBanglaUi) "মূল অংশ:" else "Original Excerpt:")
            append(sample.take(500))
        }.trim()
    }

    private fun translateEnToBnLine(line: String): String {
        var working = line
        // 1. Multi-word phrase substitutions (case-insensitive)
        for ((enPhrase, bnPhrase) in EN_TO_BN_PHRASES) {
            val regex = Regex("\\b${Regex.escape(enPhrase)}\\b", RegexOption.IGNORE_CASE)
            working = regex.replace(working, bnPhrase)
        }
        // 2. Word-by-word lookup while preserving punctuation and numbers
        val tokenRegex = Regex("([A-Za-z]+)|([^A-Za-z]+)")
        return tokenRegex.findAll(working).joinToString("") { match ->
            val word = match.groups[1]?.value
            if (word == null) {
                match.value
            } else {
                val lower = word.lowercase()
                EN_TO_BN_WORDS[lower]
                    ?: stemEnWord(lower)?.let { EN_TO_BN_WORDS[it] }
                    ?: transliterateEnToBn(word)
            }
        }
    }

    private fun translateBnToEnLine(line: String): String {
        var working = line
        for ((bnPhrase, enPhrase) in BN_TO_EN_PHRASES) {
            if (working.contains(bnPhrase)) {
                working = working.replace(bnPhrase, enPhrase)
            }
        }
        val tokenRegex = Regex("([\\u0980-\\u09FF]+)|([^\\u0980-\\u09FF]+)")
        return tokenRegex.findAll(working).joinToString("") { match ->
            val word = match.groups[1]?.value
            if (word == null) {
                match.value
            } else {
                BN_TO_EN_WORDS[word]
                    ?: stripBnSuffix(word)?.let { BN_TO_EN_WORDS[it] }
                    ?: transliterateBnToLatin(word)
            }
        }.replace('।', '.')
    }

    private fun stemEnWord(lower: String): String? {
        return when {
            lower.endsWith("ies") && lower.length > 4 -> lower.dropLast(3) + "y"
            lower.endsWith("ing") && lower.length > 5 -> lower.dropLast(3)
            lower.endsWith("ed") && lower.length > 4 -> lower.dropLast(2)
            lower.endsWith("es") && lower.length > 4 -> lower.dropLast(2)
            lower.endsWith("s") && lower.length > 3 -> lower.dropLast(1)
            else -> null
        }
    }

    private fun stripBnSuffix(word: String): String? {
        val suffixes = listOf("গুলো", "দেরকে", "দের", "কে", "তে", "ের", "র", "টি", "টা", "য়ে", "ে")
        for (suf in suffixes) {
            if (word.length > suf.length + 1 && word.endsWith(suf)) {
                return word.dropLast(suf.length)
            }
        }
        return null
    }

    private fun transliterateBnToLatin(word: String): String {
        val map = mapOf(
            'অ' to "o", 'আ' to "a", 'ই' to "i", 'ঈ' to "ee", 'উ' to "u", 'ঊ' to "oo",
            'এ' to "e", 'ঐ' to "oi", 'ও' to "o", 'ঔ' to "ou",
            'ক' to "k", 'খ' to "kh", 'গ' to "g", 'ঘ' to "gh", 'ঙ' to "ng",
            'চ' to "ch", 'ছ' to "chh", 'জ' to "j", 'ঝ' to "jh",
            'ট' to "t", 'ঠ' to "th", 'ড' to "d", 'ঢ' to "dh", 'ণ' to "n",
            'ত' to "t", 'থ' to "th", 'দ' to "d", 'ধ' to "dh", 'ন' to "n",
            'প' to "p", 'ফ' to "f", 'ব' to "b", 'ভ' to "bh", 'ম' to "m",
            'য' to "j", 'র' to "r", 'ল' to "l", 'শ' to "sh", 'ষ' to "sh", 'স' to "s", 'হ' to "h",
            'ড়' to "r", 'ঢ়' to "rh", 'য়' to "y", 'ং' to "ng", 'ঃ' to "h", 'ঁ' to "n",
            'া' to "a", 'ি' to "i", 'ী' to "ee", 'ু' to "u", 'ূ' to "oo", 'ৃ' to "ri",
            'ে' to "e", 'ৈ' to "oi", 'ো' to "o", 'ৌ' to "ou", '্' to "",
            '০' to "0", '১' to "1", '২' to "2", '৩' to "3", '৪' to "4",
            '৫' to "5", '৬' to "6", '৭' to "7", '৮' to "8", '৯' to "9"
        )
        return word.map { map[it] ?: it.toString() }.joinToString("")
    }

    private fun transliterateEnToBn(word: String): String {
        // Keep acronyms/units readable or light phonetic Bangla
        if (word.length <= 2 || word.all { it.isUpperCase() }) return word
        return word
    }

    // -----------------------------------------------------------------------------------------
    // Offline NLP: Cloze & Definition 4-Option MCQ Generator
    // -----------------------------------------------------------------------------------------

    private data class McqItem(
        val prompt: String,
        val options: List<String>,
        val correctIndex: Int,
        val explanation: String
    )

    private fun buildOfflineMcqQuiz(sourceText: String, isBanglaUi: Boolean): String {
        val sentences = extractCleanSentences(sourceText)
            .filter { it.length in 24..220 && !it.startsWith("http", ignoreCase = true) }
        if (sentences.isEmpty()) {
            return if (isBanglaUi) "কুইজ তৈরির জন্য পর্যাপ্ত তথ্য পাওয়া যায়নি।" else "Not enough factual statements on this page to generate an MCQ quiz."
        }

        // Gather rich candidate vocabulary across the whole page for plausible distractors
        val allTerms = Regex("[\\p{L}\\p{M}]{4,}|\\d+(?:\\.\\d+)?%?")
            .findAll(sourceText)
            .map { it.value.trim() }
            .filter {
                val low = it.lowercase()
                low !in EN_STOPWORDS && low !in BN_STOPWORDS
            }
            .distinctBy { it.lowercase() }
            .toList()

        val numPool = allTerms.filter { it.first().isDigit() }
        val wordPool = allTerms.filter { !it.first().isDigit() }
        val fallbackTerms = listOf(
            "Velocity", "Momentum", "Diffusion", "Equilibrium", "Catalyst",
            "Ratio", "Hypothesis", "Coefficient", "Conduction", "Frequency",
            "Gravity", "Amplitude", "Osmosis", "Variance", "Vector"
        )

        val mcqs = mutableListOf<McqItem>()
        val usedAnswers = mutableSetOf<String>()

        for ((idx, sentence) in sentences.withIndex()) {
            if (mcqs.size >= 5) break

            val matches = Regex("[\\p{L}\\p{M}]{4,}|\\d+(?:\\.\\d+)?%?").findAll(sentence)
                .map { it.value }
                .filter { tok ->
                    val low = tok.lowercase()
                    low !in EN_STOPWORDS && low !in BN_STOPWORDS && low !in usedAnswers
                }
                .toList()
            if (matches.isEmpty()) continue

            // Prefer capitalized/technical terms or numbers as the answer target
            val answer = matches.maxByOrNull { tok ->
                var w = tok.length.toDouble()
                if (tok.first().isUpperCase() && !sentence.startsWith(tok)) w += 5.0
                if (tok.first().isDigit()) w += 3.5
                w
            } ?: continue

            val blankRegex = Regex("\\b${Regex.escape(answer)}\\b")
            val clozePrompt = if (blankRegex.containsMatchIn(sentence)) {
                blankRegex.replaceFirst(sentence, "______")
            } else {
                sentence.replaceFirst(answer, "______")
            }
            if (clozePrompt == sentence) continue

            val isNumericAnswer = answer.first().isDigit()
            val distractors = mutableListOf<String>()
            if (isNumericAnswer) {
                for (cand in numPool) {
                    if (cand != answer && distractors.size < 3) distractors.add(cand)
                }
                val baseNum = answer.trimEnd('%').toDoubleOrNull()
                if (baseNum != null) {
                    val suffix = if (answer.endsWith("%")) "%" else ""
                    val offsets = listOf(baseNum * 0.5, baseNum * 2.0, baseNum + 10.0, baseNum + 2.0)
                    for (v in offsets) {
                        if (distractors.size >= 3) break
                        val formatted = if (v == v.roundToInt().toDouble()) {
                            "${v.roundToInt()}$suffix"
                        } else {
                            String.format(java.util.Locale.US, "%.1f%s", v, suffix)
                        }
                        if (formatted != answer && formatted !in distractors) distractors.add(formatted)
                    }
                }
            } else {
                val sortedWords = wordPool
                    .filter { !it.equals(answer, ignoreCase = true) }
                    .sortedBy { kotlin.math.abs(it.length - answer.length) }
                for (cand in sortedWords) {
                    if (distractors.size >= 3) break
                    if (distractors.none { it.equals(cand, ignoreCase = true) }) {
                        distractors.add(cand)
                    }
                }
            }
            for (fb in fallbackTerms) {
                if (distractors.size >= 3) break
                if (!fb.equals(answer, ignoreCase = true) && distractors.none { it.equals(fb, ignoreCase = true) }) {
                    distractors.add(fb)
                }
            }
            if (distractors.size < 3) continue

            usedAnswers.add(answer.lowercase())
            val options = (listOf(answer) + distractors.take(3)).shuffled(Random(idx * 97 + answer.hashCode()))
            val correctIdx = options.indexOf(answer).coerceAtLeast(0)
            mcqs.add(
                McqItem(
                    prompt = clozePrompt,
                    options = options,
                    correctIndex = correctIdx,
                    explanation = sentence
                )
            )
        }

        if (mcqs.isEmpty()) {
            return if (isBanglaUi) "পর্যাপ্ত বহুনির্বাচনী প্রশ্ন তৈরি করা যায়নি।" else "Could not extract enough distinct terms for MCQs on this page."
        }

        val letters = listOf("A", "B", "C", "D")
        return buildString {
            appendLine(if (isBanglaUi) "অফলাইন অনুশীলন কুইজ (MCQ):" else "Offline Practice Quiz (MCQ):")
            appendLine()
            mcqs.forEachIndexed { qIdx, q ->
                val qLabel = if (isBanglaUi) "প্রশ্ন ${qIdx + 1}" else "Q${qIdx + 1}"
                appendLine("$qLabel. ${q.prompt}")
                q.options.forEachIndexed { oIdx, opt ->
                    appendLine("   (${letters[oIdx]}) $opt")
                }
                appendLine()
            }
            appendLine(if (isBanglaUi) "উত্তরমালা:" else "Answer Key:")
            mcqs.forEachIndexed { qIdx, q ->
                val ansLetter = letters[q.correctIndex]
                val ansText = q.options[q.correctIndex]
                appendLine("${qIdx + 1}. ($ansLetter) $ansText — ${q.explanation}")
            }
        }.trim()
    }

    // -----------------------------------------------------------------------------------------
    // Offline Lexicons & Stopwords
    // -----------------------------------------------------------------------------------------

    private val EN_STOPWORDS = setOf(
        "the", "is", "are", "was", "were", "be", "been", "being", "have", "has", "had",
        "do", "does", "did", "a", "an", "and", "or", "but", "if", "then", "else", "when",
        "at", "by", "for", "from", "in", "into", "of", "on", "to", "with", "as", "that",
        "this", "these", "those", "it", "its", "they", "them", "their", "we", "our", "you",
        "your", "he", "she", "his", "her", "which", "who", "whom", "what", "where", "why",
        "how", "not", "no", "can", "could", "will", "would", "shall", "should", "may",
        "might", "must", "also", "such", "than", "more", "most", "some", "any", "all",
        "each", "very", "here", "there", "about", "between", "through", "over", "under"
    )

    private val BN_STOPWORDS = setOf(
        "এবং", "ও", "আর", "কিন্তু", "তবে", "যদি", "তাহলে", "কারণ", "তাই", "অতএব",
        "এই", "সেই", "ওই", "এটি", "সেটি", "যা", "তা", "যে", "সে", "তার", "তাদের",
        "আমি", "আমরা", "তুমি", "তোমরা", "আপনি", "একটি", "এক", "কোনো", "কিছু", "সব",
        "হয়", "হয়েছে", "হবে", "ছিল", "আছে", "নেই", "নয়", "করে", "করা", "থেকে", "মধ্যে",
        "জন্য", "দিয়ে", "উপর", "নিচে", "সাথে", "হলো", "বলে", "কী", "কেন", "কিভাবে"
    )

    private val EN_TO_BN_PHRASES = listOf(
        "for example" to "উদাহরণস্বরূপ",
        "such as" to "যেমন",
        "in order to" to "উদ্দেশ্যে",
        "as a result" to "ফলে",
        "according to" to "অনুসারে",
        "due to" to "কারণে",
        "because of" to "কারণে",
        "known as" to "হিসেবে পরিচিত",
        "defined as" to "হিসেবে সংজ্ঞায়িত",
        "depends on" to "নির্ভর করে",
        "is called" to "বলা হয়",
        "consists of" to "গঠিত",
        "on the other hand" to "অন্যদিকে",
        "in addition" to "এছাড়াও",
        "at the same time" to "একই সময়ে",
        "total number" to "মোট সংখ্যা",
        "prime number" to "মৌলিক সংখ্যা",
        "real number" to "বাস্তব সংখ্যা",
        "chemical reaction" to "রাসায়নিক বিক্রিয়া",
        "kinetic energy" to "গতিশক্তি",
        "potential energy" to "স্থিতিশক্তি",
        "electric current" to "তড়িৎ প্রবাহ",
        "magnetic field" to "চৌম্বক ক্ষেত্র",
        "living organism" to "জীবন্ত প্রাণী"
    )

    private val EN_TO_BN_WORDS = mapOf(
        "acid" to "অ্যাসিড", "action" to "ক্রিয়া", "air" to "বায়ু", "all" to "সব",
        "always" to "সবসময়", "amount" to "পরিমাণ", "and" to "এবং", "angle" to "কোণ",
        "animal" to "প্রাণী", "answer" to "উত্তর", "area" to "ক্ষেত্রফল", "atom" to "পরমাণু",
        "average" to "গড়", "axis" to "অক্ষ", "base" to "ভিত্তি", "basic" to "মৌলিক",
        "because" to "কারণ", "between" to "মধ্যে", "blood" to "রক্ত", "body" to "দেহ",
        "book" to "বই", "brain" to "মস্তিষ্ক", "but" to "কিন্তু", "calculate" to "হিসাব করা",
        "call" to "বলা", "called" to "বলা হয়", "can" to "পারে", "carbon" to "কার্বন",
        "cause" to "কারণ", "cell" to "কোষ", "center" to "কেন্দ্র", "centre" to "কেন্দ্র",
        "change" to "পরিবর্তন", "chapter" to "অধ্যায়", "charge" to "আধান", "chemical" to "রাসায়নিক",
        "circle" to "বৃত্ত", "class" to "শ্রেণি", "cloud" to "মেঘ", "cold" to "ঠান্ডা",
        "color" to "রঙ", "colour" to "রঙ", "combine" to "যুক্ত হওয়া", "common" to "সাধারণ",
        "compare" to "তুলনা করা", "compound" to "যৌগ", "concept" to "ধারণা", "condition" to "শর্ত",
        "constant" to "ধ্রুবক", "control" to "নিয়ন্ত্রণ", "convert" to "রূপান্তর", "core" to "কেন্দ্র",
        "create" to "তৈরি করা", "current" to "প্রবাহ", "curve" to "বক্ররেখা", "cycle" to "চক্র",
        "data" to "উপাত্ত", "day" to "দিন", "decrease" to "হ্রাস পাওয়া", "define" to "সংজ্ঞায়িত করা",
        "definition" to "সংজ্ঞা", "degree" to "ডিগ্রি", "density" to "ঘনত্ব", "describe" to "বর্ণনা করা",
        "diagram" to "চিত্র", "difference" to "পার্থক্য", "different" to "ভিন্ন", "direction" to "দিক",
        "distance" to "দূরত্ব", "divide" to "ভাগ করা", "division" to "ভাগ", "earth" to "পৃথিবী",
        "easy" to "সহজ", "effect" to "প্রভাব", "electric" to "তড়িৎ", "electron" to "ইলেকট্রন",
        "element" to "মৌল", "energy" to "শক্তি", "equal" to "সমান", "equation" to "সমীকরণ",
        "even" to "জোড়", "every" to "প্রতিটি", "example" to "উদাহরণ", "explain" to "ব্যাখ্যা করা",
        "explanation" to "ব্যাখ্যা", "factor" to "উৎপাদক", "fast" to "দ্রুত", "field" to "ক্ষেত্র",
        "figure" to "চিত্র", "find" to "নির্ণয় করা", "first" to "প্রথম", "flow" to "প্রবাহ",
        "food" to "খাদ্য", "force" to "বল", "form" to "রূপ", "formula" to "সূত্র",
        "fraction" to "ভগ্নাংশ", "free" to "মুক্ত", "frequency" to "কম্পাঙ্ক", "friction" to "ঘর্ষণ",
        "from" to "থেকে", "function" to "ফাংশন", "future" to "ভবিষ্যৎ", "gas" to "গ্যাস",
        "general" to "সাধারণ", "give" to "দেওয়া", "given" to "প্রদত্ত", "good" to "ভালো",
        "graph" to "লেখচিত্র", "gravity" to "মহাকর্ষ", "great" to "বৃহৎ", "group" to "দল",
        "growth" to "বৃদ্ধি", "half" to "অর্ধেক", "hard" to "কঠিন", "have" to "আছে",
        "head" to "মাথা", "heart" to "হৃৎপিণ্ড", "heat" to "তাপ", "height" to "উচ্চতা",
        "help" to "সাহায্য", "high" to "উচ্চ", "history" to "ইতিহাস", "human" to "মানব",
        "hydrogen" to "হাইড্রোজেন", "idea" to "ধারণা", "if" to "যদি", "image" to "প্রতিবিম্ব",
        "important" to "গুরুত্বপূর্ণ", "in" to "মধ্যে", "increase" to "বৃদ্ধি পাওয়া", "index" to "সূচক",
        "information" to "তথ্য", "input" to "ইনপুট", "inside" to "ভেতরে", "integer" to "পূর্ণসংখ্যা",
        "interest" to "সুদ", "into" to "মধ্যে", "is" to "হয়", "key" to "মূল",
        "kind" to "প্রকার", "know" to "জানা", "knowledge" to "জ্ঞান", "language" to "ভাষা",
        "large" to "বড়", "last" to "শেষ", "law" to "সূত্র", "learn" to "শেখা",
        "left" to "বাম", "length" to "দৈর্ঘ্য", "less" to "কম", "lesson" to "পাঠ",
        "level" to "স্তর", "life" to "জীবন", "light" to "আলো", "like" to "মতো",
        "line" to "রেখা", "liquid" to "তরল", "list" to "তালিকা", "living" to "জীবন্ত",
        "long" to "দীর্ঘ", "low" to "নিম্ন", "machine" to "যন্ত্র", "magnet" to "চুম্বক",
        "main" to "প্রধান", "make" to "তৈরি করা", "many" to "অনেক", "mass" to "ভর",
        "material" to "পদার্থ", "math" to "গণিত", "mathematics" to "গণিত", "matter" to "পদার্থ",
        "mean" to "গড়", "meaning" to "অর্থ", "means" to "বোঝায়", "measure" to "পরিমাপ করা",
        "measurement" to "পরিমাপ", "medium" to "মাধ্যম", "metal" to "ধাতু", "method" to "পদ্ধতি",
        "middle" to "মধ্য", "mind" to "মন", "mixture" to "মিশ্রণ", "model" to "মডেল",
        "molecule" to "অণু", "money" to "টাকা", "month" to "মাস", "moon" to "চাঁদ",
        "more" to "বেশি", "most" to "সর্বাধিক", "motion" to "গতি", "move" to "চলা",
        "movement" to "চলন", "multiply" to "গুণ করা", "name" to "নাম", "natural" to "প্রাকৃতিক",
        "nature" to "প্রকৃতি", "near" to "কাছে", "necessary" to "প্রয়োজনীয়", "need" to "প্রয়োজন",
        "negative" to "ঋণাত্মক", "network" to "নেটওয়ার্ক", "new" to "নতুন", "next" to "পরবর্তী",
        "night" to "রাত", "nitrogen" to "নাইট্রোজেন", "normal" to "স্বাভাবিক", "not" to "নয়",
        "note" to "নোট", "nothing" to "কিছুই না", "nucleus" to "নিউক্লিয়াস", "number" to "সংখ্যা",
        "object" to "বস্তু", "odd" to "বিজোড়", "of" to "এর", "one" to "এক",
        "only" to "শুধুমাত্র", "open" to "খোলা", "opposite" to "বিপরীত", "or" to "অথবা",
        "orbit" to "কক্ষপথ", "order" to "ক্রম", "organic" to "জৈব", "origin" to "মূল",
        "other" to "অন্যান্য", "output" to "আউটপুট", "outside" to "বাইরে", "oxygen" to "অক্সিজেন",
        "page" to "পৃষ্ঠা", "paper" to "কাগজ", "part" to "অংশ", "particle" to "কণা",
        "pattern" to "ধারা", "percent" to "শতাংশ", "percentage" to "শতকরা", "period" to "পর্যায়",
        "person" to "ব্যক্তি", "physical" to "ভৌত", "physics" to "পদার্থবিজ্ঞান", "place" to "স্থান",
        "plan" to "পরিকল্পনা", "plane" to "তল", "planet" to "গ্রহ", "plant" to "উদ্ভিদ",
        "plus" to "যোগ", "point" to "বিন্দু", "positive" to "ধনাত্মক", "possible" to "সম্ভব",
        "potential" to "বিভব", "power" to "ক্ষমতা", "practice" to "অনুশীলন", "pressure" to "চাপ",
        "primary" to "প্রাথমিক", "prime" to "মৌলিক", "principle" to "নীতি", "problem" to "সমস্যা",
        "process" to "প্রক্রিয়া", "product" to "গুণফল", "proof" to "প্রমাণ", "property" to "ধর্ম",
        "proton" to "প্রোটন", "prove" to "প্রমাণ করা", "question" to "প্রশ্ন", "radius" to "ব্যাসার্ধ",
        "rate" to "হার", "ratio" to "অনুপাত", "ray" to "রশ্মি", "reaction" to "বিক্রিয়া",
        "read" to "পড়া", "real" to "বাস্তব", "reason" to "কারণ", "rectangle" to "আয়তক্ষেত্র",
        "reduce" to "কমানো", "reflection" to "প্রতিফলন", "refraction" to "প্রতিসরণ", "region" to "অঞ্চল",
        "relation" to "সম্পর্ক", "remember" to "মনে রাখা", "repeat" to "পুনরাবৃত্তি", "represent" to "প্রকাশ করা",
        "resistance" to "রোধ", "result" to "ফলাফল", "right" to "সঠিক", "root" to "মূল",
        "rule" to "নিয়ম", "salt" to "লবণ", "same" to "একই", "sample" to "নমুনা",
        "scale" to "স্কেল", "science" to "বিজ্ঞান", "second" to "দ্বিতীয়", "section" to "অংশ",
        "see" to "দেখা", "series" to "শ্রেণি", "set" to "সেট", "shape" to "আকৃতি",
        "short" to "সংক্ষিপ্ত", "show" to "দেখানো", "side" to "বাহু", "sign" to "চিহ্ন",
        "simple" to "সহজ", "size" to "আকার", "slow" to "ধীর", "small" to "ছোট",
        "soil" to "মাটি", "solid" to "কঠিন", "solution" to "সমাধান", "solve" to "সমাধান করা",
        "some" to "কিছু", "sound" to "শব্দ", "source" to "উৎস", "space" to "স্থান",
        "special" to "বিশেষ", "speed" to "দ্রুতি", "sphere" to "গোলক", "square" to "বর্গ",
        "standard" to "প্রমাণ", "star" to "তারা", "state" to "অবস্থা", "statement" to "বিবৃতি",
        "step" to "ধাপ", "store" to "সংরক্ষণ করা", "story" to "গল্প", "straight" to "সরল",
        "strength" to "শক্তি", "strong" to "শক্তিশালী", "structure" to "গঠন", "student" to "শিক্ষার্থী",
        "study" to "অধ্যয়ন", "subject" to "বিষয়", "substance" to "পদার্থ", "subtract" to "বিয়োগ করা",
        "sum" to "যোগফল", "summary" to "সারসংক্ষেপ", "sun" to "সূর্য", "surface" to "পৃষ্ঠতল",
        "symbol" to "প্রতীক", "system" to "ব্যবস্থা", "table" to "সারণি", "take" to "নেওয়া",
        "teacher" to "শিক্ষক", "temperature" to "তাপমাত্রা", "term" to "পদ", "test" to "পরীক্ষা",
        "text" to "পাঠ্য", "than" to "চেয়ে", "the" to "", "theorem" to "উপপাদ্য",
        "theory" to "তত্ত্ব", "therefore" to "অতএব", "these" to "এগুলো", "they" to "তারা",
        "thing" to "জিনিস", "think" to "চিন্তা করা", "this" to "এটি", "those" to "ওগুলো",
        "three" to "তিন", "through" to "মাধ্যমে", "time" to "সময়", "to" to "প্রতি",
        "together" to "একসাথে", "total" to "মোট", "transfer" to "স্থানান্তর", "tree" to "গাছ",
        "triangle" to "ত্রিভুজ", "true" to "সত্য", "two" to "দুই", "type" to "প্রকার",
        "under" to "নিচে", "understand" to "বোঝা", "unit" to "একক", "universe" to "মহাবিশ্ব",
        "use" to "ব্যবহার করা", "useful" to "উপকারী", "value" to "মান", "variable" to "চলক",
        "vector" to "ভেক্টর", "velocity" to "বেগ", "very" to "খুব", "volume" to "আয়তন",
        "water" to "পানি", "wave" to "তরঙ্গ", "way" to "উপায়", "we" to "আমরা",
        "weak" to "দুর্বল", "weight" to "ওজন", "what" to "কী", "when" to "যখন",
        "where" to "যেখানে", "which" to "যা", "while" to "যখন", "white" to "সাদা",
        "whole" to "সমগ্র", "why" to "কেন", "width" to "প্রস্থ", "wind" to "বাতাস",
        "with" to "সাথে", "without" to "ছাড়া", "word" to "শব্দ", "work" to "কাজ",
        "world" to "বিশ্ব", "write" to "লেখা", "year" to "বছর", "you" to "আপনি",
        "zero" to "শূন্য"
    )

    private val BN_TO_EN_PHRASES = EN_TO_BN_PHRASES.map { (en, bn) -> bn to en }

    private val BN_TO_EN_WORDS: Map<String, String> = buildMap {
        EN_TO_BN_WORDS.forEach { (en, bn) ->
            if (bn.isNotBlank() && !containsKey(bn)) put(bn, en)
        }
        put("জল", "water")
        put("এবং", "and")
        put("অথবা", "or")
        put("কিন্তু", "but")
        put("যেমন", "for example")
        put("কারণ", "because")
        put("তাই", "so")
        put("হলো", "is")
        put("হয়", "is")
        put("আছে", "has")
        put("নেই", "no")
        put("একটি", "a")
        put("সমূহ", "all")
        put("মধ্যে", "in")
        put("থেকে", "from")
        put("জন্য", "for")
        put("উপর", "on")
        put("নিচে", "under")
        put("সাথে", "with")
        put("দ্বারা", "by")
        put("বলা", "called")
    }
}
