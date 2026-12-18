package com.overdub.app.audio

/** Linear-interpolation resampling. */
fun resample(pcm: PcmData, toRate: Int): PcmData {
    if (pcm.sampleRate == toRate || pcm.frames == 0) return PcmData(toRate, pcm.channels, pcm.samples)
    val ch = pcm.channels
    val outFrames = (pcm.frames.toLong() * toRate / pcm.sampleRate).toInt()
    val out = ShortArray(outFrames * ch)
    val step = pcm.sampleRate.toDouble() / toRate
    val last = pcm.frames - 1
    for (i in 0 until outFrames) {
        val pos = i * step
        val i0 = minOf(pos.toInt(), last)
        val i1 = minOf(i0 + 1, last)
        val f = (pos - i0).toFloat()
        for (c in 0 until ch) {
            val a = pcm.samples[i0 * ch + c]
            val b = pcm.samples[i1 * ch + c]
            out[i * ch + c] = (a + (b - a) * f).toInt().toShort()
        }
    }
    return PcmData(toRate, ch, out)
}
