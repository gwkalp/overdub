package com.overdub.app.audio

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteOrder

/** Mixes [tracks] offline and writes AAC-LC 128 kbps stereo 44.1 kHz .m4a to [out]. */
suspend fun exportM4a(tracks: List<TrackMix>, out: File, onProgress: (Float) -> Unit) =
    withContext(Dispatchers.Default) {
        out.parentFile?.mkdirs()
        out.delete()
        val totalFrames = tracks.maxOfOrNull { it.pcm.frames } ?: 0
        val fmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, SAMPLE_RATE, 2).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        codec.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()
        val muxer = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxTrack = -1
        val info = MediaCodec.BufferInfo()
        val block = 1024
        val mixBuf = FloatArray(block * 2)
        val pcm = ShortArray(block * 2)
        var pcmPos = 0
        var pcmLen = 0
        var frame = 0      // frames mixed
        var fed = 0L       // frames queued to the encoder
        var inDone = false
        var stalls = 0
        val mixer = Mixer(SAMPLE_RATE)
        try {
            while (true) {
                if (!inDone) {
                    val ii = codec.dequeueInputBuffer(10_000)
                    if (ii >= 0) {
                        if (pcmPos == pcmLen && frame < totalFrames) {
                            val n = minOf(block, totalFrames - frame)
                            mixer.render(mixBuf, tracks, frame, n)
                            for (i in 0 until n * 2) pcm[i] = (mixBuf[i] * 32767).toInt().toShort()
                            pcmPos = 0; pcmLen = n * 2
                            frame += n
                            onProgress(frame.toFloat() / totalFrames)
                        }
                        val ts = fed * 1_000_000L / SAMPLE_RATE
                        if (pcmPos == pcmLen) {
                            codec.queueInputBuffer(ii, 0, 0, ts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inDone = true
                        } else {
                            val buf = codec.getInputBuffer(ii)!!.order(ByteOrder.nativeOrder())
                            buf.clear()
                            val count = minOf(pcmLen - pcmPos, buf.capacity() / 2) and 1.inv()
                            buf.asShortBuffer().put(pcm, pcmPos, count)
                            pcmPos += count
                            fed += count / 2
                            codec.queueInputBuffer(ii, 0, count * 2, ts, 0)
                        }
                    }
                }
                val oi = codec.dequeueOutputBuffer(info, 10_000)
                if (oi == MediaCodec.INFO_TRY_AGAIN_LATER && inDone) {
                    if (++stalls > 300) throw IllegalStateException("kodlayıcı yanıt vermiyor")
                } else stalls = 0
                if (oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    muxTrack = muxer.addTrack(codec.outputFormat)
                    muxer.start()
                } else if (oi >= 0) {
                    val isConfig = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                    if (!isConfig && info.size > 0 && muxTrack >= 0) {
                        muxer.writeSampleData(muxTrack, codec.getOutputBuffer(oi)!!, info)
                    }
                    codec.releaseOutputBuffer(oi, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                }
            }
        } finally {
            runCatching { codec.stop() }; runCatching { codec.release() }
            if (muxTrack >= 0) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
        out
    }
