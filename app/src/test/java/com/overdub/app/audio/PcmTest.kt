package com.overdub.app.audio

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class PcmTest {
    private fun roundTrip(ch: Int) {
        val pcm = PcmData(44100, ch, ShortArray(ch * 100) { (it * 37 - 1500).toShort() })
        val f = File.createTempFile("pcmtest", ".wav")
        writeWav(f, pcm)
        val back = readWav(f)
        assertEquals(pcm.sampleRate, back.sampleRate)
        assertEquals(pcm.channels, back.channels)
        assertArrayEquals(pcm.samples, back.samples)
        assertEquals(100, back.frames)
    }

    @Test fun wav_roundTrip_mono() = roundTrip(1)
    @Test fun wav_roundTrip_stereo() = roundTrip(2)
}
