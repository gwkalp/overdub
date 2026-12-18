package com.overdub.app.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Drops the first [latencyMs] of a recording so it lines up with what was heard. */
fun trimLatency(samples: ShortArray, latencyMs: Int, sampleRate: Int): ShortArray {
    val drop = (latencyMs.toLong() * sampleRate / 1000).toInt()
    if (drop <= 0) return samples
    if (drop >= samples.size) return ShortArray(0)
    return samples.copyOfRange(drop, samples.size)
}

/** Mono click track: 6 clicks, first at 0.5 s, every 0.7 s; each 10 ms of 1 kHz sine at 0.9. */
fun clickTrack(sampleRate: Int): Pair<PcmData, List<Int>> {
    val starts = List(6) { (sampleRate * (0.5 + 0.7 * it)).toInt() }
    val clickLen = sampleRate / 100
    val total = starts.last() + sampleRate // 1 s tail
    val s = ShortArray(total)
    for (st in starts) for (i in 0 until clickLen) {
        s[st + i] = (0.9 * 32767 * sin(2 * PI * 1000 * i / sampleRate)).toInt().toShort()
    }
    return PcmData(sampleRate, 1, s) to starts
}

/** Median delay (ms) between scheduled clicks and their onsets in [recorded]; null if < 3 found. */
fun estimateLatencyMs(clickFrames: List<Int>, recorded: ShortArray, sampleRate: Int): Int? {
    val win = sampleRate * 600 / 1000
    val delays = mutableListOf<Int>()
    for (c in clickFrames) {
        if (c >= recorded.size) continue
        val end = minOf(c + win, recorded.size)
        var peak = 0
        for (i in c until end) peak = maxOf(peak, abs(recorded[i].toInt()))
        val threshold = maxOf(peak / 4, 1000)
        for (i in c until end) {
            if (abs(recorded[i].toInt()) >= threshold) { delays += i - c; break }
        }
    }
    if (delays.size < 3) return null
    delays.sort()
    return (delays[delays.size / 2].toLong() * 1000 / sampleRate).toInt()
}
