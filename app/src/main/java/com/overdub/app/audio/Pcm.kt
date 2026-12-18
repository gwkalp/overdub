package com.overdub.app.audio

import java.io.DataInputStream
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

const val SAMPLE_RATE = 44100

/** Interleaved 16-bit PCM. */
class PcmData(val sampleRate: Int, val channels: Int, val samples: ShortArray) {
    val frames: Int get() = samples.size / channels
}

fun writeWav(file: File, pcm: PcmData) {
    val dataLen = pcm.samples.size * 2
    val hdr = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
    hdr.put("RIFF".toByteArray()).putInt(36 + dataLen).put("WAVE".toByteArray())
    hdr.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(pcm.channels.toShort())
    hdr.putInt(pcm.sampleRate).putInt(pcm.sampleRate * pcm.channels * 2)
    hdr.putShort((pcm.channels * 2).toShort()).putShort(16)
    hdr.put("data".toByteArray()).putInt(dataLen)
    file.parentFile?.mkdirs()
    file.outputStream().buffered(1 shl 16).use { os ->
        os.write(hdr.array())
        val chunk = ByteBuffer.allocate(1 shl 16).order(ByteOrder.LITTLE_ENDIAN)
        var i = 0
        while (i < pcm.samples.size) {
            val n = minOf(chunk.capacity() / 2, pcm.samples.size - i)
            chunk.clear()
            chunk.asShortBuffer().put(pcm.samples, i, n)
            os.write(chunk.array(), 0, n * 2)
            i += n
        }
    }
}

fun readWav(file: File): PcmData {
    val bytes = file.readBytes()
    val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    if (bytes.size < 12 || String(bytes, 0, 4) != "RIFF" || String(bytes, 8, 4) != "WAVE")
        throw IOException("not a WAV file")
    var pos = 12
    var channels = 1
    var rate = SAMPLE_RATE
    while (pos + 8 <= bytes.size) {
        val id = String(bytes, pos, 4)
        val len = bb.getInt(pos + 4)
        val body = pos + 8
        if (id == "fmt ") {
            channels = bb.getShort(body + 2).toInt()
            rate = bb.getInt(body + 4)
        } else if (id == "data") {
            val n = minOf(len, bytes.size - body) / 2
            val s = ShortArray(n)
            bb.position(body)
            bb.asShortBuffer().get(s)
            return PcmData(rate, channels, s)
        }
        pos = body + len + (len and 1)
    }
    throw IOException("no data chunk")
}
