package com.overdub.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.overdub.app.data.Track

val LANE_HEIGHT = 84.dp
val HEADER_WIDTH = 156.dp

/** Grid spacing for a timeline of [totalMs]: about 4–8 major ticks on a phone. */
fun tickStepMs(totalMs: Long): Long =
    listOf(1_000L, 2_000L, 5_000L, 10_000L, 15_000L, 30_000L, 60_000L, 120_000L)
        .firstOrNull { totalMs / it <= 7 } ?: 300_000L

private fun DrawScope.grid(totalMs: Long) {
    if (totalMs <= 0) return
    val step = tickStepMs(totalMs)
    var t = step
    while (t < totalMs) {
        val x = t.toFloat() / totalMs * size.width
        drawLine(Pal.grid, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        t += step
    }
}

private fun DrawScope.playheadLine(ms: Long, totalMs: Long) {
    val px = (ms.toFloat() / totalMs * size.width).coerceIn(0f, size.width)
    drawLine(Color(0xFFE8E8E8), Offset(px, 0f), Offset(px, size.height), strokeWidth = 1.dp.toPx())
}

/** Time ruler above the lanes, Logic style; the playhead triangle is drawn from [playhead] at draw time. */
@Composable
fun Ruler(totalMs: Long, playhead: (() -> Long)?) {
    Row(Modifier.fillMaxWidth().height(24.dp)) {
        Box(Modifier.width(HEADER_WIDTH).fillMaxHeight().background(Pal.subBar))
        Box(Modifier.weight(1f).fillMaxHeight().background(Pal.ruler)) {
            val step = tickStepMs(totalMs)
            Canvas(Modifier.fillMaxSize()) {
                val minor = step / 4
                var t = 0L
                while (t <= totalMs) {
                    val x = t.toFloat() / totalMs * size.width
                    val major = t % step == 0L
                    drawLine(Pal.text2, Offset(x, if (major) 0f else size.height * 0.65f), Offset(x, size.height), strokeWidth = 1f)
                    t += minor
                }
                drawLine(Pal.divider, Offset(0f, size.height), Offset(size.width, size.height))
                if (playhead != null) {
                    val px = (playhead().toFloat() / totalMs * size.width).coerceIn(0f, size.width)
                    val h = 9.dp.toPx()
                    val p = Path().apply { moveTo(px - h * 0.6f, size.height - h); lineTo(px + h * 0.6f, size.height - h); lineTo(px, size.height); close() }
                    drawPath(p, Color(0xFFE8E8E8))
                }
            }
            // Labels: one Text per major tick, positioned by fraction
            BoxWithConstraints(Modifier.fillMaxSize()) {
                var t = 0L
                while (t < totalMs) {
                    val x = maxWidth * (t.toFloat() / totalMs)
                    val s = t / 1000
                    Text(
                        if (s < 60) "$s" else "%d:%02d".format(s / 60, s % 60),
                        color = Pal.text, fontSize = 10.sp,
                        modifier = Modifier.offset(x = x + 3.dp, y = 1.dp),
                    )
                    t += step
                }
            }
        }
    }
}

@Composable
fun TrackLane(
    index: Int,
    track: Track,
    peaks: FloatArray?,
    trackMs: Long,
    totalMs: Long,
    playhead: (() -> Long)?,
    selected: Boolean,
    editable: Boolean,
    onSelect: () -> Unit,
    onMute: () -> Unit,
    onSolo: () -> Unit,
    onVolume: (Float) -> Unit,
    onPan: (Float) -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val color = Pal.region(index)
    Row(
        Modifier.fillMaxWidth().height(LANE_HEIGHT)
            .pointerInput(Unit) { detectTapGestures(onTap = { onSelect() }, onLongPress = { if (editable) menu = true }) },
    ) {
        // Track header
        Row(
            Modifier.width(HEADER_WIDTH).fillMaxHeight()
                .background(if (selected) Pal.headerSel else Pal.header),
        ) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(color))
            Text(
                "${index + 1}", color = Pal.text2, fontSize = 11.sp,
                modifier = Modifier.width(20.dp).align(Alignment.CenterVertically).padding(start = 6.dp),
            )
            Column(Modifier.weight(1f).padding(top = 7.dp, end = 6.dp, bottom = 7.dp)) {
                Box {
                    Text(
                        track.name, color = Pal.text, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable(enabled = editable) { menu = true },
                    )
                    DropdownMenu(menu, { menu = false }, containerColor = Pal.header) {
                        DropdownMenuItem({ Text("Yeniden adlandır") }, { menu = false; onRename() })
                        DropdownMenuItem({ Text("Sil", color = Pal.rec) }, { menu = false; onDelete() })
                    }
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HeaderButton("M", track.muted, Pal.mute, onMute)
                    Spacer(Modifier.width(4.dp))
                    HeaderButton("S", track.solo, Pal.solo, onSolo)
                    Spacer(Modifier.weight(1f))
                    Knob("Pan", track.pan, -1f..1f, 0f, { "" }, onPan, size = 24.dp, showText = false, accent = Pal.text)
                }
                Spacer(Modifier.height(6.dp))
                VolumeSlider(track.volume, onVolume, Modifier.fillMaxWidth().height(14.dp))
            }
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(Pal.divider))
        // Lane with region
        Box(Modifier.weight(1f).fillMaxHeight().background(Pal.lane).drawWithCache {
            onDrawBehind { grid(totalMs) }
        }) {
            if (totalMs > 0 && trackMs > 0) {
                Region(
                    track.name, peaks, color, selected, track.muted,
                    Modifier.fillMaxWidth((trackMs.toFloat() / totalMs).coerceIn(0.01f, 1f))
                        .fillMaxHeight().padding(vertical = 3.dp),
                )
            }
            if (playhead != null && totalMs > 0) {
                Canvas(Modifier.fillMaxSize()) { playheadLine(playhead(), totalMs) }
            }
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Pal.divider))
}

