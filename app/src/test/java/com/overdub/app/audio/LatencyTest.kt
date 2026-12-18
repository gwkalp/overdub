package com.overdub.app.audio

import org.junit.Assert.*
import org.junit.Test
import java.util.Random

class LatencyTest {
    @Test fun trim_dropsLeadingSamples() {
        val s = ShortArray(44100) { (it % 30000).toShort() }
        val out = trimLatency(s, 100, 44100)
        assertEquals(39690, out.size)
        assertEquals(s[4410], out[0])
    }

    @Test fun trim_longerThanRecording_returnsEmpty() {
        assertEquals(0, trimLatency(ShortArray(1000), 500, 44100).size)
    }

    @Test fun estimate_syntheticDelay() {
        val (click, frames) = clickTrack(44100)
        assertEquals(6, frames.size)
        val delay = 44100 * 180 / 1000
        val rnd = Random(1)
        val rec = ShortArray(click.frames + 44100) { (rnd.nextGaussian() * 200).toInt().toShort() }
        for (i in 0 until click.frames) {
            val j = i + delay
            rec[j] = (rec[j] + click.samples[i] / 4).coerceIn(-32768, 32767).toShort()
        }
        val ms = estimateLatencyMs(frames, rec, 44100)
        assertNotNull(ms)
        assertTrue("got $ms", ms!! in 178..182)
    }

    @Test fun estimate_silence_returnsNull() {
        val (_, frames) = clickTrack(44100)
        assertNull(estimateLatencyMs(frames, ShortArray(44100 * 6), 44100))
    }
}
