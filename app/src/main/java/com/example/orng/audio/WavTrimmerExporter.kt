package com.example.orng.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteOrder

object WavTrimmerExporter {

    suspend fun exportTrimmedWav(
        context: Context,
        sourceUri: Uri,
        destUri: Uri,
        startMs: Long,
        endMs: Long
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val clampedEnd = endMs.coerceAtLeast(startMs + 500L)
            val pcmBytes = decodeRegionToPcm(context, sourceUri, startMs, clampedEnd)
            val (pcm, sampleRate, channels) = pcmBytes
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                val dataLen = pcm.size
                val header = buildWavHeader(dataLen, sampleRate, channels, 16)
                out.write(header)
                out.write(pcm)
            } ?: error("Cannot open export destination")
            val sec = ((clampedEnd - startMs) / 1000f)
            String.format("Exported %.1fs WAV clip (%d Hz)", sec, sampleRate)
        }
    }

    private data class DecodedPcm(val bytes: ByteArray, val sampleRate: Int, val channels: Int)

    private fun decodeRegionToPcm(
        context: Context,
        uri: Uri,
        startMs: Long,
        endMs: Long
    ): DecodedPcm {
        val extractor = MediaExtractor()
        extractor.setDataSource(context, uri, null)
        var trackIndex = -1
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val fmt = extractor.getTrackFormat(i)
            val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
            if (mime.startsWith("audio/")) {
                trackIndex = i
                format = fmt
                break
            }
        }
        require(trackIndex >= 0 && format != null) { "No audio track found" }
        extractor.selectTrack(trackIndex)
        extractor.seekTo(startMs * 1000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

        val mime = format.getString(MediaFormat.KEY_MIME)!!
        val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        val channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

        if (mime == "audio/raw") {
            val out = ByteArrayOutputStream()
            val buf = java.nio.ByteBuffer.allocate(65536).order(ByteOrder.LITTLE_ENDIAN)
            while (true) {
                val ptsMs = extractor.sampleTime / 1000L
                if (ptsMs > endMs) break
                val read = extractor.readSampleData(buf, 0)
                if (read < 0) break
                if (ptsMs >= startMs) {
                    val arr = ByteArray(read)
                    buf.get(arr)
                    out.write(arr)
                }
                buf.clear()
                if (!extractor.advance()) break
            }
            extractor.release()
            return DecodedPcm(out.toByteArray(), sampleRate, channels)
        }

        val codec = MediaCodec.createDecoderByType(mime)
        codec.configure(format, null, null, 0)
        codec.start()

        val out = ByteArrayOutputStream()
        val info = MediaCodec.BufferInfo()
        var inputDone = false
        var outputDone = false

        while (!outputDone) {
            if (!inputDone) {
                val inIdx = codec.dequeueInputBuffer(10_000)
                if (inIdx >= 0) {
                    val inBuf = codec.getInputBuffer(inIdx)!!
                    val size = extractor.readSampleData(inBuf, 0)
                    val ptsUs = extractor.sampleTime
                    if (size < 0 || ptsUs / 1000L > endMs) {
                        codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inputDone = true
                    } else {
                        codec.queueInputBuffer(inIdx, 0, size, ptsUs, 0)
                        extractor.advance()
                    }
                }
            }
            val outIdx = codec.dequeueOutputBuffer(info, 10_000)
            if (outIdx >= 0) {
                if (info.size > 0 && info.presentationTimeUs / 1000L >= startMs) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null) {
                        val chunk = ByteArray(info.size)
                        outBuf.position(info.offset)
                        outBuf.get(chunk)
                        out.write(chunk)
                    }
                }
                codec.releaseOutputBuffer(outIdx, false)
                if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    outputDone = true
                }
            }
        }
        codec.stop()
        codec.release()
        extractor.release()
        return DecodedPcm(out.toByteArray(), sampleRate, channels)
    }

    private fun buildWavHeader(dataLen: Int, sampleRate: Int, channels: Int, bitsPerSample: Int): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val totalLen = dataLen + 36
        val b = ByteArray(44)
        "RIFF".toByteArray().copyInto(b, 0)
        writeIntLE(b, 4, totalLen)
        "WAVEfmt ".toByteArray().copyInto(b, 8)
        writeIntLE(b, 16, 16)
        writeShortLE(b, 20, 1)
        writeShortLE(b, 22, channels)
        writeIntLE(b, 24, sampleRate)
        writeIntLE(b, 28, byteRate)
        writeShortLE(b, 32, blockAlign)
        writeShortLE(b, 34, bitsPerSample)
        "data".toByteArray().copyInto(b, 36)
        writeIntLE(b, 40, dataLen)
        return b
    }

    private fun writeIntLE(b: ByteArray, offset: Int, v: Int) {
        b[offset] = (v and 0xFF).toByte()
        b[offset + 1] = ((v shr 8) and 0xFF).toByte()
        b[offset + 2] = ((v shr 16) and 0xFF).toByte()
        b[offset + 3] = ((v shr 24) and 0xFF).toByte()
    }

    private fun writeShortLE(b: ByteArray, offset: Int, v: Int) {
        b[offset] = (v and 0xFF).toByte()
        b[offset + 1] = ((v shr 8) and 0xFF).toByte()
    }
}
