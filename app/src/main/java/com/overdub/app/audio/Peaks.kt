package com.overdub.app.audio

import kotlin.math.abs

/** Max |sample| per bucket, 0..1, for waveform drawing. */
fun computePeaks(pcm: PcmData, buckets: Int = 512): FloatArray {
    val out = FloatArray(buckets)
    val frames = pcm.frames
    if (frames == 0) return out
    val ch = pcm.channels
    for (b in 0 until buckets) {
        val from = (b.toLong() * frames / buckets).toInt()
        val to = maxOf(from + 1, ((b + 1).toLong() * frames / buckets).toInt()).coerceAtMost(frames)
        var m = 0
        for (i in from * ch until to * ch) m = maxOf(m, abs(pcm.samples[i].toInt()))
        out[b] = minOf(1f, m / 32768f)
    }
    return out
}
