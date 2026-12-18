package com.overdub.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.overdub.app.data.Track
import kotlin.math.roundToInt

val LANE_HEIGHT = 108.dp
val HEADER_WIDTH = 148.dp
private val REGION_INSET = 6.dp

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
        drawLine(Pal.grid, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
        t += step
    }
}

private fun DrawScope.playheadLine(ms: Long, totalMs: Long, color: Color) {
    val px = (ms.toFloat() / totalMs * size.width).coerceIn(0f, size.width)
    drawLine(color, Offset(px, 0f), Offset(px, size.height), strokeWidth = 1.5.dp.toPx())
}

/** Time ruler; shares the top area's surface so the header flows into the timeline. */
@Composable
fun Ruler(totalMs: Long, playhead: (() -> Long)?, recording: Boolean = false) {
    Row(Modifier.fillMaxWidth().height(26.dp).background(Pal.ruler)) {
        Spacer(Modifier.width(HEADER_WIDTH))
        Box(Modifier.weight(1f).fillMaxHeight()) {
            val step = tickStepMs(totalMs)
            BoxWithConstraints(Modifier.fillMaxSize()) {
                var t = 0L
                while (t < totalMs) {
                    val x = maxWidth * (t.toFloat() / totalMs)
                    val s = t / 1000
                    Text(
                        if (s < 60) "${s}s" else "%d:%02d".format(s / 60, s % 60), style = Type.tick,
                        modifier = Modifier.offset(x = x + 4.dp, y = 4.dp),
                    )
                    t += step
                }
            }
            val head = if (recording) Pal.rec else Pal.text
            Canvas(Modifier.fillMaxSize()) {
                val minor = step / 4
                var t = minor
                while (t < totalMs) {
                    val x = t.toFloat() / totalMs * size.width
                    val major = t % step == 0L
                    val top = if (major) size.height * 0.15f else size.height * 0.72f
                    drawLine(if (major) Pal.text3 else Pal.control, Offset(x, top), Offset(x, size.height), strokeWidth = 1.dp.toPx())
                    t += minor
                }
                if (playhead != null) {
                    val px = (playhead().toFloat() / totalMs * size.width).coerceIn(0f, size.width)
                    val w = 10.dp.toPx(); val h = 8.dp.toPx()
                    val p = Path().apply {
                        moveTo(px - w / 2, size.height - h); lineTo(px + w / 2, size.height - h); lineTo(px, size.height); close()
                    }
                    drawPath(p, head)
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
    val hue = Pal.track(index)
    val headerBg by animateColorAsState(if (selected) Pal.headerSel else Pal.surface, Motion.quick(), label = "hdr")
    val laneBg by animateColorAsState(if (selected) Color(0xFF2F2F33) else Pal.lane, Motion.quick(), label = "lane")
    val mark by animateFloatAsState(if (selected) 1f else 0f, Motion.quick(), label = "mark")
    Row(
        Modifier.fillMaxWidth().height(LANE_HEIGHT).padding(bottom = 1.dp)
            .pointerInput(Unit) { detectTapGestures(onTap = { onSelect() }, onLongPress = { if (editable) menu = true }) }
            .semantics { stateDescription = if (selected) "Selected" else "" },
    ) {
        // Header
        Box(Modifier.width(HEADER_WIDTH).fillMaxHeight().background(headerBg)) {
            // selection mark: a short accent bar, not a painted row
            Box(
                Modifier.align(Alignment.CenterStart).width(3.dp).height(32.dp)
                    .graphicsLayer { alpha = mark; scaleY = 0.6f + 0.4f * mark }
                    .clip(RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp)).background(Pal.accent),
            )
            Column(Modifier.fillMaxSize().padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 4.dp)) {
                Row(Modifier.padding(start = 4.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(if (track.muted) Pal.text3 else hue))
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f)) {
                        Text(
                            track.name, style = Type.trackName, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = if (track.muted) Pal.text2 else Pal.text,
                            modifier = Modifier.clickable(enabled = editable, onClickLabel = "Track options") { menu = true },
                        )
                        AppMenu(menu, { menu = false }) {
                            AppMenuItem("Rename…", { menu = false; onRename() }, leading = Icons.Rounded.Edit)
                            AppMenuItem("Delete…", { menu = false; onDelete() }, leading = Icons.Rounded.Delete, destructive = true)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.height(40.dp), verticalAlignment = Alignment.CenterVertically) {
                    ToggleChip("M", "Mute", track.muted, Pal.mute, onMute)
                    ToggleChip("S", "Solo", track.solo, Pal.solo, onSolo)
                    Spacer(Modifier.weight(1f))
                    Knob("Pan", track.pan, -1f..1f, 0f, ::fmtPan, onPan, Modifier.size(40.dp), size = 28.dp, showText = false)
                }
                VolumeSlider(track.volume, onVolume, Modifier.fillMaxWidth().height(28.dp).padding(horizontal = 4.dp))
            }
        }
        // Timeline
        Box(Modifier.weight(1f).fillMaxHeight().background(laneBg).drawBehind { grid(totalMs) }) {
            if (totalMs > 0 && trackMs > 0) {
                Region(
                    track.name, peaks, hue, selected, track.muted,
                    Modifier.fillMaxWidth((trackMs.toFloat() / totalMs).coerceIn(0.01f, 1f))
                        .fillMaxHeight().padding(vertical = REGION_INSET),
                )
            }
            if (playhead != null && totalMs > 0) {
                Canvas(Modifier.fillMaxSize()) { playheadLine(playhead(), totalMs, Pal.text) }
            }
        }
    }
}

@Composable
private fun Region(name: String, peaks: FloatArray?, hue: Color, selected: Boolean, muted: Boolean, modifier: Modifier) {
    // Logic-style filled region: tinted body, brighter name strip, light waveform
    val body by animateFloatAsState(if (selected) 0.62f else 0.46f, Motion.quick(), label = "body")
    val edge by animateFloatAsState(if (selected) 0.9f else 0f, Motion.quick(), label = "edge")
    val tint = if (muted) Color(0xFF6A6A70) else hue
    Box(
        modifier.clip(Radius.region)
            .drawBehind {
                drawRect(tint.copy(alpha = body))
                drawRect(tint.copy(alpha = 0.92f), size = Size(size.width, 16.dp.toPx()))
            }
            .border(1.dp, Color.White.copy(alpha = edge), Radius.region),
    ) {
        Spacer(
            Modifier.fillMaxSize().padding(top = 18.dp, bottom = 4.dp).drawWithCache {
                val w = size.width; val h = size.height
                val wave = Path()
                if (peaks != null && peaks.isNotEmpty()) {
                    val mid = h / 2; val amp = h / 2 * 0.92f
                    val step = 2.dp.toPx()
                    var x = step / 2
                    while (x < w) {
                        // max of the peaks under this column, so transients survive downsampling
                        val i0 = ((x - step / 2) / w * peaks.size).toInt().coerceIn(0, peaks.size - 1)
                        val i1 = ((x + step / 2) / w * peaks.size).toInt().coerceIn(i0, peaks.size - 1)
                        var p = 0f
                        for (i in i0..i1) if (peaks[i] > p) p = peaks[i]
                        val a = maxOf(p * amp, 0.75f)
                        wave.moveTo(x, mid - a); wave.lineTo(x, mid + a)
                        x += step
                    }
                }
                val stroke = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round)
                val line = Color.White.copy(alpha = 0.12f)
                val c = Color.White.copy(alpha = if (muted) 0.45f else 0.88f)
                onDrawBehind {
                    drawLine(line, Offset(0f, h / 2), Offset(w, h / 2), strokeWidth = 1.dp.toPx())
                    drawPath(wave, c, style = stroke)
                }
            },
        )
        Text(
            name, style = Type.caption.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
            color = Color(0xE6101012),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 7.dp, top = 1.dp, end = 8.dp),
        )
    }
}

