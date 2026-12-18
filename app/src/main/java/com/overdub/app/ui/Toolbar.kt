package com.overdub.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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
    Column(Modifier.fillMaxWidth().background(Pal.surface).statusBarsPadding()) {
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
                { onBtMode(!btMode) }, enabled = idle, on = btMode,
            )
            IconAction(Icons.Rounded.AudioFile, "Import audio", onImport, enabled = idle)
            IconAction(Icons.Rounded.IosShare, "Share mix", onShare, enabled = idle && hasTracks)
            IconAction(Icons.Rounded.Tune, "Latency settings", onSettings, enabled = idle)
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 2.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Timecode(positionMs)
                Spacer(Modifier.height(2.dp))
                StatusLine(mode, btMode, level)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                TransportButton(Kind.Stop, enabled = mode == Mode.Playing || mode == Mode.Recording, active = false, onStop)
                TransportButton(Kind.Play, enabled = idle && hasTracks, active = mode == Mode.Playing, onPlay)
                TransportButton(Kind.Rec, enabled = idle, active = mode == Mode.Recording, onRecord)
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
                project?.name ?: "Overdub", style = Type.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(Icons.Rounded.UnfoldMore, "Projects", tint = Pal.text3, modifier = Modifier.padding(start = 4.dp).size(18.dp))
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
            withStyle(SpanStyle(color = Pal.text3, fontSize = 22.sp)) { append(".${tenths % 10}") }
        },
        style = Type.time, maxLines = 1,
        modifier = Modifier.semantics { contentDescription = "Position ${s / 60} minutes ${s % 60} seconds" },
    )
}

@Composable
private fun StatusLine(mode: Mode, btMode: Boolean, level: () -> Float) {
    val (text, color) = when (mode) {
        Mode.Recording -> "Recording" to Pal.rec
        Mode.Playing -> "Playing" to Pal.accent
        Mode.Calibrating -> "Measuring latency…" to Pal.text2
        Mode.Busy -> "Loading…" to Pal.text2
        is Mode.Exporting -> "Exporting ${(mode.progress * 100).toInt()}%" to Pal.text2
        Mode.Idle -> "Ready" to Pal.text2
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (mode == Mode.Recording) { PulseDot(); Spacer(Modifier.width(6.dp)) }
        Text(text, style = Type.caption, color = color, maxLines = 1)
        Text("  ·  ${if (btMode) "Bluetooth" else "Wired"}", style = Type.caption, color = Pal.text3, maxLines = 1)
        Spacer(Modifier.width(10.dp))
        Meter(level, Modifier.width(40.dp).height(3.dp))
    }
}

/** Output level; read at draw time so it never recomposes. */
@Composable
private fun Meter(level: () -> Float, modifier: Modifier) {
    Canvas(modifier.clip(CircleShape).background(Pal.control)) {
        val l = level().coerceIn(0f, 1f)
        val c = when { l > 0.95f -> Pal.rec; l > 0.8f -> Pal.solo; else -> Pal.accent }
        drawRect(c, size = Size(size.width * l, size.height))
    }
}

private enum class Kind { Stop, Play, Rec }

@Composable
private fun TransportButton(kind: Kind, enabled: Boolean, active: Boolean, onClick: () -> Unit) {
    val tone = when (kind) { Kind.Rec -> Pal.rec; Kind.Play -> Pal.accent; Kind.Stop -> Pal.text }
    val bg by animateColorAsState(if (active) tone.copy(alpha = 0.18f) else Pal.raised, Motion.quick(), label = "bg")
    val fg by animateColorAsState(
        if (!enabled && !active) Pal.text3.copy(alpha = 0.55f) else tone, Motion.quick(), label = "fg",
    )
    val label = when (kind) { Kind.Stop -> "Stop"; Kind.Play -> "Play"; Kind.Rec -> "Record" }
    Box(
        Modifier.size(52.dp).clip(CircleShape).background(bg).pressable(enabled, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(18.dp)) {
            val w = size.width
            when (kind) {
                Kind.Stop -> drawRoundRect(fg, Offset(w * 0.12f, w * 0.12f), Size(w * 0.76f, w * 0.76f), CornerRadius(w * 0.14f))
                Kind.Play -> {
                    val p = Path().apply { moveTo(w * 0.22f, w * 0.08f); lineTo(w * 0.92f, w / 2); lineTo(w * 0.22f, w * 0.92f); close() }
                    drawPath(p, fg)
                    drawPath(p, fg, style = Stroke(w * 0.1f, join = StrokeJoin.Round))
                }
                Kind.Rec -> drawCircle(fg, w * 0.42f)
            }
        }
    }
}
