package com.overdub.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.overdub.app.Mode

@Composable
fun Toolbar(
    mode: Mode,
    positionMs: () -> Long,
    level: () -> Float,
    hasTracks: Boolean,
    btMode: Boolean,
    onPlay: () -> Unit,
    onStop: () -> Unit,
    onRecord: () -> Unit,
    onBtMode: (Boolean) -> Unit,
    onImport: () -> Unit,
    onShare: () -> Unit,
    onSettings: () -> Unit,
) {
    val idle = mode == Mode.Idle
    Column(Modifier.fillMaxWidth()) {
        // Light metal control bar: transport + LCD, as in Logic's control bar
        Row(
            Modifier.fillMaxWidth().background(Pal.ctrlBar).statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Transport(Kind.Stop, enabled = mode == Mode.Playing || mode == Mode.Recording, active = false, onStop)
            Transport(Kind.Play, enabled = idle && hasTracks, active = mode == Mode.Playing, onPlay)
            Transport(Kind.Rec, enabled = idle, active = mode == Mode.Recording, onRecord)
            Spacer(Modifier.width(6.dp))
            Lcd(mode, positionMs, btMode, Modifier.weight(1f))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF6E6E73)))
        // Dark sub-bar: switches, meter, tools
        Row(
            Modifier.fillMaxWidth().background(Pal.subBar).padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Toggle("BT", btMode, idle) { onBtMode(!btMode) }
            Meter(level, Modifier.weight(1f).height(10.dp))
            SmallTool(Icons.Default.Add, "Dosya ekle", idle, onImport)
            SmallTool(Icons.Default.IosShare, "Paylaş", idle && hasTracks, onShare)
            SmallTool(Icons.Default.Settings, "Ayarlar", idle, onSettings)
        }
    }
}

private enum class Kind { Stop, Play, Rec }

@Composable
private fun Transport(kind: Kind, enabled: Boolean, active: Boolean, onClick: () -> Unit) {
    val bg = when {
        active && kind == Kind.Play -> Pal.play
        active && kind == Kind.Rec -> Pal.rec
        else -> Color.Transparent
    }
    Box(
        Modifier.size(42.dp, 34.dp).clip(RoundedCornerShape(6.dp)).background(bg)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val dim = if (enabled || active) 1f else 0.45f
        Canvas(Modifier.size(16.dp)) {
            val w = size.width
            when (kind) {
                Kind.Stop -> drawRoundRect(Pal.ctrlIcon.copy(alpha = dim), Offset(w * 0.1f, w * 0.1f), Size(w * 0.8f, w * 0.8f), CornerRadius(2f))
                Kind.Play -> {
                    val p = Path().apply { moveTo(w * 0.15f, 0f); lineTo(w, w / 2); lineTo(w * 0.15f, w); close() }
                    drawPath(p, (if (active) Color.White else Pal.play).copy(alpha = dim))
                }
                Kind.Rec -> drawCircle((if (active) Color.White else Pal.rec).copy(alpha = dim), w * 0.45f)
            }
        }
    }
}

@Composable
private fun Lcd(mode: Mode, position: () -> Long, btMode: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(6.dp)
    Row(
        modifier.height(46.dp).clip(shape).background(Pal.lcdBg).border(1.dp, Color(0xFF5E5E63), shape)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LcdTime(position, Modifier.weight(1.6f))
        LcdDivider()
        LcdCell(if (btMode) "BT" else "KABLO", "ÇIKIŞ", Modifier.weight(1f))
        LcdDivider()
        val (status, color) = when (mode) {
            Mode.Recording -> "KAYIT" to Pal.rec
            Mode.Playing -> "ÇALIYOR" to Pal.play
            Mode.Calibrating -> "ÖLÇÜM" to Pal.accent
            Mode.Busy -> "…" to Pal.lcdText
            is Mode.Exporting -> "%${(mode.progress * 100).toInt()}" to Pal.accent
            Mode.Idle -> "HAZIR" to Pal.lcdText
        }
        LcdCell(status, "DURUM", Modifier.weight(1.2f), color)
    }
}

@Composable
private fun LcdTime(position: () -> Long, modifier: Modifier) {
    val ms = position()
    val s = ms / 1000
    val mm = "%02d".format(s / 60); val ss = "%02d".format(s % 60); val d = "${(ms % 1000) / 100}"
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            buildAnnotatedString {
                // Logic dims leading zeros of the LCD
                withStyle(SpanStyle(color = if (s < 60) Pal.lcdDim else Pal.lcdText)) { append(mm) }
                withStyle(SpanStyle(color = Pal.lcdText)) { append(" $ss") }
                withStyle(SpanStyle(color = Pal.lcdText, fontSize = 14.sp)) { append(".$d") }
            },
            fontFamily = FontFamily.Monospace, fontSize = 22.sp, fontWeight = FontWeight.Medium,
        )
        Row {
            Text("DK", color = Pal.text2, fontSize = 8.sp, modifier = Modifier.padding(end = 18.dp))
            Text("SN", color = Pal.text2, fontSize = 8.sp)
        }
    }
}

@Composable
private fun LcdCell(value: String, label: String, modifier: Modifier, color: Color = Pal.lcdText) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(label, color = Pal.text2, fontSize = 8.sp)
    }
}

@Composable
private fun LcdDivider() = Box(Modifier.padding(horizontal = 4.dp).width(1.dp).height(28.dp).background(Color(0xFF34383E)))

/** Green → yellow → red output meter, redrawn from [level] at draw time only. */
@Composable
private fun Meter(level: () -> Float, modifier: Modifier) {
    Canvas(modifier.clip(RoundedCornerShape(3.dp)).background(Color(0xFF151517))) {
        val l = level().coerceIn(0f, 1f)
        val brush = Brush.horizontalGradient(
            0f to Pal.meterGreen, 0.7f to Pal.meterGreen, 0.88f to Pal.accent, 1f to Pal.rec,
            startX = 0f, endX = size.width,
        )
        drawRect(brush, size = Size(size.width * l, size.height))
    }
}

@Composable
private fun Toggle(text: String, on: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(4.dp)
    Text(
        text,
        color = if (on) Color.White else Pal.text2,
        fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(shape)
            .background(if (on) Pal.regionColors[1] else Color(0xFF3A3A3E))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun SmallTool(icon: ImageVector, desc: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(34.dp).clip(RoundedCornerShape(6.dp)).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, desc, tint = if (enabled) Pal.text else Pal.text2.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
    }
}
