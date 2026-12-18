package com.overdub.app.audio

import org.junit.Assert.*
import org.junit.Test

class ReverbTest {
    private fun run(input: FloatArray): FloatArray {
        val r = Reverb(44100)
        val out = FloatArray(input.size * 2)
        var p = 0
        while (p < input.size) {
            val n = minOf(512, input.size - p)
            val o = FloatArray(n * 2)
            r.process(input.copyOfRange(p, p + n), o, n)
            o.copyInto(out, p * 2)
            p += n
        }
        return out
    }

    @Test fun reverb_impulseHasDecayingTail() {
        val inp = FloatArray(44100 * 3); inp[0] = 1f
        val out = run(inp)
        fun energy(a: Int, b: Int) = (a * 2 until b * 2).sumOf { (out[it] * out[it]).toDouble() }
        val early = energy(4410, 44100)
        val late = energy(44100 * 2, 44100 * 3)
        assertTrue("early=$early", early > 1e-6)
        assertTrue("late=$late early=$early", late < early)
        assertTrue(out.all { it.isFinite() })
    }

    @Test fun reverb_silenceInSilenceOut() {
        assertTrue(run(FloatArray(10000)).all { it == 0f })
    }
}
