package com.overdub.app.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Plays a mix of tracks and optionally records the mic at the same time.
 * Recording time 0 = playback time 0 (+ a constant device latency that calibration measures).
 */
class AudioEngine {
    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs
    private val _level = MutableStateFlow(0f)
    /** Peak output level of the last block, 0..1, for the toolbar meter. */
    val level: StateFlow<Float> = _level

    @Volatile private var mix: List<TrackMix> = emptyList()
    @Volatile private var running = false
    private var playThread: Thread? = null
    private var recThread: Thread? = null
    private var recorder: AudioRecord? = null
    private val recChunks = ArrayList<ShortArray>()
    private val mixer = Mixer(SAMPLE_RATE)

    val isRunning: Boolean get() = running

    fun updateMix(tracks: List<TrackMix>) { mix = tracks }

    /** Plays until the longest track ends, then calls [onEnd] (from a background thread). */
    fun play(tracks: List<TrackMix>, onEnd: () -> Unit) = start(tracks, record = false, onEnd = onEnd)

    /**
     * Plays and records. With [onEnd] null it keeps going (silence after the tracks) until [stop];
     * otherwise it stops at the end of the longest track and calls [onEnd].
     */
    fun playAndRecord(tracks: List<TrackMix>, onEnd: (() -> Unit)? = null) =
        start(tracks, record = true, onEnd = onEnd)

    @SuppressLint("MissingPermission")
    private fun start(tracks: List<TrackMix>, record: Boolean, onEnd: (() -> Unit)?) {
        stop()
        mix = tracks
        mixer.reset()
        _positionMs.value = 0
        val outMin = AudioTrack.getMinBufferSize(
            SAMPLE_RATE, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_FLOAT
        )
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
            )
            .setAudioFormat(
                AudioFormat.Builder().setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build()
            )
            .setBufferSizeInBytes(maxOf(outMin, BLOCK * 2 * 4 * 2))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        var rec: AudioRecord? = null
        if (record) {
            val inMin = AudioRecord.getMinBufferSize(
                SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
            )
            rec = AudioRecord(
                MediaRecorder.AudioSource.MIC, SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, maxOf(inMin, SAMPLE_RATE)
            )
            if (rec.state != AudioRecord.STATE_INITIALIZED) {
                rec.release(); track.release()
                throw IllegalStateException("Couldn't open the microphone")
            }
        }

        running = true
        synchronized(recChunks) { recChunks.clear() }
        recorder = rec
        if (rec != null) {
            rec.startRecording()
            recThread = Thread({
                val buf = ShortArray(BLOCK)
                while (running) {
                    val n = rec.read(buf, 0, buf.size)
                    if (n < 0) break
                    if (n > 0) synchronized(recChunks) { recChunks.add(buf.copyOf(n)) }
                }
            }, "rec").apply { priority = Thread.MAX_PRIORITY; start() }
        }

        val autoEnd = !record || onEnd != null
        playThread = Thread({
            val out = FloatArray(BLOCK * 2)
            var frame = 0
            track.play()
            try {
                while (running) {
                    val m = mix
                    val total = m.maxOfOrNull { it.pcm.frames } ?: 0
                    if (autoEnd && frame >= total) break
                    mixer.render(out, m, frame, BLOCK)
                    var pk = 0f
                    for (v in out) { val a = if (v < 0f) -v else v; if (a > pk) pk = a }
                    _level.value = pk
                    if (track.write(out, 0, out.size, AudioTrack.WRITE_BLOCKING) < 0) break
                    frame += BLOCK
                    _positionMs.value = frame * 1000L / SAMPLE_RATE
                }
                if (running) {
                    // let the buffered tail play out
                    java.util.Arrays.fill(out, 0f)
                    repeat(4) { track.write(out, 0, out.size, AudioTrack.WRITE_BLOCKING) }
                }
            } finally {
                track.stop(); track.release()
            }
            if (running) {
                // natural end: playback-only stops itself; a recording waits for the caller's stop()
                if (!record) { running = false; _level.value = 0f }
                onEnd?.invoke()
            }
        }, "play").apply { priority = Thread.MAX_PRIORITY; start() }
    }

    /** Stops everything. Returns the recorded mono samples if a recording was running. */
    fun stop(): ShortArray? {
        running = false
        val self = Thread.currentThread()
        playThread?.takeIf { it != self }?.join(2000)
        _level.value = 0f
        recThread?.join(2000)
        playThread = null; recThread = null
        val rec = recorder ?: return null
        recorder = null
        try { rec.stop() } catch (_: Exception) {}
        rec.release()
        return synchronized(recChunks) {
            val total = recChunks.sumOf { it.size }
            val all = ShortArray(total)
            var p = 0
            for (c in recChunks) { c.copyInto(all, p); p += c.size }
            recChunks.clear()
            all
        }
    }

    companion object { const val BLOCK = 1024 }
}
