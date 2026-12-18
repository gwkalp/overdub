package com.overdub.app.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Overdub design tokens. Warm graphite surfaces separated by small tonal steps,
 * one cool accent, a controlled coral for recording, and amber only for solo.
 */
object Pal {
    // Surfaces, darkest to lightest
    val bg = Color(0xFF111012)        // app background, timeline gaps
    val lane = Color(0xFF17161A)      // timeline lanes
    val surface = Color(0xFF1C1B1F)   // top area, track headers
    val raised = Color(0xFF242327)    // selected header, editor, menus
    val control = Color(0xFF2E2D32)   // buttons, knob bodies
    val hairline = Color(0x0FFFFFFF)  // 6 % white: the only "line" colour
    val grid = Color(0x09FFFFFF)

    // Text
    val text = Color(0xFFF2F1F4)
    val text2 = Color(0xFFA3A1A8)
    val text3 = Color(0xFF68666D)

    // Accents
    val accent = Color(0xFF6CCBE4)    // cool cyan: playback, knobs, focus
    val rec = Color(0xFFFF6157)       // coral: record only
    val solo = Color(0xFFF0B755)      // amber: solo only
    val onLight = Color(0xFF141316)

    // Calm per-track hues, used for waveforms, never as large solid blocks
    val trackColors = listOf(
        Color(0xFF6CC0CE), Color(0xFF85A6E6), Color(0xFFA592E3),
        Color(0xFFD893B6), Color(0xFF8CC6A0), Color(0xFFDDB57F),
    )
    fun track(index: Int) = trackColors[index % trackColors.size]
}

object Radius {
    val small = RoundedCornerShape(8.dp)    // chips, M/S
    val region = RoundedCornerShape(10.dp)  // timeline regions
    val group = RoundedCornerShape(16.dp)   // control groups, settings sections
    val sheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val dialog = RoundedCornerShape(22.dp)
}

object Type {
    private const val TNUM = "tnum"
    val title = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp, color = Pal.text)
    val time = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Light, letterSpacing = (-0.6).sp, fontFeatureSettings = TNUM, color = Pal.text)
    val trackName = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.1).sp, color = Pal.text)
    val body = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, color = Pal.text2)
    val caption = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Pal.text2)
    val label = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp, color = Pal.text3)
    val value = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = TNUM, color = Pal.text)
    val tick = TextStyle(fontSize = 10.sp, fontFeatureSettings = TNUM, color = Pal.text3)
}

/** One easing for everything; short for state changes, longer for panels. */
object Motion {
    val easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    const val SHORT = 180
    const val PANEL = 300
    fun <T> quick(): TweenSpec<T> = tween(SHORT, easing = easing)
    fun <T> panel(): TweenSpec<T> = tween(PANEL, easing = easing)
}

@Composable
fun OverdubTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Pal.accent,
            onPrimary = Pal.onLight,
            secondary = Pal.accent,
            background = Pal.bg,
            surface = Pal.raised,
            surfaceVariant = Pal.control,
            surfaceContainer = Pal.raised,
            surfaceContainerHigh = Pal.raised,
            onBackground = Pal.text,
            onSurface = Pal.text,
            onSurfaceVariant = Pal.text2,
            outline = Pal.text3,
            outlineVariant = Pal.hairline,
            error = Pal.rec,
        ),
        content = content,
    )
}
