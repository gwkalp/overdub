package com.overdub.app

import com.overdub.app.audio.Mixer
import com.overdub.app.audio.PcmData
import com.overdub.app.audio.TrackMix
import com.overdub.app.audio.softClip
import com.overdub.app.data.Track
import com.overdub.app.data.loadTracks
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class SoftClipTest {
    @Test fun quietSignalPassesUnchanged() {
        for (x in listOf(-0.5f, -0.1f, 0f, 0.3f, 0.5f)) assertEquals(x, softClip(x), 1e-6f)
    }
    @Test fun loudSignalStaysBelowOneAndMonotonic() {
        var prev = -2f
        var x = -10f
        while (x <= 10f) {
            val y = softClip(x)
            assertTrue(abs(y) < 1f)
            assertTrue(y >= prev)
            prev = y; x += 0.01f
        }
    }
    @Test fun fullReverbOnLoudTrackIsNotHardClipped() {
        val sr = 44100
        val s = ShortArray(sr) { (sin(2 * PI * 110 * it / sr) * 0.9 * 32767).toInt().toShort() }
        val tracks = listOf(TrackMix(PcmData(sr, 1, s), 1.5f, 0f, false, "a", eqLow = 12f, reverb = 1f))
        val m = Mixer(sr)
        val out = FloatArray(2048)
        var f = 0
        while (f < sr) {
            m.render(out, tracks, f, 1024)
            for (v in out) assertTrue("hard clip at frame $f: $v", abs(v) < 0.999f)
            f += 1024
        }
    }
}

class LoadTracksTest {
    private fun t(id: String) = Track(id, "K$id", "$id.wav")
    @Test fun failedTrackIsKeptAndReported() {
        val r = loadTracks(listOf(t("1"), t("2"), t("3"))) { tr ->
            if (tr.id == "2") throw OutOfMemoryError() else PcmData(44100, 1, ShortArray(10))
        }
        assertEquals(listOf("1", "2", "3"), r.tracks.map { it.id })
        assertEquals(setOf("1", "3"), r.pcm.keys)
        assertEquals(listOf("K2"), r.failed)
    }
    @Test fun missingFileIsDropped() {
        val r = loadTracks(listOf(t("1"), t("2"))) { tr ->
            if (tr.id == "1") null else PcmData(44100, 1, ShortArray(10))
        }
        assertEquals(listOf("2"), r.tracks.map { it.id })
        assertTrue(r.failed.isEmpty())
    }
    @Test fun ioErrorKeepsTrack() {
        val r = loadTracks(listOf(t("1"))) { throw IOException("x") }
        assertEquals(1, r.tracks.size); assertEquals(listOf("K1"), r.failed)
    }
}
