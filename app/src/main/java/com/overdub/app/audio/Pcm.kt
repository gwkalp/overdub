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

fun readWav(file: File): PcmData = java.io.RandomAccessFile(file, "r").use { raf ->
    val size = raf.length()
    val hdr = ByteArray(12)
    if (size < 12) throw IOException("not a WAV file")
    raf.readFully(hdr)
    if (String(hdr, 0, 4) != "RIFF" || String(hdr, 8, 4) != "WAVE") throw IOException("not a WAV file")
    var pos = 12L
    var channels = 1
    var rate = SAMPLE_RATE
    val ch = ByteArray(8)
    while (pos + 8 <= size) {
        raf.seek(pos); raf.readFully(ch)
        val cb = ByteBuffer.wrap(ch).order(ByteOrder.LITTLE_ENDIAN)
        val id = String(ch, 0, 4)
        val len = cb.getInt(4).toLong() and 0xFFFFFFFFL
        val body = pos + 8
        if (id == "fmt ") {
            val f = ByteArray(8); raf.seek(body); raf.readFully(f)
            val fb = ByteBuffer.wrap(f).order(ByteOrder.LITTLE_ENDIAN)
            channels = fb.getShort(2).toInt()
            rate = fb.getInt(4)
        } else if (id == "data") {
            val n = (minOf(len, size - body) / 2).toInt()
            val s = ShortArray(n)
            raf.channel.map(java.nio.channels.FileChannel.MapMode.READ_ONLY, body, n * 2L)
                .order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(s)
            return@use PcmData(rate, channels, s)
        }
        pos = body + len + (len and 1)
    }
    throw IOException("no data chunk")
}
