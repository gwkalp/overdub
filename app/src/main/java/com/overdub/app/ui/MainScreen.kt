package com.overdub.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    var renaming by remember { mutableStateOf<Track?>(null) }
    var deleting by remember { mutableStateOf<Track?>(null) }
    var renamingProject by remember { mutableStateOf(false) }
    var deletingProject by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Pal.bg,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            Toolbar(
                mode, positionMs, level, tracks.isNotEmpty(), btMode,
                onPlay, onStop, onRecord, onBtMode, onImport, onShare, onSettings,
                hasSelection = selected != null,
                onRenameSelected = { renaming = selected },
                onDeleteSelected = { deleting = selected },
                project = project, projects = projects,
                onNewProject = onNewProject, onOpenProject = onOpenProject,
                onRenameProject = { renamingProject = true }, onDeleteProject = { deletingProject = true },
            )
        },
        bottomBar = {
            // The channel editor opens only when a track is tapped, as Logic's bottom editor
            if (selected != null) ChannelPanel(
                selected, tracks.indexOfFirst { it.id == selectedId },
                onVolume = { v -> selected?.let { onVolume(it.id, v) } },
                onPan = { v -> selected?.let { onPan(it.id, v) } },
                onEq = { b, v -> selected?.let { onEq(it.id, b, v) } },
                onReverb = { v -> selected?.let { onReverb(it.id, v) } },
            )
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize().background(Pal.bg)) {
            if (tracks.isEmpty() && !recording && mode != Mode.Busy) {
                Text(
                    "No tracks yet.\nTap ● to record, or File › Import Audio to add a song.",
                    color = Pal.text2, textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                )
            } else {
                Column(Modifier.fillMaxSize()) {
                Ruler(totalMs, if (showHead) positionMs else null)
                LazyColumn(Modifier.fillMaxSize()) {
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
            when (mode) {
                is Mode.Exporting -> LinearProgressIndicator(
                    progress = { mode.progress },
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                    color = Pal.regionColors[1], trackColor = Pal.lane,
                )
                Mode.Busy -> LinearProgressIndicator(
                    Modifier.fillMaxWidth().align(Alignment.TopCenter), color = Pal.regionColors[1], trackColor = Pal.lane,
                )
                else -> {}
            }
        }
    }

    renaming?.let { t ->
        var name by remember(t.id) { mutableStateOf(t.name) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            containerColor = Pal.header,
            title = { Text("Rename Track") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true) },
            confirmButton = { TextButton({ onRename(t.id, name); renaming = null }) { Text("Save") } },
            dismissButton = { TextButton({ renaming = null }) { Text("Cancel") } },
        )
    }
    if (renamingProject && project != null) {
        var name by remember(project.id) { mutableStateOf(project.name) }
        AlertDialog(
            onDismissRequest = { renamingProject = false },
            containerColor = Pal.header,
            title = { Text("Rename Project") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true) },
            confirmButton = { TextButton({ onRenameProject(name); renamingProject = false }) { Text("Save") } },
            dismissButton = { TextButton({ renamingProject = false }) { Text("Cancel") } },
        )
    }
    if (deletingProject && project != null) {
        AlertDialog(
            onDismissRequest = { deletingProject = false },
            containerColor = Pal.header,
            title = { Text("Delete project?") },
            text = { Text("\"${project.name}\" and all its tracks will be deleted permanently.") },
            confirmButton = { TextButton({ onDeleteProject(); deletingProject = false }) { Text("Delete", color = Pal.rec) } },
            dismissButton = { TextButton({ deletingProject = false }) { Text("Cancel") } },
        )
    }
    deleting?.let { t ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            containerColor = Pal.header,
            title = { Text("Delete track?") },
            text = { Text("\"${t.name}\" will be deleted permanently.") },
            confirmButton = { TextButton({ onDelete(t.id); deleting = null }) { Text("Delete", color = Pal.rec) } },
            dismissButton = { TextButton({ deleting = null }) { Text("Cancel") } },
        )
    }
}
