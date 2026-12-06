package com.foursets.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.foursets.app.R

enum class AppAppearance { System, Light, Dark;
    companion object {
        /** First launch starts in light; a saved choice (including "device") always wins. */
        fun from(value: String?): AppAppearance = entries.firstOrNull { it.name == value } ?: Light
    }
}

/** Adaptive brand tokens shared with iOS: lime on near-black, black on white. */
@Immutable
data class BrandColors(
    val background: Color,
    val ink: Color,
    val secondary: Color,
    val onInk: Color,
    val inactive: Color,
    val surface: Color,
    val dark: Boolean,
) {
    companion object {
        val Dark = BrandColors(
            background = Color(0xFF050505), ink = Color(0xFFE8FF6B), secondary = Color(0xFF929F44),
            onInk = Color(0xFF050505), inactive = Color(0xFF424242), surface = Color(0xFF191B14), dark = true,
        )
        val Light = BrandColors(
            background = Color.White, ink = Color.Black, secondary = Color(0xFF606060),
            onInk = Color.White, inactive = Color(0xFFCBCBCB), surface = Color(0xFFF5F5F5), dark = false,
        )
    }
}

val LocalBrand = staticCompositionLocalOf { BrandColors.Dark }

object Brand {
    val colors: BrandColors @Composable get() = LocalBrand.current
    val background @Composable get() = LocalBrand.current.background
    val ink @Composable get() = LocalBrand.current.ink
    val secondary @Composable get() = LocalBrand.current.secondary
    val onInk @Composable get() = LocalBrand.current.onInk
    val surface @Composable get() = LocalBrand.current.surface
    val inactive @Composable get() = LocalBrand.current.inactive

    private fun archivo(weight: Int, italic: Boolean) = Font(
        if (italic) R.font.archivo_italic else R.font.archivo,
        weight = FontWeight(weight),
        style = if (italic) FontStyle.Italic else FontStyle.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
    )

    val Archivo = FontFamily(
        archivo(400, false), archivo(500, false), archivo(600, false), archivo(700, false), archivo(900, false),
        archivo(400, true), archivo(900, true),
    )

    fun headline(size: TextUnit, italic: Boolean = false, tracking: TextUnit = (-1.2).sp) = TextStyle(
        fontFamily = Archivo,
        fontWeight = FontWeight.Black,
        fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
        fontSize = size,
        lineHeight = size * 0.98f,
        letterSpacing = tracking,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
    )

    fun body(size: TextUnit = 15.sp) = TextStyle(fontFamily = Archivo, fontSize = size, lineHeight = size * 1.4f)

    val eyebrow = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 10.sp, letterSpacing = 2.sp)
}

/**
 * Colours cross-fade when the appearance changes, so switching theme reads as one
 * continuous motion rather than a flash. Material components inherit the palette.
 */
@Composable
fun FourSetsTheme(dark: Boolean, content: @Composable () -> Unit) {
    val target = if (dark) BrandColors.Dark else BrandColors.Light
    val spec = tween<Color>(durationMillis = 420, easing = Motion.Standard)
    val background by animateColorAsState(target.background, spec, label = "background")
    val ink by animateColorAsState(target.ink, spec, label = "ink")
    val secondary by animateColorAsState(target.secondary, spec, label = "secondary")
    val onInk by animateColorAsState(target.onInk, spec, label = "onInk")
    val inactive by animateColorAsState(target.inactive, spec, label = "inactive")
    val surface by animateColorAsState(target.surface, spec, label = "surface")
    val colors = BrandColors(background, ink, secondary, onInk, inactive, surface, dark)

    val scheme = if (dark) darkColorScheme(
        primary = target.ink, onPrimary = target.onInk, secondary = target.secondary,
        background = target.background, onBackground = target.ink, surface = target.background,
        onSurface = target.ink, surfaceVariant = target.surface, onSurfaceVariant = target.secondary,
        surfaceContainer = target.surface, surfaceContainerHigh = target.surface, surfaceContainerLow = target.background,
        surfaceContainerHighest = Color(0xFF22251B), outline = target.ink.copy(alpha = 0.3f),
        outlineVariant = target.ink.copy(alpha = 0.12f), primaryContainer = target.surface, onPrimaryContainer = target.ink,
        secondaryContainer = Color(0xFF2A2F1C), onSecondaryContainer = target.ink, error = Color(0xFFFF6B5E),
    ) else lightColorScheme(
        primary = target.ink, onPrimary = target.onInk, secondary = target.secondary,
        background = target.background, onBackground = target.ink, surface = target.background,
        onSurface = target.ink, surfaceVariant = target.surface, onSurfaceVariant = target.secondary,
        surfaceContainer = target.surface, surfaceContainerHigh = Color.White, surfaceContainerLow = target.background,
        surfaceContainerHighest = Color(0xFFEEEEEE), outline = Color(0xFF808080),
        outlineVariant = Color(0xFFE0E0E0), primaryContainer = target.surface, onPrimaryContainer = target.ink,
        secondaryContainer = Color(0xFFE8E8E8), onSecondaryContainer = target.ink, error = Color(0xFFC62828),
    )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalBrand provides colors, content = content)
    }
}
