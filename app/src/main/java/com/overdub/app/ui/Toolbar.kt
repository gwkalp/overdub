package com.overdub.app.ui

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.overdub.app.Mode

@Composable
fun Toolbar(
    mode: Mode,
    positionMs: () -> Long,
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
    Column(Modifier.fillMaxWidth().background(Pal.metal).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TransportButton(Icons.Default.Stop, "Dur", mode == Mode.Playing || mode == Mode.Recording, false, Pal.text, onStop)
            TransportButton(Icons.Default.PlayArrow, "Çal", idle && hasTracks, mode == Mode.Playing, Color(0xFF6FD36F), onPlay)
            TransportButton(Icons.Default.FiberManualRecord, "Kaydet", idle, mode == Mode.Recording, Pal.rec, onRecord)
            Spacer(Modifier.width(4.dp))
            Lcd(mode, positionMs, Modifier.weight(1f))
        }
        Row(
            Modifier.fillMaxWidth().background(Color(0x33000000)).padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Pill("BT kulaklık", btMode, idle) { onBtMode(!btMode) }
            Spacer(Modifier.weight(1f))
            SmallTool(Icons.Default.Add, "Dosya ekle", idle, onImport)
            SmallTool(Icons.Default.IosShare, "Paylaş", idle && hasTracks, onShare)
            SmallTool(Icons.Default.Settings, "Ayarlar", idle, onSettings)
        }
    }
}

@Composable
private fun TransportButton(icon: ImageVector, desc: String, enabled: Boolean, active: Boolean, tint: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        Modifier.size(44.dp, 38.dp).clip(shape)
            .background(
                if (active) Brush.verticalGradient(listOf(Color(0xFF2B2B2F), Color(0xFF3A3A3F)))
                else Brush.verticalGradient(listOf(Color(0xFF77777D), Color(0xFF4A4A50)))
            )
            .border(1.dp, Color(0x99000000), shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, desc, tint = if (enabled || active) tint else tint.copy(alpha = 0.35f))
    }
}

@Composable
private fun Lcd(mode: Mode, position: () -> Long, modifier: Modifier) {
    val positionMs = position()
    val shape = RoundedCornerShape(5.dp)
    val s = positionMs / 1000
    val time = "%02d:%02d.%d".format(s / 60, s % 60, (positionMs % 1000) / 100)
    val status = when (mode) {
        Mode.Recording -> "● KAYIT"
        Mode.Playing -> "▶ ÇALIYOR"
        Mode.Calibrating -> "KALİBRASYON"
        Mode.Busy -> "İŞLENİYOR…"
        is Mode.Exporting -> "DIŞA AKTARIM %${(mode.progress * 100).toInt()}"
        Mode.Idle -> "HAZIR"
    }
    Column(
        modifier.height(44.dp).clip(shape).background(Pal.lcdBg).border(1.dp, Color(0xFF000000), shape)
            .padding(horizontal = 10.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(time, color = Pal.lcdText, fontFamily = FontFamily.Monospace, fontSize = 22.sp, fontWeight = FontWeight.Medium)
        Text(status, color = if (mode == Mode.Recording) Pal.rec else Pal.text2, fontSize = 9.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun Pill(text: String, on: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Text(
        text,
        color = if (on) Color.White else Pal.text2,
        fontSize = 12.sp,
        modifier = Modifier.clip(shape)
            .background(if (on) Pal.region else Color(0xFF2E2E33))
            .border(1.dp, Color(0x66000000), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp),
    )
}

@Composable
private fun SmallTool(icon: ImageVector, desc: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp).clip(RoundedCornerShape(6.dp)).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, desc, tint = if (enabled) Pal.text else Pal.text2.copy(alpha = 0.4f))
    }
}