/** M / S toggle: 40 dp touch target around a compact visual. */
@Composable
private fun ToggleChip(label: String, name: String, on: Boolean, onColor: Color, onClick: () -> Unit) {
    val bg by animateColorAsState(if (on) onColor else Pal.control, Motion.quick(), label = "chip")
    val fg by animateColorAsState(if (on) Pal.onLight else Pal.text, Motion.quick(), label = "chipfg")
    Box(
        Modifier.size(40.dp).pressable(role = Role.Switch, onClick = onClick)
            .semantics { contentDescription = name; stateDescription = if (on) "On" else "Off" },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(32.dp, 26.dp).clip(Radius.small).background(bg), contentAlignment = Alignment.Center) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = fg)
        }
    }
}

/** Horizontal fader: drag anywhere on it, double-tap resets to 100 %. Range 0..1.5. */
@Composable
fun VolumeSlider(value: Float, onChange: (Float) -> Unit, modifier: Modifier) {
    val cur by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    Canvas(
        modifier
            .pointerInput(Unit) {
                detectHorizontalDragGestures { c, dx -> c.consume(); change((cur + dx / size.width * 1.5f).coerceIn(0f, 1.5f)) }
            }
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { change(1f) }) }
            .semantics { contentDescription = "Volume ${(value * 100).roundToInt()} percent" },
    ) {
        val h = size.height; val bar = 3.dp.toPx()
        val r = 6.dp.toPx()
        val usable = size.width - 2 * r
        val y = (h - bar) / 2
        val x = r + (value / 1.5f).coerceIn(0f, 1f) * usable
        drawRoundRect(Pal.editorBox, Offset(r, y), Size(usable, bar), CornerRadius(bar / 2))
        drawRoundRect(Pal.mute, Offset(r, y), Size(x - r, bar), CornerRadius(bar / 2))
        // unity mark
        val ux = r + usable / 1.5f
        drawLine(Pal.text3, Offset(ux, y - 3.dp.toPx()), Offset(ux, y + bar + 3.dp.toPx()), strokeWidth = 1.dp.toPx())
        drawCircle(Pal.text, r, Offset(x, h / 2))
    }
}

