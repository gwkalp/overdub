package com.overdub.app.audio

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import java.nio.ByteOrder

/** Decodes any audio file Android can read into 44.1 kHz 16-bit PCM (mono or stereo). Null on failure. */
fun decodeToPcm(context: Context, uri: Uri): PcmData? {
    val ex = MediaExtractor()
    var codec: MediaCodec? = null
    try {
        ex.setDataSource(context, uri, null)
        val idx = (0 until ex.trackCount).firstOrNull {
            ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
        } ?: return null
        ex.selectTrack(idx)
        val inFmt = ex.getTrackFormat(idx)
        codec = MediaCodec.createDecoderByType(inFmt.getString(MediaFormat.KEY_MIME)!!)
        codec.configure(inFmt, null, null, 0)
        codec.start()

        var srcCh = inFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        var rate = inFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        var isFloat = false
        val outCh = { minOf(srcCh, 2) }
        var out = ShortArray(1 shl 20)
        var n = 0
        val info = MediaCodec.BufferInfo()
        var inDone = false
        while (true) {
            if (!inDone) {
                val ii = codec.dequeueInputBuffer(10_000)
                if (ii >= 0) {
                    val buf = codec.getInputBuffer(ii)!!
                    val size = ex.readSampleData(buf, 0)
                    if (size < 0) {
                        codec.queueInputBuffer(ii, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inDone = true
                    } else {
                        codec.queueInputBuffer(ii, 0, size, ex.sampleTime, 0)
                        ex.advance()
                    }
                }
            }
            val oi = codec.dequeueOutputBuffer(info, 10_000)
            if (oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                val f = codec.outputFormat
                srcCh = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                isFloat = f.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                    f.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT
            } else if (oi >= 0) {
                val buf = codec.getOutputBuffer(oi)!!.order(ByteOrder.nativeOrder())
                buf.position(info.offset); buf.limit(info.offset + info.size)
                val oc = outCh()
                val frames = if (isFloat) info.size / 4 / srcCh else info.size / 2 / srcCh
                if (n + frames * oc > out.size) out = out.copyOf(maxOf(out.size * 2, n + frames * oc))
                if (isFloat) {
                    val fb = buf.asFloatBuffer()
                    for (f in 0 until frames) for (c in 0 until oc)
                        out[n++] = (fb.get(f * srcCh + c).coerceIn(-1f, 1f) * 32767).toInt().toShort()
                } else {
                    val sb = buf.asShortBuffer()
                    for (f in 0 until frames) for (c in 0 until oc) out[n++] = sb.get(f * srcCh + c)
                }
                codec.releaseOutputBuffer(oi, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
            }
        }
        if (n == 0) return null
        return resample(PcmData(rate, outCh(), out.copyOf(n)), SAMPLE_RATE)
    } catch (e: Exception) {
        return null
    } finally {
        try { codec?.stop() } catch (_: Exception) {}
        codec?.release()
        ex.release()
    }
}
