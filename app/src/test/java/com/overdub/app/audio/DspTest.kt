package com.overdub.app.audio

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class DspTest {
    private fun gainAt(c: DoubleArray, freq: Double): Double {
        val bq = Biquad().apply { set(c) }
        var peak = 0.0
        val n = 44100
        for (i in 0 until n) {
            val y = bq.process(sin(2 * PI * freq * i / 44100).toFloat(), 0)
            if (i > n / 2) peak = maxOf(peak, abs(y.toDouble()))
        }
        return peak
    }

    @Test fun biquad_flat_identity() {
        assertEquals(1.0, gainAt(lowShelf(200.0, 0.0, 44100), 100.0), 1e-3)
        assertEquals(1.0, gainAt(peaking(1000.0, 0.9, 0.0, 44100), 1000.0), 1e-3)
    }

    @Test fun lowShelf_boostsLowOnly() {
        val c = lowShelf(200.0, 12.0, 44100)
        assertEquals(3.98, gainAt(c, 30.0), 0.6)
        assertEquals(1.0, gainAt(c, 10000.0), 0.15)
    }

    @Test fun highShelf_cutsHighOnly() {
        val c = highShelf(4000.0, -12.0, 44100)
        assertEquals(0.25, gainAt(c, 15000.0), 0.05)
        assertEquals(1.0, gainAt(c, 100.0), 0.1)
    }

    @Test fun peaking_boostsCenter() {
        val c = peaking(1000.0, 0.9, 12.0, 44100)
        assertEquals(3.98, gainAt(c, 1000.0), 0.2)
        assertEquals(1.0, gainAt(c, 50.0), 0.1)
    }
}
