package com.overdub.app

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.overdub.app.audio.AudioEngine
import com.overdub.app.audio.PcmData
import com.overdub.app.audio.SAMPLE_RATE
import com.overdub.app.audio.TrackMix
import com.overdub.app.audio.clickTrack
import com.overdub.app.audio.decodeToPcm
import com.overdub.app.audio.estimateLatencyMs
import com.overdub.app.audio.exportM4a
import com.overdub.app.audio.readWav
import com.overdub.app.audio.trimLatency
import com.overdub.app.audio.writeWav
import com.overdub.app.data.ProjectStore
import com.overdub.app.data.Settings
import com.overdub.app.data.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

sealed interface Mode {
    data object Idle : Mode
    data object Playing : Mode
    data object Recording : Mode
    data object Calibrating : Mode
    data class Exporting(val progress: Float) : Mode
    data object Busy : Mode
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = ProjectStore(app.filesDir)
    val settings = Settings(app.getSharedPreferences("settings", Context.MODE_PRIVATE))
    private val engine = AudioEngine()
    private val pcmCache = HashMap<String, PcmData>()

    private val _tracks = MutableStateFlow(store.load())
    val tracks: StateFlow<List<Track>> = _tracks
    private val _mode = MutableStateFlow<Mode>(Mode.Idle)
    val mode: StateFlow<Mode> = _mode
    val positionMs = engine.positionMs

    val btMode = MutableStateFlow(settings.btMode)
    val btLatency = MutableStateFlow(settings.btLatencyMs)
    val wiredLatency = MutableStateFlow(settings.wiredLatencyMs)

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    init {
        // drop tracks whose audio file vanished
        val ok = _tracks.value.filter { store.trackFile(it).exists() }
        if (ok.size != _tracks.value.size) setTracks(ok)
    }

    private fun setTracks(t: List<Track>) {
        _tracks.value = t
        store.save(t)
        engine.updateMix(mixOf(t))
    }

    private fun pcm(t: Track): PcmData =
        pcmCache.getOrPut(t.id) { readWav(store.trackFile(t)) }

    private fun mixOf(t: List<Track>) = t.mapNotNull { tr ->
        runCatching { TrackMix(pcm(tr), tr.volume, tr.pan, tr.muted) }.getOrNull()
    }

    private fun say(msg: String) { _messages.trySend(msg) }
    fun notify(msg: String) = say(msg)

    fun play() {
        if (_mode.value != Mode.Idle || _tracks.value.isEmpty()) return
        _mode.value = Mode.Playing
        engine.play(mixOf(_tracks.value)) { viewModelScope.launch { _mode.value = Mode.Idle } }
    }

    fun record() {
        if (_mode.value != Mode.Idle) return
        try {
            engine.playAndRecord(mixOf(_tracks.value))
            _mode.value = Mode.Recording
        } catch (e: Exception) {
            say("Kayıt başlatılamadı: ${e.message}")
        }
    }

    fun stop() {
        when (_mode.value) {
            Mode.Playing -> { engine.stop(); _mode.value = Mode.Idle }
            Mode.Recording -> {
                val rec = engine.stop()
                _mode.value = Mode.Busy
                viewModelScope.launch {
                    if (rec != null) saveRecording(rec)
                    _mode.value = Mode.Idle
                }
            }
            else -> {}
        }
    }

    private suspend fun saveRecording(rec: ShortArray) {
        val trimmed = trimLatency(rec, settings.activeLatencyMs, SAMPLE_RATE)
        if (trimmed.size < SAMPLE_RATE / 5) { say("Kayıt çok kısa, eklenmedi"); return }
        val n = (_tracks.value.count { it.name.startsWith("Kanal ") } + 1)
        addTrack("Kanal $n", PcmData(SAMPLE_RATE, 1, trimmed))
    }

    private suspend fun addTrack(name: String, pcm: PcmData) {
        val id = UUID.randomUUID().toString()
        val t = Track(id, name, "$id.wav")
        withContext(Dispatchers.IO) { writeWav(store.trackFile(t), pcm) }
        pcmCache[id] = pcm
        setTracks(_tracks.value + t)
    }

    fun importUri(uri: Uri) {
        if (_mode.value != Mode.Idle) return
        _mode.value = Mode.Busy
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val pcm = withContext(Dispatchers.IO) { decodeToPcm(ctx, uri) }
            if (pcm == null) say("Bu dosya açılamadı")
            else addTrack(displayName(ctx, uri) ?: "Dosya", pcm)
            _mode.value = Mode.Idle
        }
    }

    private fun displayName(ctx: Context, uri: Uri): String? = runCatching {
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }.getOrNull()

    private fun update(id: String, f: (Track) -> Track) =
        setTracks(_tracks.value.map { if (it.id == id) f(it) else it })

    fun setVolume(id: String, v: Float) = update(id) { it.copy(volume = v) }
    fun setPan(id: String, p: Float) = update(id) { it.copy(pan = p) }
    fun toggleMute(id: String) = update(id) { it.copy(muted = !it.muted) }

    fun delete(id: String) {
        if (_mode.value != Mode.Idle) return
        val t = _tracks.value.firstOrNull { it.id == id } ?: return
        store.trackFile(t).delete()
        pcmCache.remove(id)
        setTracks(_tracks.value - t)
    }

    fun setBtMode(on: Boolean) { settings.btMode = on; btMode.value = on }
    fun setBtLatency(ms: Int) { settings.btLatencyMs = ms; btLatency.value = settings.btLatencyMs }
    fun setWiredLatency(ms: Int) { settings.wiredLatencyMs = ms; wiredLatency.value = settings.wiredLatencyMs }

    fun calibrate() {
        if (_mode.value != Mode.Idle) return
        val (click, frames) = clickTrack(SAMPLE_RATE)
        try {
            _mode.value = Mode.Calibrating
            engine.playAndRecord(listOf(TrackMix(click, 1f, 0f, false))) {
                viewModelScope.launch {
                    val rec = engine.stop()
                    val ms = rec?.let { estimateLatencyMs(frames, it, SAMPLE_RATE) }
                    if (ms == null) say("Tık duyulmadı, kulaklık sesini açıp tekrar dene")
                    else {
                        if (settings.btMode) setBtLatency(ms) else setWiredLatency(ms)
                        say("Gecikme: $ms ms")
                    }
                    _mode.value = Mode.Idle
                }
            }
        } catch (e: Exception) {
            _mode.value = Mode.Idle
            say("Kalibrasyon başlatılamadı: ${e.message}")
        }
    }

    fun export(onReady: (File) -> Unit) {
        if (_mode.value != Mode.Idle) return
        val mix = mixOf(_tracks.value).filter { !it.muted }
        if (mix.isEmpty()) { say("Dışa aktarılacak kanal yok"); return }
        _mode.value = Mode.Exporting(0f)
        viewModelScope.launch {
            try {
                val out = File(getApplication<Application>().cacheDir, "export/overdub.m4a")
                exportM4a(mix, out) { p -> _mode.value = Mode.Exporting(p) }
                onReady(out)
            } catch (e: Exception) {
                say("Dışa aktarma başarısız: ${e.message}")
            } finally {
                _mode.value = Mode.Idle
            }
        }
    }

    override fun onCleared() { engine.stop() }
}
