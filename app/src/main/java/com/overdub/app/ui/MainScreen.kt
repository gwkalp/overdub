package com.overdub.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.overdub.app.Mode
import com.overdub.app.data.Track

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    tracks: List<Track>,
    mode: Mode,
    positionMs: Long,
    btMode: Boolean,
    snackbar: SnackbarHostState,
    onPlay: () -> Unit,
    onRecord: () -> Unit,
    onStop: () -> Unit,
    onBtMode: (Boolean) -> Unit,
    onSettings: () -> Unit,
    onImport: () -> Unit,
    onShare: () -> Unit,
    onVolume: (String, Float) -> Unit,
    onPan: (String, Float) -> Unit,
    onMute: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val idle = mode == Mode.Idle
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Overdub") },
                actions = {
                    IconButton(onClick = onSettings, enabled = idle) {
                        Icon(Icons.Default.Settings, "Ayarlar")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp), Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onImport, enabled = idle, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Dosya ekle")
                }
                Button(onClick = onShare, enabled = idle && tracks.isNotEmpty(), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Share, null); Spacer(Modifier.width(6.dp)); Text("Paylaş")
                }
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
            ) {
                FilledTonalButton(onClick = onPlay, enabled = idle && tracks.isNotEmpty()) {
                    Icon(Icons.Default.PlayArrow, "Çal")
                }
                Button(
                    onClick = onRecord, enabled = idle,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                ) { Icon(Icons.Default.FiberManualRecord, "Kaydet") }
                FilledTonalButton(onClick = onStop, enabled = mode == Mode.Playing || mode == Mode.Recording) {
                    Icon(Icons.Default.Stop, "Dur")
                }
                Text(formatTime(positionMs), style = MaterialTheme.typography.titleMedium)
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("BT kulaklık", Modifier.weight(1f))
                Switch(checked = btMode, onCheckedChange = onBtMode, enabled = idle)
            }
            StatusLine(mode)
            if (tracks.isEmpty()) {
                Text(
                    "Henüz kanal yok. Kaydet'e bas ya da dosya ekle.",
                    Modifier.padding(24.dp), style = MaterialTheme.typography.bodyLarge,
                )
            }
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tracks, key = { it.id }) { t ->
                    TrackCard(t, idle, onVolume, onPan, onMute, onDelete)
                }
            }
        }
    }
}

@Composable
private fun StatusLine(mode: Mode) {
    val text = when (mode) {
        Mode.Recording -> "● Kaydediliyor…"
        Mode.Calibrating -> "Kalibre ediliyor…"
        Mode.Busy -> "İşleniyor…"
        is Mode.Exporting -> "Dışa aktarılıyor… %${(mode.progress * 100).toInt()}"
        else -> null
    } ?: return
    Column(Modifier.padding(horizontal = 12.dp)) {
        Text(text, color = if (mode == Mode.Recording) Color(0xFFD32F2F) else Color.Unspecified)
        if (mode is Mode.Exporting) LinearProgressIndicator(progress = { mode.progress }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun TrackCard(
    t: Track, idle: Boolean,
    onVolume: (String, Float) -> Unit, onPan: (String, Float) -> Unit,
    onMute: (String) -> Unit, onDelete: (String) -> Unit,
) {
    var confirm by remember { mutableStateOf(false) }
    Card {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall)
                IconButton(onClick = { onMute(t.id) }) {
                    Icon(if (t.muted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                        if (t.muted) "Sesi aç" else "Sessize al")
                }
                IconButton(onClick = { confirm = true }, enabled = idle) {
                    Icon(Icons.Default.Delete, "Sil")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Ses", Modifier.width(36.dp))
                Slider(t.volume, { onVolume(t.id, it) }, valueRange = 0f..1.5f, modifier = Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("L", Modifier.width(16.dp))
                Slider(t.pan, { onPan(t.id, it) }, valueRange = -1f..1f, modifier = Modifier.weight(1f))
                Text("R", Modifier.padding(start = 4.dp))
            }
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Kanal silinsin mi?") },
            text = { Text(t.name) },
            confirmButton = { TextButton({ confirm = false; onDelete(t.id) }) { Text("Sil") } },
            dismissButton = { TextButton({ confirm = false }) { Text("Vazgeç") } },
        )
    }
}

private fun formatTime(ms: Long): String {
    val s = ms / 1000
    return "%d:%02d".format(s / 60, s % 60)
}