@Composable
private fun Region(name: String, peaks: FloatArray?, base: Color, selected: Boolean, muted: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(3.dp)
    val alpha = if (muted) 0.4f else 1f
    val body = if (selected) androidx.compose.ui.graphics.lerp(base, Color.White, 0.15f) else base
    Column(modifier.clip(shape).background(body.copy(alpha = alpha))) {
        Text(
            name, color = Color(0xFF10141A).copy(alpha = 0.9f * alpha), fontSize = 10.sp, maxLines = 1,
            overflow = TextOverflow.Clip,
            modifier = Modifier.fillMaxWidth().background(Pal.regionTitle(body).copy(alpha = alpha))
                .padding(horizontal = 4.dp, vertical = 1.dp),
        )
        Spacer(
            Modifier.fillMaxSize().drawWithCache {
                val w = size.width; val h = size.height
                val wave = Path()
                if (peaks != null && peaks.isNotEmpty()) {
                    val mid = h / 2; val amp = h / 2 * 0.9f
                    val step = 1.5.dp.toPx()
                    var x = 0.5f
                    while (x < w) {
                        val i = ((x / w) * peaks.size).toInt().coerceIn(0, peaks.size - 1)
                        val a = maxOf(peaks[i] * amp, 0.5f)
                        wave.moveTo(x, mid - a); wave.lineTo(x, mid + a)
                        x += step
                    }
                }
                val stroke = Stroke(1.dp.toPx())
                val c = Color.White.copy(alpha = 0.85f * alpha)
                onDrawBehind { drawPath(wave, c, style = stroke) }
            },
        )
    }
}

@Composable
private fun HeaderButton(label: String, on: Boolean, onColor: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(22.dp, 18.dp).clip(RoundedCornerShape(3.dp))
            .background(if (on) onColor else Color(0xFF2A2A2D))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (on) Color.Black else Pal.text2)
    }
}

/** Logic's green fader: drag horizontally, double-tap resets to 100 %. Range 0..1.5. */
@Composable
fun VolumeSlider(value: Float, onChange: (Float) -> Unit, modifier: Modifier) {
    val cur by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    Canvas(
        modifier
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dx -> change((cur + dx / size.width * 1.5f).coerceIn(0f, 1.5f)) }
            }
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { change(1f) }) },
    ) {
        val h = size.height; val track = 5.dp.toPx()
        val y = (h - track) / 2
        val frac = (value / 1.5f).coerceIn(0f, 1f)
        val x = frac * size.width
        drawRoundRect(Color(0xFF1A1A1C), Offset(0f, y), Size(size.width, track), CornerRadius(track / 2))
        drawRoundRect(
            Brush.horizontalGradient(listOf(Color(0xFF2FA84A), Pal.meterGreen)),
            Offset(0f, y), Size(x, track), CornerRadius(track / 2),
        )
        // unity mark
        val ux = size.width / 1.5f
        drawLine(Pal.text2, Offset(ux, y - 2f), Offset(ux, y + track + 2f), strokeWidth = 1f)
        val r = h / 2 * 0.85f
        drawCircle(Brush.verticalGradient(listOf(Color(0xFFE0E0E3), Color(0xFF9A9AA0))), r, Offset(x.coerceIn(r, size.width - r), h / 2))
    }
}

@Composable
fun RecordingLane(index: Int, recMs: () -> Long, totalMs: Long) {
    Row(Modifier.fillMaxWidth().height(LANE_HEIGHT)) {
        Row(Modifier.width(HEADER_WIDTH).fillMaxHeight().background(Pal.headerSel)) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(Pal.rec))
            Text("${index + 1}", color = Pal.text2, fontSize = 11.sp,
                modifier = Modifier.width(20.dp).align(Alignment.CenterVertically).padding(start = 6.dp))
            Text("● Kayıt", color = Pal.rec, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 7.dp))
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(Pal.divider))
        Canvas(Modifier.weight(1f).fillMaxHeight().background(Pal.lane)) {
            grid(totalMs)
            val pad = 3.dp.toPx()
            val ms = recMs()
            val w = (ms.toFloat() / totalMs * size.width).coerceIn(2f, size.width)
            drawRoundRect(Pal.rec.copy(alpha = 0.85f), Offset(0f, pad), Size(w, size.height - 2 * pad), CornerRadius(3.dp.toPx()))
            drawRect(androidx.compose.ui.graphics.lerp(Pal.rec, Color.White, 0.4f), Offset(0f, pad), Size(w, 14.dp.toPx()))
            playheadLine(ms, totalMs)
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Pal.divider))
}
