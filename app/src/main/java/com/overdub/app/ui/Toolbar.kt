package com.overdub.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.overdub.app.Mode
import com.overdub.app.data.ProjectInfo
import androidx.compose.material3.HorizontalDivider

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
    hasSelection: Boolean,
    onRenameSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    project: ProjectInfo?,
    projects: List<ProjectInfo>,
    onNewProject: () -> Unit,
    onOpenProject: (String) -> Unit,
    onRenameProject: () -> Unit,
    onDeleteProject: () -> Unit,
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
            // Transport sits on its own darker pill, as in Logic's control bar
            Row(
                Modifier.clip(RoundedCornerShape(9.dp)).background(Pal.ctrlPill)
                    .border(1.dp, Pal.ctrlPillEdge, RoundedCornerShape(9.dp)).padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Transport(Kind.Stop, enabled = mode == Mode.Playing || mode == Mode.Recording, active = false, onStop)
                Transport(Kind.Play, enabled = idle && hasTracks, active = mode == Mode.Playing, onPlay)
                Transport(Kind.Rec, enabled = idle, active = mode == Mode.Recording, onRecord)
            }
            Spacer(Modifier.width(8.dp))
            Lcd(mode, positionMs, btMode, Modifier.weight(1f))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF5A5A5E)))
        // Second bar, as Logic's "Edit · Functions · View" row, with the control bar's shadow falling on it
        Box(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().background(Pal.subBar).padding(start = 6.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                MenuButton("File", enabled = idle) { close ->
                    Item("New Project", close, onNewProject)
                    MenuHeader("Open Project")
                    for (p in projects) {
                        Item((if (p.id == project?.id) "✓  " else "     ") + p.name, close) { onOpenProject(p.id) }
                    }
                    Item("Rename Project…", close, onRenameProject)
                    Item("Delete Project…", close, onDeleteProject)
                    HorizontalDivider(color = Pal.divider)
                    Item("Import Audio…", close, onImport)
                    Item("Share Mix…", close, onShare.takeIf { hasTracks })
                }
                MenuButton("Track", enabled = idle && hasSelection) { close ->
                    Item("Rename…", close, onRenameSelected)
                    Item("Delete…", close, onDeleteSelected)
                }
                MenuButton("View", enabled = idle) { close ->
                    Item("Latency Settings…", close, onSettings)
                }
                Text(
                    project?.name ?: "", color = Pal.text2, fontSize = 12.sp, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                )
                Toggle("BT", btMode, idle) { onBtMode(!btMode) }
                Spacer(Modifier.width(6.dp))
                Meter(level, Modifier.width(72.dp).height(8.dp))
            }
            Box(
                Modifier.fillMaxWidth().height(7.dp)
                    .background(Brush.verticalGradient(listOf(Color(0x8C000000), Color.Transparent))),
            )
        }
    }
}

@Composable
private fun Item(label: String, close: () -> Unit, action: (() -> Unit)?) {
    DropdownMenuItem(
        text = { Text(label, fontSize = 14.sp) },
        enabled = action != null,
        onClick = { close(); action?.invoke() },
    )
}

@Composable
private fun MenuHeader(label: String) {
    Text(label, color = Pal.text2, fontSize = 11.sp, modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 2.dp))
}

@Composable
private fun MenuButton(title: String, enabled: Boolean, content: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.clip(RoundedCornerShape(4.dp)).clickable(enabled = enabled) { open = true }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, color = if (enabled) Pal.text else Pal.text2.copy(alpha = 0.5f), fontSize = 13.sp)
            Icon(Icons.Default.KeyboardArrowDown, null, tint = Pal.text2, modifier = Modifier.size(14.dp))
        }
        DropdownMenu(open, { open = false }, containerColor = Pal.header) {
            content { open = false }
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
        LcdCell(if (btMode) "BT" else "WIRED", "OUTPUT", Modifier.weight(1f))
        LcdDivider()
        val (status, color) = when (mode) {
            Mode.Recording -> "REC" to Pal.rec
            Mode.Playing -> "PLAYING" to Pal.play
            Mode.Calibrating -> "CALIB" to Pal.accent
            Mode.Busy -> "…" to Pal.lcdText
            is Mode.Exporting -> "%${(mode.progress * 100).toInt()}" to Pal.accent
            Mode.Idle -> "READY" to Pal.lcdText
        }
        LcdCell(status, "STATUS", Modifier.weight(1.2f), color)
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
            Text("MIN", color = Pal.text2, fontSize = 8.sp, modifier = Modifier.padding(end = 18.dp))
            Text("SEC", color = Pal.text2, fontSize = 8.sp)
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

