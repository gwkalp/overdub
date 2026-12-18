package com.overdub.app

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.overdub.app.audio.AudioEngine
import com.overdub.app.audio.MAX_IMPORT_SECONDS
import com.overdub.app.audio.PcmData
import com.overdub.app.audio.SAMPLE_RATE
import com.overdub.app.audio.TrackMix
import com.overdub.app.audio.clickTrack
import com.overdub.app.audio.computePeaks
import com.overdub.app.audio.decodeToPcm
import com.overdub.app.audio.estimateLatencyMs
import com.overdub.app.audio.exportM4a
import com.overdub.app.audio.readWav
import com.overdub.app.audio.trimLatency
import com.overdub.app.audio.writeWav
import com.overdub.app.data.ProjectInfo
import com.overdub.app.data.ProjectLibrary
import com.overdub.app.data.ProjectStore
import com.overdub.app.data.Settings
import com.overdub.app.data.Track
import com.overdub.app.data.loadTracks
import com.overdub.app.data.silencedIds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

sealed interface Mode {
    data object Idle : Mode
    data object Playing : Mode
    data object Recording : Mode
    data object Calibrating : Mode
    data class Exporting(val progress: Float) : Mode
    data object Busy : Mode
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val library = ProjectLibrary(app.filesDir)
    private var store: ProjectStore = library.store("_")
    private var projectId: String? = null
    val settings = Settings(app.getSharedPreferences("settings", Context.MODE_PRIVATE))
    private val engine = AudioEngine()
    private val pcmCache = ConcurrentHashMap<String, PcmData>()
    private var session = 0
    private var saveJob: Job? = null

    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks: StateFlow<List<Track>> = _tracks
    private val _peaks = MutableStateFlow<Map<String, FloatArray>>(emptyMap())
    val peaks: StateFlow<Map<String, FloatArray>> = _peaks
    private val _durations = MutableStateFlow<Map<String, Long>>(emptyMap())
    val durationsMs: StateFlow<Map<String, Long>> = _durations
    private val _selected = MutableStateFlow<String?>(null)
    val selected: StateFlow<String?> = _selected
    private val _mode = MutableStateFlow<Mode>(Mode.Busy)
    val mode: StateFlow<Mode> = _mode
    val positionMs = engine.positionMs
    val level = engine.level

    val btMode = MutableStateFlow(settings.btMode)
    val btLatency = MutableStateFlow(settings.btLatencyMs)
    val wiredLatency = MutableStateFlow(settings.wiredLatencyMs)

    private val _projects = MutableStateFlow<List<ProjectInfo>>(emptyList())
    val projects: StateFlow<List<ProjectInfo>> = _projects
    private val _current = MutableStateFlow<ProjectInfo?>(null)
    val currentProject: StateFlow<ProjectInfo?> = _current

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()
    private val _shareFile = Channel<File>(Channel.BUFFERED)
    val shareFile = _shareFile.receiveAsFlow()

