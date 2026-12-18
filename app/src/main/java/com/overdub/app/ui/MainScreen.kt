package com.overdub.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.overdub.app.Mode
import com.overdub.app.data.ProjectInfo
import com.overdub.app.data.Track

@Composable
fun MainScreen(
    tracks: List<Track>,
    peaks: Map<String, FloatArray>,
    durationsMs: Map<String, Long>,
    selectedId: String?,
    mode: Mode,
    positionMs: () -> Long,
    level: () -> Float,
    btMode: Boolean,
    snackbar: SnackbarHostState,
    onPlay: () -> Unit,
    onRecord: () -> Unit,
    onStop: () -> Unit,
    onBtMode: (Boolean) -> Unit,
    onSettings: () -> Unit,
    onImport: () -> Unit,
    onShare: () -> Unit,
    onSelect: (String) -> Unit,
    onMute: (String) -> Unit,
    onSolo: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onVolume: (String, Float) -> Unit,
    onPan: (String, Float) -> Unit,
    onEq: (String, Int, Float) -> Unit,
    onReverb: (String, Float) -> Unit,
    project: ProjectInfo?,
    projects: List<ProjectInfo>,
    onNewProject: () -> Unit,
    onOpenProject: (String) -> Unit,
    onRenameProject: (String) -> Unit,
    onDeleteProject: () -> Unit,
) {
    val recording = mode == Mode.Recording
    val longest = durationsMs.values.maxOrNull() ?: 0L
    // Timeline length: longest take, grown to follow an ongoing recording, with 10% headroom.
    // Recording growth is quantized to 5 s steps so the screen does not recompose every audio block.
    val recCeil by remember(recording) {
        derivedStateOf { if (recording) (positionMs() / 5_000 + 1) * 5_000 else 0L }
    }
    val totalMs = (maxOf(longest, recCeil) * 11 / 10).coerceAtLeast(5_000L)
    val showHead = mode == Mode.Playing || recording
    val selected = tracks.firstOrNull { it.id == selectedId }
    // Keep the last selection while the editor slides out
    var shown by remember { mutableStateOf<Track?>(null) }
    if (selected != null) shown = selected
    var renaming by remember { mutableStateOf<Track?>(null) }
    var deleting by remember { mutableStateOf<Track?>(null) }
    var renamingProject by remember { mutableStateOf(false) }
    var deletingProject by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Pal.bg,
        snackbarHost = { SnackbarHost(snackbar) { Snackbar(it, shape = Radius.group, containerColor = Pal.control, contentColor = Pal.text) } },
        topBar = {
            Toolbar(
                mode, positionMs, level, tracks.isNotEmpty(), btMode,
                onPlay, onStop, onRecord, onBtMode, onImport, onShare, onSettings,
                project = project, projects = projects,
                onNewProject = onNewProject, onOpenProject = onOpenProject,
                onRenameProject = { renamingProject = true }, onDeleteProject = { deletingProject = true },
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = selected != null,
                enter = slideInVertically(Motion.panel()) { it } + fadeIn(Motion.panel()),
                exit = slideOutVertically(Motion.panel()) { it } + fadeOut(Motion.quick()),
            ) {
                val t = shown ?: return@AnimatedVisibility
                val i = tracks.indexOfFirst { it.id == t.id }.coerceAtLeast(0)
                ChannelPanel(
                    t, i, editable = mode == Mode.Idle,
                    onVolume = { onVolume(t.id, it) },
                    onPan = { onPan(t.id, it) },
                    onEq = { b, v -> onEq(t.id, b, v) },
                    onReverb = { onReverb(t.id, it) },
                    onRename = { renaming = t },
                    onDelete = { deleting = t },
                    onClose = { if (selectedId == t.id) onSelect(t.id) },
                )
            }
        },
    ) { pad ->
        val empty = tracks.isEmpty() && !recording
        Box(Modifier.padding(pad).fillMaxSize()) {
        Crossfade(empty, Modifier.fillMaxSize(), animationSpec = tween(Motion.PANEL, easing = Motion.easing), label = "content") { isEmpty ->
            if (isEmpty) {
                if (mode != Mode.Busy) EmptyState(onRecord, onImport, mode == Mode.Idle)
                else Box(Modifier.fillMaxSize())
            } else {
                Column(Modifier.fillMaxSize()) {
                    Ruler(totalMs, if (showHead) positionMs else null, recording)
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                        itemsIndexed(tracks, key = { _, t -> t.id }) { i, t ->
                            TrackLane(
                                index = i,
                                track = t,
                                peaks = peaks[t.id],
                                trackMs = durationsMs[t.id] ?: 0L,
                                totalMs = totalMs,
                                playhead = if (showHead) positionMs else null,
                                selected = t.id == selectedId,
                                editable = mode == Mode.Idle,
                                onSelect = { onSelect(t.id) },
                                onMute = { onMute(t.id) },
                                onSolo = { onSolo(t.id) },
                                onVolume = { onVolume(t.id, it) },
                                onPan = { onPan(t.id, it) },
                                onRename = { renaming = t },
                                onDelete = { deleting = t },
                            )
                        }
                        if (recording) item(key = "rec") { RecordingLane(tracks.size, positionMs, totalMs) }
                    }
                }
            }
        }
        // The light control bar casts a soft shadow onto the dark work area
        Box(Modifier.fillMaxWidth().height(6.dp).background(Brush.verticalGradient(listOf(Pal.barShadow, Color.Transparent))))
        }
    }

    renaming?.let { t ->
        NameDialog("Rename Track", t.name, key = t.id, onDismiss = { renaming = null }) { onRename(t.id, it); renaming = null }
    }
    if (renamingProject && project != null) {
        NameDialog("Rename Project", project.name, key = project.id, onDismiss = { renamingProject = false }) {
            onRenameProject(it); renamingProject = false
        }
    }
    if (deletingProject && project != null) {
        ConfirmDialog(
            "Delete project?", "\"${project.name}\" and all its tracks will be deleted permanently.",
            onDismiss = { deletingProject = false },
        ) { onDeleteProject(); deletingProject = false }
    }
    deleting?.let { t ->
        ConfirmDialog("Delete track?", "\"${t.name}\" will be deleted permanently.", onDismiss = { deleting = null }) {
            onDelete(t.id); deleting = null
        }
    }
}

