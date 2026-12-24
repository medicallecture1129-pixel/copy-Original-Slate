package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

import com.example.data.preferences.SlateUiFont

// Bundled font ফাইলগুলো যাচাই করে দেখা গেছে: প্রতিটাই শুধু Regular (400)
// weight-এর Latin subset — বাংলা glyph-ই নেই, Bold/Medium ফাইল নেই।
// আগে একই Regular ফাইল Normal/Medium/SemiBold/Bold — চার weight-এই
// register করা ছিল, তাই Bold চাইলেও আসল Bold আসত না, পাতলা Regular-ই
// দেখাত; এটাই "সব লেখা ঝাপসা/হালকা" লাগার প্রধান কারণ।
// এখন শুধু আসল weight (Normal) register করা: Bold চাইলে Android
// synthetic embolden করবে, অন্তত মোটা দেখাবে। এগুলো শুধু note-এর
// ভেতরে user-এর বেছে নেওয়া text font হিসেবে থাকে, UI font নয়।
val NotoSansBengaliFamily = FontFamily(
    Font(R.font.noto_sans_bengali, FontWeight.Normal)
)

val HindSiliguriFamily = FontFamily(
    Font(R.font.hind_siliguri, FontWeight.Normal)
)

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal)
)

// UI font: system sans (Roboto/OEM sans) — আসল Medium/Bold weight আছে,
// আর বাংলা glyph system fallback (Noto Sans Bengali) থেকে আসল weight-এই
// আসে। Bundled Latin-subset দিয়ে UI চালালে বাংলা fallback আর Latin
// Regular মিশে ওজনহীন/ঝাপসা দেখাত।
val NotePdfDisplayFamily = FontFamily.SansSerif
val NotePdfBodyFamily = FontFamily.SansSerif

fun SlateUiFont.toFontFamily(): FontFamily = FontFamily.SansSerif

fun buildNotePdfTypography(
    fontScale: Float = 1.0f,
    headingMono: Boolean = false,
    uiFont: SlateUiFont = SlateUiFont.SYSTEM_BENGALI
): Typography {
    // fontScale setting যেন লেখা অতিরিক্ত ছোট করে না ফেলে: নিচের সীমা 0.92।
    // (আগে 0.85 পর্যন্ত নামত — 11sp label তখন ~9.4sp হয়ে পড়াই যেত না।)
    val scale = fontScale.coerceIn(0.92f, 1.35f)
    fun s(base: Float) = (base * scale).sp
    val bodyFamily = uiFont.toFontFamily()
    val displayFamily = bodyFamily
    // ছোট style-গুলো (labelSmall সবচেয়ে বেশি ব্যবহৃত) বড় + এক ধাপ মোটা:
    // 11sp Regular → 12sp SemiBold, body ছোটগুলো Medium। বড় heading
    // আগের আকারেই আছে যাতে layout না ভাঙে।
    return Typography(
        displayLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(34f),
            lineHeight = s(42f)
        ),
        displayMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(30f),
            lineHeight = s(38f)
        ),
        displaySmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(26f),
            lineHeight = s(34f)
        ),
        headlineLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(28f),
            lineHeight = s(36f)
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(23f),
            lineHeight = s(30f)
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(20f),
            lineHeight = s(27f)
        ),
        titleLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(20f),
            lineHeight = s(26f)
        ),
        titleMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(16f),
            lineHeight = s(22f)
        ),
        titleSmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(14.5f),
            lineHeight = s(20f)
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = s(15.5f),
            lineHeight = s(22f)
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = s(14.5f),
            lineHeight = s(21f)
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = s(13f),
            lineHeight = s(18f)
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(13.5f),
            lineHeight = s(18f)
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(12.5f),
            lineHeight = s(17f)
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(12f),
            lineHeight = s(16f)
            // letterSpacing সরানো: বাংলায় letterSpacing যুক্তাক্ষর/মাত্রা
            // ভেঙে দেয়, লেখা আরও অস্পষ্ট লাগে।
        )
    )
}
