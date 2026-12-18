package com.overdub.app.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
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
    // Light control bar on top (Logic-like), refined: no gradient, no border
    val bar = Color(0xFFAEACAF)
    val barPill = Color(0xFF9FA19E)
    val barText = Color(0xFF1E1E21)
    val barText2 = Color(0xFF4B4B51)
    val barShadow = Color(0x66000000)

    // LCD
    val lcd = Color(0xFF17191D)
    val lcdText = Color(0xFFE2E9F0)
    val lcdDim = Color(0xFF59606A)

    // Dark work area
    val bg = Color(0xFF1C1C1E)
    val lane = Color(0xFF28282B)
    val ruler = Color(0xFF303034)
    val surface = Color(0xFF39393D)    // track headers, sections
    val headerSel = Color(0xFF515157)  // selected header
    val raised = Color(0xFF242426)     // editor sheet, menus, dialogs
    val editorBox = Color(0xFF1A1A1C)  // knob groups inside the editor
    val control = Color(0xFF4A4A50)    // buttons, tracks of sliders and knobs
    val hairline = Color(0x14FFFFFF)
    val grid = Color(0x12FFFFFF)

    // Text
    val text = Color(0xFFEDEDEF)
    val text2 = Color(0xFFA2A2A8)
    val text3 = Color(0xFF75757C)

    // Function colours
    val accent = Color(0xFFF4C543)    // Logic-style yellow: values, focus
    val play = Color(0xFF34C25C)
    val rec = Color(0xFFEC4B40)
    val mute = Color(0xFF4BA3EF)
    val solo = Color(0xFFF4C543)
    val onLight = Color(0xFF141316)

    // Region colours: Logic's cool family, a touch softer
    val trackColors = listOf(
        Color(0xFF34C3CB), Color(0xFF3B95E2), Color(0xFF4A67DF),
        Color(0xFF7352D9), Color(0xFF3DB57A), Color(0xFFE0923C),
    )
    fun track(index: Int) = trackColors[index % trackColors.size]

    val knobBody = Brush.verticalGradient(listOf(Color(0xFF5C5C62), Color(0xFF2C2C30)))
}

object Radius {
    val small = RoundedCornerShape(8.dp)    // chips, M/S
    val region = RoundedCornerShape(6.dp)  // timeline regions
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
            secondary = Pal.mute,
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
