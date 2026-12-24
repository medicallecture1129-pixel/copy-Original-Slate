package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalSlateTheme

/**
 * পুরো app-এর একটাই button ধাঁচ (MedAtlas নিয়ম):
 * - সব button/chip-এর কোণ 16dp, pill নয়।
 * - Primary / selected = theme-এর গাঢ় gradient (g1 → g2), সাদা bold লেখা।
 * - Secondary = surface + 1dp border + স্পষ্ট লেখা। Text button = গাঢ় accent bold।
 * - Touch target: primary/secondary কমপক্ষে 48dp উঁচু, text/chip 44/40dp, icon 40dp।
 * Material Button-এর default pill আকৃতি আর solid রঙ যাতে কোথাও না থাকে,
 * সব screen/dialog/panel এই composable-গুলোই ব্যবহার করে।
 */
val SlateButtonShape = RoundedCornerShape(16.dp)

@Composable
fun SlatePrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @Suppress("UNUSED_PARAMETER") shape: Shape = SlateButtonShape,
    colors: ButtonColors? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    border: BorderStroke? = null,
    content: @Composable RowScope.() -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    // Banner-এর উপর সাদা button-এর মতো হালকা container caller দিলে সেটাই থাকে;
    // বাকি সব ক্ষেত্রে theme gradient-ই primary fill।
    val lightContainer = colors?.containerColor?.takeIf { it.luminance() > 0.80f }
    val contentColor = when {
        !enabled -> slateTheme.muted
        lightContainer != null -> colors?.contentColor ?: slateTheme.accentEnd
        else -> Color.White
    }
    val bgModifier = when {
        !enabled -> Modifier.background(slateTheme.surface2, SlateButtonShape)
        lightContainer != null -> Modifier.background(lightContainer, SlateButtonShape)
        else -> Modifier.background(slateTheme.accentGradient(), SlateButtonShape)
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = SlateButtonShape,
        color = Color.Transparent,
        contentColor = contentColor,
        border = border,
        shadowElevation = 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(SlateButtonShape)
            .then(bgModifier)
            .semantics { role = Role.Button }
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                ProvideTextStyle(
                    MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                ) { content() }
            }
        }
    }
}

@Composable
fun SlateTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @Suppress("UNUSED_PARAMETER") shape: Shape = SlateButtonShape,
    colors: ButtonColors? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    border: BorderStroke? = null,
    content: @Composable RowScope.() -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    // Danger (error) / muted-এর মতো caller-এর স্পষ্ট রঙ থাকলে সেটাই, নাহলে গাঢ় accent।
    val contentColor = when {
        !enabled -> slateTheme.muted.copy(alpha = 0.55f)
        colors != null -> colors.contentColor
        else -> slateTheme.accent
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = SlateButtonShape,
        color = Color.Transparent,
        contentColor = contentColor,
        border = border,
        shadowElevation = 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .semantics { role = Role.Button }
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 44.dp)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                ProvideTextStyle(
                    MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                ) { content() }
            }
        }
    }
}

@Composable
fun SlateOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @Suppress("UNUSED_PARAMETER") shape: Shape = SlateButtonShape,
    colors: ButtonColors? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    border: BorderStroke? = null,
    content: @Composable RowScope.() -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    val contentColor = when {
        !enabled -> slateTheme.muted.copy(alpha = 0.55f)
        colors != null -> colors.contentColor
        else -> slateTheme.text
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = SlateButtonShape,
        color = slateTheme.surface,
        contentColor = contentColor,
        border = border ?: BorderStroke(1.dp, slateTheme.border),
        shadowElevation = 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .semantics { role = Role.Button }
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                ProvideTextStyle(
                    MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                ) { content() }
            }
        }
    }
}

@Composable
fun SlateIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = SlateButtonShape,
        color = Color.Transparent,
        contentColor = slateTheme.text,
        shadowElevation = 0.dp,
        modifier = modifier
            .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
            .semantics { role = Role.Button }
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
                .alpha(if (enabled) 1f else 0.38f),
            contentAlignment = Alignment.Center
        ) { content() }
    }
}

@Composable
fun SlateFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") shape: Shape = SlateButtonShape,
    @Suppress("UNUSED_PARAMETER") colors: Any? = null,
    border: BorderStroke? = null
) {
    val slateTheme = LocalSlateTheme.current
    val contentColor = when {
        !enabled -> slateTheme.muted.copy(alpha = 0.55f)
        selected -> Color.White
        else -> slateTheme.text
    }
    val bgModifier = when {
        selected && enabled -> Modifier.background(slateTheme.accentGradient(), SlateButtonShape)
        else -> Modifier.background(slateTheme.surface2, SlateButtonShape)
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = SlateButtonShape,
        color = Color.Transparent,
        contentColor = contentColor,
        border = border ?: BorderStroke(
            1.dp,
            if (selected) Color.White.copy(alpha = 0.18f) else slateTheme.border
        ),
        shadowElevation = 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(SlateButtonShape)
            .then(bgModifier)
            .semantics {
                role = Role.Button
                this.selected = selected
            }
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 40.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                if (leadingIcon != null) {
                    leadingIcon()
                    Box(Modifier.padding(horizontal = 3.dp))
                }
                ProvideTextStyle(
                    MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                ) { label() }
                if (trailingIcon != null) {
                    Box(Modifier.padding(horizontal = 3.dp))
                    trailingIcon()
                }
            }
        }
    }
}

@Composable
fun SlateMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val slateTheme = LocalSlateTheme.current
    val contentColor = if (enabled) slateTheme.text else slateTheme.muted.copy(alpha = 0.55f)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = SlateButtonShape,
        color = Color.Transparent,
        contentColor = contentColor,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .semantics { role = Role.Button }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                if (leadingIcon != null) leadingIcon()
                Box(Modifier.weight(1f)) {
                    ProvideTextStyle(
                        MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                    ) { text() }
                }
                if (trailingIcon != null) trailingIcon()
            }
        }
    }
}

/**
 * Panel-এর tool tile (Pen / Highlighter / Insert ধাঁচ): icon বড় ও স্পষ্ট,
 * label 12sp, selected = theme gradient + সাদা bold। Grid-এ weight দিয়ে
 * বসালে সব tile সমান মাপের হয় — Note 3 ধাঁচের গোছানো panel।
 */
@Composable
fun SlateToolTile(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    val slateTheme = LocalSlateTheme.current
    val contentColor = if (selected) Color.White else slateTheme.text
    val bgModifier = if (selected) {
        Modifier.background(slateTheme.accentGradient(), SlateButtonShape)
    } else {
        Modifier.background(slateTheme.surface2, SlateButtonShape)
    }
    Surface(
        onClick = onClick,
        shape = SlateButtonShape,
        color = Color.Transparent,
        contentColor = contentColor,
        border = BorderStroke(
            1.dp,
            if (selected) Color.White.copy(alpha = 0.18f) else slateTheme.border
        ),
        shadowElevation = 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 68.dp)
            .clip(SlateButtonShape)
            .then(bgModifier)
            .semantics {
                role = Role.Button
                this.selected = selected
            }
    ) {
        Column(
            modifier = Modifier
                .defaultMinSize(minHeight = 68.dp)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) { icon() }
            Text(
                text = label,
                color = contentColor,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
