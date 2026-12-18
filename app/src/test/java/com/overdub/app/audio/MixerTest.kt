package com.overdub.app.audio

import org.junit.Assert.*
import org.junit.Test

class MixerTest {
    @Test fun panGains_center_equalPower() {
        val (l, r) = panGains(0f, 1)
        assertEquals(0.7071f, l, 1e-3f)
        assertEquals(0.7071f, r, 1e-3f)
    }

    @Test fun panGains_hardLeft() {
        val (ml, mr) = panGains(-1f, 1)
        assertEquals(1f, ml, 1e-4f); assertEquals(0f, mr, 1e-4f)
        val (sl, sr) = panGains(-1f, 2)
        assertEquals(1f, sl, 1e-4f); assertEquals(0f, sr, 1e-4f)
    }

    @Test fun mix_mutedTrackSilent() {
        val t = TrackMix(PcmData(44100, 1, ShortArray(100) { 10000 }), 1f, 0f, true)
        val out = FloatArray(200) { 0.5f }
        mixInto(out, listOf(t), 0, 100)
        assertTrue(out.all { it == 0f })
    }

    @Test fun mix_pastEnd_silent() {
        val t = TrackMix(PcmData(44100, 2, ShortArray(200) { 10000 }), 1f, 0f, false)
        val out = FloatArray(200)
        mixInto(out, listOf(t), 5000, 100)
        assertTrue(out.all { it == 0f })
    }

    @Test fun mix_monoCenter_value() {
        val t = TrackMix(PcmData(44100, 1, ShortArray(10) { 16384 }), 1f, 0f, false)
        val out = FloatArray(20)
        mixInto(out, listOf(t), 0, 10)
        assertEquals(0.5f * 0.7071f, out[0], 1e-3f)
        assertEquals(0.5f * 0.7071f, out[1], 1e-3f)
    }

    @Test fun mix_clampsSum() {
        val tracks = List(4) { TrackMix(PcmData(44100, 1, ShortArray(50) { Short.MAX_VALUE }), 1.5f, 0f, false) }
        val out = FloatArray(100)
        mixInto(out, tracks, 0, 50)
        assertTrue(out.all { it in -1f..1f })
        assertEquals(1f, out[0], 1e-6f)
    }
}
