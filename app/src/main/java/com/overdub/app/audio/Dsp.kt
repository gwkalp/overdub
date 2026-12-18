package com.overdub.app.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** RBJ biquad, direct form I, independent state for 2 channels. */
class Biquad {
    private var b0 = 1.0; private var b1 = 0.0; private var b2 = 0.0
    private var a1 = 0.0; private var a2 = 0.0
    private val x1 = DoubleArray(2); private val x2 = DoubleArray(2)
    private val y1 = DoubleArray(2); private val y2 = DoubleArray(2)

    /** c = [b0, b1, b2, a1, a2], already normalized by a0. */
    fun set(c: DoubleArray) { b0 = c[0]; b1 = c[1]; b2 = c[2]; a1 = c[3]; a2 = c[4] }

    fun process(x: Float, ch: Int): Float {
        val y = b0 * x + b1 * x1[ch] + b2 * x2[ch] - a1 * y1[ch] - a2 * y2[ch]
        x2[ch] = x1[ch]; x1[ch] = x.toDouble()
        y2[ch] = y1[ch]; y1[ch] = if (kotlin.math.abs(y) < 1e-20) 0.0 else y
        return y.toFloat()
    }
}

private fun norm(b0: Double, b1: Double, b2: Double, a0: Double, a1: Double, a2: Double) =
    doubleArrayOf(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)

fun peaking(f: Double, q: Double, db: Double, sr: Int): DoubleArray {
    val a = 10.0.pow(db / 40); val w = 2 * PI * f / sr
    val alpha = sin(w) / (2 * q); val c = cos(w)
    return norm(1 + alpha * a, -2 * c, 1 - alpha * a, 1 + alpha / a, -2 * c, 1 - alpha / a)
}

fun lowShelf(f: Double, db: Double, sr: Int): DoubleArray {
    val a = 10.0.pow(db / 40); val w = 2 * PI * f / sr
    val c = cos(w); val k = 2 * sqrt(a) * sin(w) / 2 * sqrt(2.0)
    return norm(
        a * ((a + 1) - (a - 1) * c + k), 2 * a * ((a - 1) - (a + 1) * c), a * ((a + 1) - (a - 1) * c - k),
        (a + 1) + (a - 1) * c + k, -2 * ((a - 1) + (a + 1) * c), (a + 1) + (a - 1) * c - k,
    )
}

fun highShelf(f: Double, db: Double, sr: Int): DoubleArray {
    val a = 10.0.pow(db / 40); val w = 2 * PI * f / sr
    val c = cos(w); val k = 2 * sqrt(a) * sin(w) / 2 * sqrt(2.0)
    return norm(
        a * ((a + 1) + (a - 1) * c + k), -2 * a * ((a - 1) + (a + 1) * c), a * ((a + 1) + (a - 1) * c - k),
        (a + 1) - (a - 1) * c + k, 2 * ((a - 1) - (a + 1) * c), (a + 1) - (a - 1) * c - k,
    )
}

const val EQ_LOW_HZ = 200.0
const val EQ_MID_HZ = 1000.0
const val EQ_MID_Q = 0.9
const val EQ_HIGH_HZ = 4000.0