    /** Saves outlive the ViewModel so a pending write is never cancelled by onCleared. */
    private val saveScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        viewModelScope.launch {
            val all = withContext(Dispatchers.IO) { library.ensureOne() }
            _projects.value = all
            val want = settings.currentProject
            load(all.firstOrNull { it.id == want } ?: all.first())
        }
    }

    /** Loads [p] into the session. Caller has the mode set to Busy (or it is the first load). */
    private suspend fun load(p: ProjectInfo) {
        _mode.value = Mode.Busy
        engine.updateMix(emptyList())
        pcmCache.clear()
        _tracks.value = emptyList(); _peaks.value = emptyMap(); _durations.value = emptyMap()
        _selected.value = null
        val st = library.store(p.id)
        store = st; projectId = p.id; _current.value = p
        settings.currentProject = p.id
        val r = withContext(Dispatchers.IO) {
            loadTracks(st.load()) { t ->
                val f = st.trackFile(t)
                if (!f.exists()) null else readWav(f)
            }.also { r ->
                _peaks.value = r.pcm.mapValues { computePeaks(it.value) }
                _durations.value = r.pcm.mapValues { it.value.frames * 1000L / it.value.sampleRate }
            }
        }
        pcmCache.putAll(r.pcm)
        // Do not save here: a load failure must never rewrite project.json without a take.
        _tracks.value = r.tracks
        engine.updateMix(mixOf(r.tracks))
        if (r.failed.isNotEmpty()) say("Couldn't load: ${r.failed.joinToString()} (file kept, try reopening the app)")
        _mode.value = Mode.Idle
    }

    /** Writes the open project's pending change and waits for it, before another project is loaded. */
    private suspend fun saveNow() {
        val pending = saveJob?.isActive == true
        saveJob?.cancel()
        if (pending) { val st = store; val t = _tracks.value; withContext(Dispatchers.IO) { runCatching { st.save(t) } } }
    }

    private fun switchTo(block: suspend () -> ProjectInfo?) {
        if (_mode.value != Mode.Idle) return
        _mode.value = Mode.Busy
        viewModelScope.launch {
            try {
                saveNow()
                val p = block()
                _projects.value = withContext(Dispatchers.IO) { library.list() }
                if (p != null) load(p)
            } catch (e: Throwable) {
                say("Project error: ${e.message}")
            } finally {
                if (_mode.value == Mode.Busy) _mode.value = Mode.Idle
            }
        }
    }

    fun openProject(id: String) {
        if (id == projectId) return
        switchTo { library.list().firstOrNull { it.id == id } }
    }

    fun newProject() = switchTo { withContext(Dispatchers.IO) { library.create() } }

    fun renameProject(name: String) {
        val id = projectId ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            val all = withContext(Dispatchers.IO) { library.rename(id, name.trim()); library.list() }
            _projects.value = all
            _current.value = all.firstOrNull { it.id == id }
        }
    }

    /** Deletes the open project and opens another (a fresh "Project 1" when it was the last). */
    fun deleteProject() {
        val id = projectId ?: return
        switchTo {
            saveJob?.cancel()
            withContext(Dispatchers.IO) {
                library.delete(id)
                library.ensureOne().first()
            }
        }
    }

    /** debounce=true for continuous knob moves; structural changes are written at once. */
    private fun setTracks(t: List<Track>, debounce: Boolean = false) {
        _tracks.value = t
        engine.updateMix(mixOf(t))
        saveJob?.cancel()
        val st = store
        saveJob = saveScope.launch {
            if (debounce) delay(300)
            runCatching { st.save(t) }
        }
    }

    /** Writes any pending debounced change now (called when the app goes to background). */
    fun flushSave() {
        if (saveJob?.isActive != true) return
        saveJob?.cancel()
        val t = _tracks.value
        val st = store
        saveJob = saveScope.launch { runCatching { st.save(t) } }
    }

    private fun mixOf(t: List<Track>): List<TrackMix> {
        val silent = silencedIds(t)
        return t.mapNotNull { tr -> pcmCache[tr.id]?.let {
            TrackMix(it, tr.volume, tr.pan, tr.id in silent, tr.id, tr.eqLow, tr.eqMid, tr.eqHigh, tr.reverb)
        } }
    }

    private fun say(msg: String) { _messages.trySend(msg) }
    fun notify(msg: String) = say(msg)

    private fun onEndFor(s: Int, block: suspend () -> Unit): () -> Unit = {
        viewModelScope.launch { if (s == session) block() }
    }

    fun play() {
        if (_mode.value != Mode.Idle || _tracks.value.isEmpty()) return
        val s = ++session
        try {
            engine.play(mixOf(_tracks.value), onEndFor(s) { _mode.value = Mode.Idle })
            _mode.value = Mode.Playing
        } catch (e: Exception) {
            say("Couldn't start playback: ${e.message}")
        }
    }

    fun record() {
        if (_mode.value != Mode.Idle) return
        ++session
        try {
            engine.playAndRecord(mixOf(_tracks.value))
            _mode.value = Mode.Recording
        } catch (e: Exception) {
            say("Couldn't start recording: ${e.message}")
        }
    }

    fun stop() {
        when (_mode.value) {
            Mode.Playing -> { ++session; engine.stop(); _mode.value = Mode.Idle }
            Mode.Recording -> {
                ++session
                val rec = engine.stop()
                _mode.value = Mode.Busy
                viewModelScope.launch {
                    try {
                        if (rec != null) saveRecording(rec)
                    } catch (e: Throwable) {
                        say("Couldn't save the take: ${e.message}")
                    } finally {
                        _mode.value = Mode.Idle
                    }
                }
            }
            else -> {}
        }
    }

    private suspend fun saveRecording(rec: ShortArray) {
        val trimmed = trimLatency(rec, settings.activeLatencyMs, SAMPLE_RATE)
        if (trimmed.size < SAMPLE_RATE / 5) { say("Take too short, not added"); return }
        val used = _tracks.value.map { it.name }.toSet()
        val name = generateSequence(1) { it + 1 }.map { "Track $it" }.first { it !in used }
        addTrack(name, PcmData(SAMPLE_RATE, 1, trimmed))
    }

    private suspend fun addTrack(name: String, pcm: PcmData) {
        val id = UUID.randomUUID().toString()
        val t = Track(id, name, "$id.wav")
        val pk = withContext(Dispatchers.IO) {
            writeWav(store.trackFile(t), pcm)
            computePeaks(pcm)
        }
        pcmCache[id] = pcm
        _peaks.value = _peaks.value + (id to pk)
        _durations.value = _durations.value + (id to pcm.frames * 1000L / pcm.sampleRate)
        setTracks(_tracks.value + t)
    }

    fun importUri(uri: Uri) {
        if (_mode.value != Mode.Idle) return
        _mode.value = Mode.Busy
        viewModelScope.launch {
            try {
                val ctx = getApplication<Application>()
                val pcm = withContext(Dispatchers.IO) { decodeToPcm(ctx, uri) }
                if (pcm == null) say("Couldn't open this file (max ${MAX_IMPORT_SECONDS / 60} min)")
                else addTrack(displayName(ctx, uri) ?: "Audio", pcm)
            } catch (e: Throwable) {
                say("Couldn't import: ${e.message}")
            } finally {
                _mode.value = Mode.Idle
            }
        }
    }

    private fun displayName(ctx: Context, uri: Uri): String? = runCatching {
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }.getOrNull()

    private fun update(id: String, debounce: Boolean = true, f: (Track) -> Track) =
        setTracks(_tracks.value.map { if (it.id == id) f(it) else it }, debounce)

    /** Tapping the selected track again closes its channel panel. */
    fun select(id: String) { _selected.value = if (_selected.value == id) null else id }
    fun setVolume(id: String, v: Float) = update(id) { it.copy(volume = v) }
    fun setPan(id: String, p: Float) = update(id) { it.copy(pan = p) }
    fun toggleSolo(id: String) = update(id, debounce = false) { it.copy(solo = !it.solo) }
    fun toggleMute(id: String) = update(id, debounce = false) { it.copy(muted = !it.muted) }
    fun setReverb(id: String, v: Float) = update(id) { it.copy(reverb = v) }
    fun rename(id: String, name: String) {
        if (name.isNotBlank()) update(id, debounce = false) { it.copy(name = name.trim()) }
    }

    /** band: 0 = low, 1 = mid, 2 = high */
    fun setEq(id: String, band: Int, db: Float) = update(id) {
        when (band) {
            0 -> it.copy(eqLow = db)
            1 -> it.copy(eqMid = db)
            else -> it.copy(eqHigh = db)
        }
    }

    fun delete(id: String) {
        if (_mode.value != Mode.Idle) return
        val t = _tracks.value.firstOrNull { it.id == id } ?: return
        pcmCache.remove(id)
        _peaks.value = _peaks.value - id
        _durations.value = _durations.value - id
        setTracks(_tracks.value - t)
        if (_selected.value == id) _selected.value = null
        val st = store
        viewModelScope.launch(Dispatchers.IO) { st.trackFile(t).delete() }
    }

    fun setBtMode(on: Boolean) { settings.btMode = on; btMode.value = on }
    fun setBtLatency(ms: Int) { settings.btLatencyMs = ms; btLatency.value = settings.btLatencyMs }
    fun setWiredLatency(ms: Int) { settings.wiredLatencyMs = ms; wiredLatency.value = settings.wiredLatencyMs }

    fun calibrate() {
        if (_mode.value != Mode.Idle) return
        val (click, frames) = clickTrack(SAMPLE_RATE)
        val s = ++session
        try {
            _mode.value = Mode.Calibrating
            engine.playAndRecord(listOf(TrackMix(click, 1f, 0f, false, "click")), onEndFor(s) {
                val rec = engine.stop()
                val ms = rec?.let { estimateLatencyMs(frames, it, SAMPLE_RATE) }
                if (ms == null) say("No clicks heard. Turn the volume up and try again")
                else {
                    if (settings.btMode) setBtLatency(ms) else setWiredLatency(ms)
                    say("Latency: $ms ms")
                }
                _mode.value = Mode.Idle
            })
        } catch (e: Exception) {
            _mode.value = Mode.Idle
            say("Couldn't start calibration: ${e.message}")
        }
    }

    fun export() {
        if (_mode.value != Mode.Idle) return
        val mix = mixOf(_tracks.value).filter { !it.muted }
        if (mix.isEmpty()) { say("Nothing to export"); return }
        _mode.value = Mode.Exporting(0f)
        viewModelScope.launch {
            try {
                val dir = File(getApplication<Application>().cacheDir, "export")
                dir.listFiles()?.forEach { it.delete() }
                val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.US).format(java.util.Date())
                val out = File(dir, "overdub-$stamp.m4a")
                exportM4a(mix, out) { p -> _mode.value = Mode.Exporting(p) }
                _shareFile.send(out)
            } catch (e: Throwable) {
                say("Export failed: ${e.message}")
            } finally {
                _mode.value = Mode.Idle
            }
        }
    }

    override fun onCleared() { flushSave(); engine.stop() }
}
