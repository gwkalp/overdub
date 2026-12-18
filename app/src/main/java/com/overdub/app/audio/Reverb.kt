package com.overdub.app.audio

/** Simplified Freeverb (8 combs + 4 allpasses per side). */
class Reverb(private val sr: Int) {
    private class Comb(size: Int) {
        val buf = FloatArray(size); var idx = 0; var store = 0f
        fun process(x: Float, fb: Float, damp: Float): Float {
            val y = buf[idx]
            store = y * (1 - damp) + store * damp
            buf[idx] = x + store * fb
            if (++idx == buf.size) idx = 0
            return y
        }
    }
    private class Allpass(size: Int) {
        val buf = FloatArray(size); var idx = 0
        fun process(x: Float): Float {
            val b = buf[idx]
            buf[idx] = x + b * 0.5f
            if (++idx == buf.size) idx = 0
            return b - x
        }
    }

    private val combT = intArrayOf(1116, 1188, 1277, 1356, 1422, 1491, 1557, 1617)
    private val apT = intArrayOf(556, 441, 341, 225)
    private fun s(n: Int) = maxOf(1, n * sr / 44100)
    private val combsL = combT.map { Comb(s(it)) }
    private val combsR = combT.map { Comb(s(it + 23)) }
    private val apsL = apT.map { Allpass(s(it)) }
    private val apsR = apT.map { Allpass(s(it + 23)) }
    private val feedback = 0.8f * 0.28f + 0.7f
    private val damp = 0.5f * 0.4f

    /** Adds the wet signal of [inMono] to interleaved stereo [outStereo]. */
    fun process(inMono: FloatArray, outStereo: FloatArray, frames: Int) {
        for (i in 0 until frames) {
            val x = inMono[i] * 0.015f
            var l = 0f; var r = 0f
            for (c in combsL) l += c.process(x, feedback, damp)
            for (c in combsR) r += c.process(x, feedback, damp)
            for (a in apsL) l = a.process(l)
            for (a in apsR) r = a.process(r)
            outStereo[2 * i] += l
            outStereo[2 * i + 1] += r
        }
    }
}
