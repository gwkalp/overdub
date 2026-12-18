package com.overdub.app.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** volume 0..1.5, pan -1..1 */
class TrackMix(val pcm: PcmData, val volume: Float, val pan: Float, val muted: Boolean)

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
fun mixInto(out: FloatArray, tracks: List<TrackMix>, startFrame: Int, frames: Int) {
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
    for (i in 0 until frames * 2) out[i] = out[i].coerceIn(-1f, 1f)
}