@Composable
private fun EmptyState(onRecord: () -> Unit, onImport: () -> Unit, enabled: Boolean) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(Pal.surface), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.GraphicEq, null, tint = Pal.accent, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text("Start your first take", style = Type.title, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            "Record with your headphones on, then layer new takes over it.",
            style = Type.body, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onRecord, enabled = enabled, shape = Radius.group,
            colors = ButtonDefaults.buttonColors(containerColor = Pal.rec, contentColor = Color.White),
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
        ) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(Color.White))
            Spacer(Modifier.width(10.dp))
            Text("Record", style = Type.trackName, color = Color.White)
        }
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = onImport, enabled = enabled, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("or import a song", style = Type.caption, color = Pal.text2)
        }
    }
}

@Composable
private fun NameDialog(title: String, initial: String, key: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember(key) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Pal.raised, shape = Radius.dialog,
        title = { Text(title, style = Type.title) },
        text = {
            OutlinedTextField(
                name, { name = it }, singleLine = true, shape = Radius.small,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Pal.mute, unfocusedBorderColor = Pal.control, cursorColor = Pal.mute,
                ),
            )
        },
        confirmButton = { TextButton({ onSave(name) }) { Text("Save", color = Pal.mute) } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel", color = Pal.text2) } },
    )
}

@Composable
private fun ConfirmDialog(title: String, text: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Pal.raised, shape = Radius.dialog,
        title = { Text(title, style = Type.title) },
        text = { Text(text, style = Type.body) },
        confirmButton = { TextButton(onConfirm) { Text("Delete", color = Pal.rec) } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel", color = Pal.text2) } },
    )
}
