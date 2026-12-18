package com.overdub.app.audio

import org.junit.Assert.*
import org.junit.Test

class PeaksTest {
    @Test fun peaks_bucketsMax() {
        val s = ShortArray(1000); s[10] = 16384; s[999] = -32768
        val p = computePeaks(PcmData(44100, 1, s), 10)
        assertEquals(10, p.size)
        assertEquals(0.5f, p[0], 1e-3f)
        assertEquals(1f, p[9], 1e-3f)
        assertEquals(0f, p[5], 0f)
    }

    @Test fun peaks_emptyPcm() {
        assertEquals(4, computePeaks(PcmData(44100, 2, ShortArray(0)), 4).size)
    }
}
