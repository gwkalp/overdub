package com.overdub.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

object Pal {
    // Control bar (light metal) and its dark sub-bar
    // Two greys, as in Logic: the bar itself, and the darker pill the transport buttons sit on
    val ctrlTop = Color(0xFFAEAEB2)
    val ctrlBottom = Color(0xFFA4A4A8)
    val ctrlPill = Color(0xFF959599)
    val ctrlPillEdge = Color(0xFF88888C)
    val ctrlIcon = Color(0xFF3A3A3E)
    val subBar = Color(0xFF2C2C2F)
    // Main area
    val bg = Color(0xFF1E1E20)
    val lane = Color(0xFF29292C)
    val grid = Color(0xFF333337)
    val ruler = Color(0xFF2F2F33)
    val header = Color(0xFF3E3E42)
    val headerSel = Color(0xFF57575C)
    val divider = Color(0xFF161618)
    // LCD
    val lcdBg = Color(0xFF16181C)
    val lcdText = Color(0xFFDDE6EE)
    val lcdDim = Color(0xFF4A5058)
    // Accents
    val play = Color(0xFF2DBE4E)
    val rec = Color(0xFFE5413B)
    val mute = Color(0xFF4EA3F0)   // Logic: active M is blue
    val solo = Color(0xFFF2C230)   // active S is yellow
    val accent = Color(0xFFF2C230) // editor yellow
    val meterGreen = Color(0xFF3FD15A)
    val text = Color(0xFFE6E6E6)
    val text2 = Color(0xFF9A9AA0)
    // Bottom editor
    val editor = Color(0xFF232325)
    val editorBox = Color(0xFF1A1A1C)

    // Region colours cycle per track like Logic's track colours (cyan → blue → indigo → violet)
    val regionColors = listOf(
        Color(0xFF2FC7CF), Color(0xFF3196E6), Color(0xFF3F62E4), Color(0xFF6A47DD),
    )
    fun region(index: Int) = regionColors[index % regionColors.size]
    fun regionTitle(c: Color) = lerp(c, Color.White, 0.45f)

    val ctrlBar = Brush.verticalGradient(listOf(ctrlTop, ctrlBottom))
    val knobBody = Brush.verticalGradient(listOf(Color(0xFF55555B), Color(0xFF2A2A2E)))
}

@Composable
fun OverdubTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Pal.regionColors[1],
            onPrimary = Color.White,
            secondary = Pal.accent,
            background = Pal.bg,
            surface = Pal.header,
            surfaceVariant = Pal.header,
            onBackground = Pal.text,
            onSurface = Pal.text,
            onSurfaceVariant = Pal.text2,
            error = Pal.rec,
        ),
        content = content,
    )
}
