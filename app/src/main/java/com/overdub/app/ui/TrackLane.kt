package com.overdub.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.overdub.app.data.Track

val LANE_HEIGHT = 72.dp
val HEADER_WIDTH = 88.dp

@Composable
fun TrackLane(
    track: Track,
    peaks: FloatArray?,
    trackMs: Long,
    totalMs: Long,
    playheadMs: Long?,
    selected: Boolean,
    editable: Boolean,
    onSelect: () -> Unit,
    onMute: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().height(LANE_HEIGHT).clickable(onClick = onSelect)) {
        Column(
            Modifier.width(HEADER_WIDTH).fillMaxHeight()
                .background(if (selected) Color(0xFF47474C) else Pal.header)
                .padding(start = 8.dp, top = 6.dp, end = 2.dp),
        ) {
            Text(track.name, color = Pal.text, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(24.dp, 20.dp).clip(RoundedCornerShape(3.dp))
                        .background(if (track.muted) Pal.mute else Color(0xFF2C2C30))
                        .clickable(onClick = onMute),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("M", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        color = if (track.muted) Color.Black else Pal.text2)
                }
                Spacer(Modifier.weight(1f))
                Box {
                    IconButton(onClick = { menu = true }, enabled = editable, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.MoreVert, "Kanal menüsü", tint = Pal.text2)
                    }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem({ Text("Yeniden adlandır") }, { menu = false; onRename() })
                        DropdownMenuItem({ Text("Sil") }, { menu = false; onDelete() })
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        RegionCanvas(
            Modifier.weight(1f).fillMaxHeight(), peaks, trackMs, totalMs, playheadMs,
            if (selected) Pal.regionSel else Pal.region, track.muted,
        )
    }
    HorizontalDivider(color = Pal.divider, thickness = 1.dp)
}

@Composable
fun RecordingLane(recMs: Long, totalMs: Long) {
    Row(Modifier.fillMaxWidth().height(LANE_HEIGHT)) {
        Box(
            Modifier.width(HEADER_WIDTH).fillMaxHeight().background(Pal.header).padding(8.dp),
        ) { Text("● Kayıt", color = Pal.rec, fontSize = 12.sp, fontWeight = FontWeight.Medium) }
        RegionCanvas(Modifier.weight(1f).fillMaxHeight(), null, recMs, totalMs, recMs, Pal.rec, false)
    }
    HorizontalDivider(color = Pal.divider, thickness = 1.dp)
}

@Composable
private fun RegionCanvas(
    modifier: Modifier,
    peaks: FloatArray?,
    trackMs: Long,
    totalMs: Long,
    playheadMs: Long?,
    color: Color,
    muted: Boolean,
) {
    Canvas(modifier.background(Pal.lane)) {
        val w = size.width; val h = size.height
        val pad = 4.dp.toPx()
        val regionW = if (totalMs > 0) (trackMs.toFloat() / totalMs * w).coerceIn(2f, w) else 0f
        val alpha = if (muted) 0.35f else 1f
        if (regionW > 0f) {
            val top = pad; val rh = h - 2 * pad
            drawRoundRect(color.copy(alpha = 0.85f * alpha), Offset(0f, top), Size(regionW, rh), CornerRadius(4.dp.toPx()))
            drawRoundRect(Color(0x33000000), Offset(0f, top), Size(regionW, 12.dp.toPx()), CornerRadius(4.dp.toPx()))
            if (peaks != null && peaks.isNotEmpty()) {
                val waveTop = top + 12.dp.toPx()
                val mid = waveTop + (rh - 12.dp.toPx()) / 2
                val amp = (rh - 12.dp.toPx()) / 2 * 0.92f
                val step = 1.5.dp.toPx()
                var x = 1f
                while (x < regionW - 1f) {
                    val i = ((x / regionW) * peaks.size).toInt().coerceIn(0, peaks.size - 1)
                    val a = maxOf(peaks[i] * amp, 0.5f)
                    drawLine(Pal.wave.copy(alpha = 0.9f * alpha), Offset(x, mid - a), Offset(x, mid + a), strokeWidth = 1.dp.toPx())
                    x += step
                }
            }
        }
        if (playheadMs != null && totalMs > 0) {
            val px = (playheadMs.toFloat() / totalMs * w).coerceIn(0f, w)
            drawLine(Color.White, Offset(px, 0f), Offset(px, h), strokeWidth = 1.5.dp.toPx())
        }
    }
}