@Composable
fun RecordingLane(index: Int, recMs: () -> Long, totalMs: Long) {
    Row(Modifier.fillMaxWidth().height(LANE_HEIGHT).padding(bottom = 1.dp)) {
        Column(
            Modifier.width(HEADER_WIDTH).fillMaxHeight().background(Pal.headerSel)
                .padding(start = 14.dp, end = 8.dp, top = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PulseDot(size = 7.dp)
                Spacer(Modifier.width(8.dp))
                Text("Recording", style = Type.trackName, color = Pal.rec, maxLines = 1)
            }
            Spacer(Modifier.height(4.dp))
            Text("Track ${index + 1}", style = Type.caption, color = Pal.text2)
        }
        Canvas(Modifier.weight(1f).fillMaxHeight().background(Pal.lane)) {
            grid(totalMs)
            val pad = REGION_INSET.toPx()
            val ms = recMs()
            val w = (ms.toFloat() / totalMs * size.width).coerceIn(2f, size.width)
            val cr = CornerRadius(10.dp.toPx())
            drawRoundRect(Pal.rec.copy(alpha = 0.35f), Offset(0f, pad), Size(w, size.height - 2 * pad), cr)
            drawRoundRect(
                Pal.rec.copy(alpha = 0.9f), Offset(0f, pad), Size(w, size.height - 2 * pad), cr,
                style = Stroke(1.dp.toPx()),
            )
            playheadLine(ms, totalMs, Pal.rec)
        }
    }
}

fun fmtPan(p: Float): String {
    val v = (p * 64).roundToInt()
    return when { v == 0 -> "C"; v < 0 -> "L${-v}"; else -> "R$v" }
}
