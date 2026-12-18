package com.overdub.app.audio

import kotlin.math.abs

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** volume 0..1.5, pan -1..1, eq dB -12..12, reverb send 0..1 */
class TrackMix(
    val pcm: PcmData,
    val volume: Float,
    val pan: Float,
    val muted: Boolean,
    val id: String = "",
    val eqLow: Float = 0f,
    val eqMid: Float = 0f,
    val eqHigh: Float = 0f,
    val reverb: Float = 0f,
)

/** Mono: constant-power pan. Stereo: balance. */
fun panGains(pan: Float, channels: Int): Pair<Float, Float> {
    val p = pan.coerceIn(-1f, 1f)
    return if (channels == 1) {
        val a = (p + 1f) * (PI / 4).toFloat()
        cos(a) to sin(a)
    } else {
        minOf(1f, 1f - p) to minOf(1f, 1f + p)
    }
}

/** Mixes [frames] frames starting at [startFrame] into interleaved stereo [out], clamped to [-1,1]. */
fun mixInto(out: FloatArray, tracks: List<TrackMix>, startFrame: Int, frames: Int, clamp: Boolean = true) {
    java.util.Arrays.fill(out, 0, frames * 2, 0f)
    for (t in tracks) {
        if (t.muted) continue
        val pcm = t.pcm
        val avail = pcm.frames - startFrame
        if (avail <= 0) continue
        val n = minOf(frames, avail)
        val (gl, gr) = panGains(t.pan, pcm.channels)
        val l = gl * t.volume / 32768f
        val r = gr * t.volume / 32768f
        val s = pcm.samples
        if (pcm.channels == 1) {
            for (i in 0 until n) {
                val v = s[startFrame + i].toFloat()
                out[2 * i] += v * l
                out[2 * i + 1] += v * r
            }
        } else {
            val ch = pcm.channels
            for (i in 0 until n) {
                val base = (startFrame + i) * ch
                out[2 * i] += s[base] * l
                out[2 * i + 1] += s[base + 1] * r
            }
        }
    }
    if (clamp) for (i in 0 until frames * 2) out[i] = out[i].coerceIn(-1f, 1f)
}

/** Stateful mixer: per-track 3-band EQ, shared reverb send bus, master clamp. */
class Mixer(private val sr: Int) {
    private class State {
        val bands = Array(3) { Biquad() }
        var params = floatArrayOf(Float.NaN, Float.NaN, Float.NaN)
    }
    private val states = HashMap<String, State>()
    private var reverb = Reverb(sr)
    private var tmp = FloatArray(0)
    private var bus = FloatArray(0)

    fun reset() { states.clear(); reverb = Reverb(sr) }

    internal fun stateIds(): Set<String> = states.keys.toSet()

    fun render(out: FloatArray, tracks: List<TrackMix>, startFrame: Int, frames: Int) {
        if (tmp.size < frames * 2) { tmp = FloatArray(frames * 2); bus = FloatArray(frames) }
        java.util.Arrays.fill(out, 0, frames * 2, 0f)
        java.util.Arrays.fill(bus, 0, frames, 0f)
        states.keys.retainAll(tracks.map { it.id }.toSet())
        for (t in tracks) {
            val st = states.getOrPut(t.id) { State() }
            if (t.muted || t.pcm.frames <= startFrame) continue
            mixInto(tmp, listOf(TrackMix(t.pcm, t.volume, t.pan, false)), startFrame, frames, clamp = false)
            if (t.eqLow != 0f || t.eqMid != 0f || t.eqHigh != 0f) {
                val p = floatArrayOf(t.eqLow, t.eqMid, t.eqHigh)
                if (!p.contentEquals(st.params)) {
                    st.bands[0].set(lowShelf(EQ_LOW_HZ, t.eqLow.toDouble(), sr))
                    st.bands[1].set(peaking(EQ_MID_HZ, EQ_MID_Q, t.eqMid.toDouble(), sr))
                    st.bands[2].set(highShelf(EQ_HIGH_HZ, t.eqHigh.toDouble(), sr))
                    st.params = p
                }
                for (i in 0 until frames * 2) {
                    var v = tmp[i]; val ch = i and 1
                    for (b in st.bands) v = b.process(v, ch)
                    tmp[i] = v
                }
            }
            for (i in 0 until frames * 2) out[i] += tmp[i]
            if (t.reverb > 0f) {
                val g = t.reverb * 0.2f
                for (i in 0 until frames) bus[i] += (tmp[2 * i] + tmp[2 * i + 1]) * g
            }
        }
        reverb.process(bus, out, frames)
        for (i in 0 until frames * 2) {
            val v = out[i]
            out[i] = if (v.isNaN()) 0f else softClip(v)
        }
    }
}

/** Linear up to ±0.5, then a smooth knee that approaches but never reaches ±1. */
fun softClip(x: Float): Float {
    val a = abs(x)
    if (a <= 0.5f) return x
    val d = (a - 0.5f) / 0.5f
    val y = 0.5f + 0.5f * d / (1f + d)
    return if (x < 0f) -y else y
}
