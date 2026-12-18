package com.overdub.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.overdub.app.Mode
import com.overdub.app.data.ProjectInfo

/**
 * Top area: project switcher and actions on the first row, timecode and
 * transport on the second. Same graphite family as the content below it.
 */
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
    project: ProjectInfo?,
    projects: List<ProjectInfo>,
    onNewProject: () -> Unit,
    onOpenProject: (String) -> Unit,
    onRenameProject: () -> Unit,
    onDeleteProject: () -> Unit,
) {
    val idle = mode == Mode.Idle
    Column(Modifier.fillMaxWidth().background(Pal.bar).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProjectSwitcher(
                project, projects, idle, onNewProject, onOpenProject, onRenameProject, onDeleteProject,
                Modifier.weight(1f),
            )
            IconAction(
                Icons.Rounded.Bluetooth, if (btMode) "Bluetooth mode on" else "Bluetooth mode off",
                { onBtMode(!btMode) }, enabled = idle, on = btMode, onBar = true,
            )
            IconAction(Icons.Rounded.AudioFile, "Import audio", onImport, enabled = idle, onBar = true)
            IconAction(Icons.Rounded.IosShare, "Share mix", onShare, enabled = idle && hasTracks, onBar = true)
            IconAction(Icons.Rounded.Tune, "Latency settings", onSettings, enabled = idle, onBar = true)
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Transport on its own slightly darker pill
            Row(
                Modifier.clip(RoundedCornerShape(12.dp)).background(Pal.barPill).padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TransportButton(Kind.Stop, enabled = mode == Mode.Playing || mode == Mode.Recording, active = false, onStop)
                TransportButton(Kind.Play, enabled = idle && hasTracks, active = mode == Mode.Playing, onPlay)
                TransportButton(Kind.Rec, enabled = idle, active = mode == Mode.Recording, onRecord)
            }
            Spacer(Modifier.width(10.dp))
            // LCD: one cell, time on top and status below
            Column(
                Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(10.dp)).background(Pal.lcd)
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Timecode(positionMs)
                StatusLine(mode, btMode, level)
            }
        }
        ProgressLine(mode)
    }
}

@Composable
private fun ProjectSwitcher(
    project: ProjectInfo?,
    projects: List<ProjectInfo>,
    enabled: Boolean,
    onNewProject: () -> Unit,
    onOpenProject: (String) -> Unit,
    onRenameProject: () -> Unit,
    onDeleteProject: () -> Unit,
    modifier: Modifier,
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            Modifier.heightIn(min = 48.dp).clip(Radius.small).pressable(enabled) { open = true }
                .padding(start = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                project?.name ?: "Overdub", style = Type.title, color = Pal.barText, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(Icons.Rounded.UnfoldMore, "Projects", tint = Pal.barText2, modifier = Modifier.padding(start = 4.dp).size(18.dp))
        }
        AppMenu(open, { open = false }) {
            MenuSection("Projects")
            for (p in projects) {
                AppMenuItem(
                    p.name, { open = false; onOpenProject(p.id) },
                    trailing = if (p.id == project?.id) Icons.Rounded.Check else null,
                )
            }
            MenuGap()
            AppMenuItem("New Project", { open = false; onNewProject() }, leading = Icons.Rounded.Add)
            AppMenuItem("Rename Project…", { open = false; onRenameProject() }, leading = Icons.Rounded.Edit)
            AppMenuItem("Delete Project…", { open = false; onDeleteProject() }, leading = Icons.Rounded.Delete, destructive = true)
        }
    }
}

/** MM:SS.t in tabular figures; recomposes ten times a second at most. */
@Composable
private fun Timecode(position: () -> Long) {
    val tenths by remember(position) { derivedStateOf { position() / 100 } }
    val s = tenths / 10
    Text(
        buildAnnotatedString {
            append("%02d:%02d".format(s / 60, s % 60))
            withStyle(SpanStyle(color = Pal.lcdDim, fontSize = 17.sp)) { append(".${tenths % 10}") }
        },
        style = Type.time.copy(fontSize = 24.sp, fontWeight = FontWeight.Normal, color = Pal.lcdText), maxLines = 1,
        modifier = Modifier.semantics { contentDescription = "Position ${s / 60} minutes ${s % 60} seconds" },
    )
}

@Composable
private fun StatusLine(mode: Mode, btMode: Boolean, level: () -> Float) {
    val (text, color) = when (mode) {
        Mode.Recording -> "Recording" to Pal.rec
        Mode.Playing -> "Playing" to Pal.play
        Mode.Calibrating -> "Measuring…" to Pal.accent
        Mode.Busy -> "Loading…" to Pal.lcdText
        is Mode.Exporting -> "Exporting ${(mode.progress * 100).toInt()}%" to Pal.accent
        Mode.Idle -> "Ready" to Pal.lcdText
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (mode == Mode.Recording) { PulseDot(); Spacer(Modifier.width(6.dp)) }
        Text(text, style = Type.caption.copy(fontSize = 11.sp), color = color, maxLines = 1)
        Text("  ·  ${if (btMode) "BT" else "Wired"}", style = Type.caption.copy(fontSize = 11.sp), color = Pal.lcdDim, maxLines = 1)
        Spacer(Modifier.weight(1f).widthIn(min = 8.dp))
        Meter(level, Modifier.width(36.dp).height(4.dp))
    }
}

/** Output level; read at draw time so it never recomposes. */
@Composable
private fun Meter(level: () -> Float, modifier: Modifier) {
    Canvas(modifier.clip(CircleShape).background(Color(0xFF2A2D33))) {
        val l = level().coerceIn(0f, 1f)
        val c = when { l > 0.95f -> Pal.rec; l > 0.8f -> Pal.accent; else -> Pal.play }
        drawRect(c, size = Size(size.width * l, size.height))
    }
}

private enum class Kind { Stop, Play, Rec }

@Composable
private fun TransportButton(kind: Kind, enabled: Boolean, active: Boolean, onClick: () -> Unit) {
    val tone = when (kind) { Kind.Rec -> Pal.rec; Kind.Play -> Pal.play; Kind.Stop -> Pal.barText }
    val bg by animateColorAsState(if (active) tone else Color.Transparent, Motion.quick(), label = "bg")
    val fg by animateColorAsState(
        when { active -> Color.White; !enabled -> tone.copy(alpha = 0.4f); else -> tone }, Motion.quick(), label = "fg",
    )
    val label = when (kind) { Kind.Stop -> "Stop"; Kind.Play -> "Play"; Kind.Rec -> "Record" }
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(9.dp)).background(bg).pressable(enabled, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(17.dp)) {
            val w = size.width
            when (kind) {
                Kind.Stop -> drawRoundRect(fg, Offset(w * 0.12f, w * 0.12f), Size(w * 0.76f, w * 0.76f), CornerRadius(w * 0.12f))
                Kind.Play -> {
                    val p = Path().apply { moveTo(w * 0.22f, w * 0.08f); lineTo(w * 0.92f, w / 2); lineTo(w * 0.22f, w * 0.92f); close() }
                    drawPath(p, fg)
                    drawPath(p, fg, style = Stroke(w * 0.1f, join = StrokeJoin.Round))
                }
                Kind.Rec -> drawCircle(fg, w * 0.44f)
            }
        }
    }
}
