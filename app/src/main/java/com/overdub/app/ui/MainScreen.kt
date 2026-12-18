package com.overdub.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.overdub.app.Mode
import com.overdub.app.data.Track

@Composable
fun MainScreen(
    tracks: List<Track>,
    peaks: Map<String, FloatArray>,
    durationsMs: Map<String, Long>,
    selectedId: String?,
    mode: Mode,
    positionMs: () -> Long,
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
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onVolume: (String, Float) -> Unit,
    onPan: (String, Float) -> Unit,
    onEq: (String, Int, Float) -> Unit,
    onReverb: (String, Float) -> Unit,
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

    Scaffold(
        containerColor = Pal.bg,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            Toolbar(
                mode, positionMs, tracks.isNotEmpty(), btMode,
                onPlay, onStop, onRecord, onBtMode, onImport, onShare, onSettings,
            )
        },
        bottomBar = {
            ChannelPanel(
                selected,
                onVolume = { v -> selected?.let { onVolume(it.id, v) } },
                onPan = { v -> selected?.let { onPan(it.id, v) } },
                onEq = { b, v -> selected?.let { onEq(it.id, b, v) } },
                onReverb = { v -> selected?.let { onReverb(it.id, v) } },
            )
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize().background(Pal.bg)) {
            if (tracks.isEmpty() && !recording) {
                Text(
                    "Henüz kanal yok.\n● ile kayda başla ya da ＋ ile telefondan ses ekle.",
                    color = Pal.text2, textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                )
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(tracks, key = { it.id }) { t ->
                        TrackLane(
                            track = t,
                            peaks = peaks[t.id],
                            trackMs = durationsMs[t.id] ?: 0L,
                            totalMs = totalMs,
                            playhead = if (showHead) positionMs else null,
                            selected = t.id == selectedId,
                            editable = mode == Mode.Idle,
                            onSelect = { onSelect(t.id) },
                            onMute = { onMute(t.id) },
                            onRename = { renaming = t },
                            onDelete = { deleting = t },
                        )
                    }
                    if (recording) item(key = "rec") { RecordingLane(positionMs, totalMs) }
                }
            }
            when (mode) {
                is Mode.Exporting -> LinearProgressIndicator(
                    progress = { mode.progress },
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                    color = Pal.region, trackColor = Pal.lane,
                )
                Mode.Busy -> LinearProgressIndicator(
                    Modifier.fillMaxWidth().align(Alignment.TopCenter), color = Pal.region, trackColor = Pal.lane,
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
            title = { Text("Yeniden adlandır") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true) },
            confirmButton = { TextButton({ onRename(t.id, name); renaming = null }) { Text("Kaydet") } },
            dismissButton = { TextButton({ renaming = null }) { Text("Vazgeç") } },
        )
    }
    deleting?.let { t ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            containerColor = Pal.header,
            title = { Text("Kanal silinsin mi?") },
            text = { Text("\"${t.name}\" kalıcı olarak silinecek.") },
            confirmButton = { TextButton({ onDelete(t.id); deleting = null }) { Text("Sil", color = Pal.rec) } },
            dismissButton = { TextButton({ deleting = null }) { Text("Vazgeç") } },
        )
    }
}
