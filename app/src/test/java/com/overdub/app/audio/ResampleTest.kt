package com.overdub.app.audio

import org.junit.Assert.*
import org.junit.Test

class ResampleTest {
    @Test fun resample_48kTo44k_preservesDuration() {
        val src = PcmData(48000, 2, ShortArray(48000 * 2) { (it % 1000).toShort() })
        val out = resample(src, 44100)
        assertEquals(44100, out.sampleRate)
        assertEquals(2, out.channels)
        assertTrue(Math.abs(out.frames - 44100) <= 1)
    }

    @Test fun resample_sameRate_identity() {
        val src = PcmData(44100, 1, ShortArray(10) { it.toShort() })
        assertArrayEquals(src.samples, resample(src, 44100).samples)
    }
}
