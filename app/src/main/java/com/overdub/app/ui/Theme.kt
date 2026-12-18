package com.overdub.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object Pal {
    val bg = Color(0xFF1E1E20)
    val lane = Color(0xFF2A2A2D)
    val header = Color(0xFF3A3A3E)
    val barTop = Color(0xFF5A5A60)
    val barBottom = Color(0xFF3C3C41)
    val lcdBg = Color(0xFF101418)
    val lcdText = Color(0xFFD8E6F0)
    val region = Color(0xFF3F7FD9)
    val regionSel = Color(0xFF5C9BF0)
    val wave = Color(0xFFCFE2FF)
    val rec = Color(0xFFD9463F)
    val mute = Color(0xFFE8C547)
    val text = Color(0xFFE6E6E6)
    val text2 = Color(0xFF9A9AA0)
    val divider = Color(0xFF151517)
    val metal = Brush.verticalGradient(listOf(barTop, barBottom))
    val knobBody = Brush.verticalGradient(listOf(Color(0xFF6A6A70), Color(0xFF2E2E33)))
}

@Composable
fun OverdubTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Pal.region,
            onPrimary = Color.White,
            secondary = Pal.regionSel,
            background = Pal.bg,
            surface = Pal.lane,
            surfaceVariant = Pal.header,
            onBackground = Pal.text,
            onSurface = Pal.text,
            onSurfaceVariant = Pal.text2,
            error = Pal.rec,
        ),
        content = content,
    )
}
