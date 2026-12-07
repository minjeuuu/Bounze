package com.example.orng.lyrics

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class LocalVocalOffsetScanResult(
    val offsetMs: Long,
    val confidence: Float,
    val zeroScore: Float,
    val peakScore: Float,
    val isSignificantShift: Boolean,
    val isConfirmedZeroLock: Boolean = false
)

/**
 * Full-Span Offline Acoustic Vocal-to-LRC Offset Scanner for Local & Downloaded Audio Files.
 *
 * Why this exists:
 * Real-time vocal sync only hears audio as it plays, so if a local MP3/FLAC/M4A file has an LRC
 * that is 5s–30s too early or too late (e.g. album version vs. music video rip, silent intro, or
 * mis-timed LRC download), real-time tracking has to wait for phrases to pass.
 *
 * This scanner asynchronously decodes up to the first ~82 seconds of the local file via hardware
 * [MediaExtractor] + [MediaCodec], isolates the center-panned human vocal band (320 Hz – 3,100 Hz
 * IIR biquad bandpass on Mid `(L+R)/2` with stereo Side `|L-R|` instrument suppression), and runs a
 * full-span normalized cross-correlation (vocal activity + vocal onset + silence pauses) against
 * [SongVocalFingerprint] across [-30,000 ms .. +45,000 ms] with parabolic sub-bucket interpolation
 *
 * Result: Instant, millisecond-accurate lyric alignment from 0:00 on local & offline tracks.
 */
object LocalTrackVocalOffsetScanner {

    private const val BUCKET_MS = 100L
    private const val MAX_SCAN_DURATION_MS = 115_000L
    private const val MIN_SCAN_DURATION_MS = 12_000L
    private const val MAX_CACHE_ENTRIES = 128

    private val resultCache = ConcurrentHashMap<String, LocalVocalOffsetScanResult>()

    fun isLocalAudioUri(uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        val lower = uriString.trim().lowercase()
        return lower.startsWith("content://") || lower.startsWith("file://") || uriString.startsWith("/")
    }

    suspend fun scanExactOffset(
        context: Context,
        trackId: String,
        uriString: String?,
        parsedLyrics: ParsedLyrics
    ): LocalVocalOffsetScanResult? = withContext(Dispatchers.IO) {
        if (trackId.isBlank() || !isLocalAudioUri(uriString)) return@withContext null
        if (!parsedLyrics.isSynced || parsedLyrics.lines.size < 4) return@withContext null

        val lrcSig = parsedLyrics.lines.size * 31 +
            (parsedLyrics.lines.firstOrNull()?.timestampMs?.hashCode() ?: 0) * 17 +
            (parsedLyrics.lines.lastOrNull()?.timestampMs?.hashCode() ?: 0) +
            parsedLyrics.embeddedOffsetMs.hashCode()
        val cacheKey = "$trackId|$lrcSig"
        resultCache[cacheKey]?.let { return@withContext it }

        val scanned = runCatching {
            val acoustic = decodeVocalEnvelope(context, uriString!!) ?: return@runCatching null
            if (acoustic.vocal.size < 120) return@runCatching null
            correlateAgainstLyrics(acoustic, parsedLyrics)
        }.getOrNull()

        if (scanned != null) {
            if (resultCache.size >= MAX_CACHE_ENTRIES) resultCache.clear()
            resultCache[cacheKey] = scanned
        }
        scanned
    }

    private data class DecodedVocalEnvelope(
        val vocal: FloatArray,
        val onset: FloatArray,
        val silence: FloatArray
    )

    /**
     * Decodes up to [MAX_SCAN_DURATION_MS] of local audio into 100ms vocal-prominence buckets
     * using a center-channel (Mid minus Side) 320–3100 Hz IIR bandpass filter.
     */
    private fun decodeVocalEnvelope(
        context: Context,
        uriString: String
    ): DecodedVocalEnvelope? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            val uri = if (uriString.startsWith("/")) Uri.fromFile(File(uriString)) else Uri.parse(uriString)
            extractor.setDataSource(context, uri, null)

            var audioTrackIdx = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIdx = i
                    format = fmt
                    break
                }
            }
            if (audioTrackIdx < 0 || format == null) return null
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else 0L
            if (durationUs > 0L && durationUs < MIN_SCAN_DURATION_MS * 1000L) return null

            var sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else 44_100
            var channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 2

            extractor.selectTrack(audioTrackIdx)
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val targetScanMs = if (durationUs > 0L) {
                min(90_000L, durationUs / 1000L)
            } else {
                90_000L
            }
            val totalBuckets = (targetScanMs / BUCKET_MS).toInt().coerceIn(120, 900)
            var pcmEncoding = android.media.AudioFormat.ENCODING_PCM_16BIT
            var firstPtsMs = -1L
            val bucketEnergySum = DoubleArray(totalBuckets)
            val bucketSideSum = DoubleArray(totalBuckets)
            val bucketFullSum = DoubleArray(totalBuckets)
            val bucketCounts = IntArray(totalBuckets)

            // 2nd-order Biquad Bandpass centered on human lead vocal formants (~1150 Hz, Q = 0.72 -> ~340–3200 Hz)
            // IMPORTANT: Always design biquad at the exact decimated sample rate (sampleRate / stride) so the vocal band never shifts 2x
            var b0 = 0.0; var b1 = 0.0; var b2 = 0.0; var a1 = 0.0; var a2 = 0.0
            var decStride = if (sampleRate >= 40_000) 2 else 1
            fun configureBiquad(sr: Int) {
                decStride = if (sr >= 40_000) 2 else 1
                val effSr = (sr.coerceIn(8_000, 192_000) / decStride).toDouble()
                val f0 = 1150.0.coerceAtMost(effSr * 0.35)
                val q = 0.72
                val w0 = 2.0 * PI * f0 / effSr
                val alpha = sin(w0) / (2.0 * q)
                val a0 = 1.0 + alpha
                b0 = alpha / a0
                b1 = 0.0
                b2 = -alpha / a0
                a1 = (-2.0 * cos(w0)) / a0
                a2 = (1.0 - alpha) / a0
            }
            configureBiquad(sampleRate)

            // Separate biquad filter states for Mid (vocal) and Side (stereo instruments)
            var mx1 = 0.0; var mx2 = 0.0; var my1 = 0.0; var my2 = 0.0
            var sx1 = 0.0; var sx2 = 0.0; var sy1 = 0.0; var sy2 = 0.0

            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var decodedFrameIndex = 0L
            var idleSpins = 0
            val maxWallDeadline = System.currentTimeMillis() + 3_600L

            while (!outputDone && System.currentTimeMillis() < maxWallDeadline) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(4_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        val sampleTimeUs = extractor.sampleTime
                        if (sampleTimeUs > (targetScanMs + 1_500L) * 1000L) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val read = if (inBuf != null) extractor.readSampleData(inBuf, 0) else -1
                            if (read > 0) {
                                codec.queueInputBuffer(inIdx, 0, read, sampleTimeUs.coerceAtLeast(0L), 0)
                                extractor.advance()
                            } else {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 4_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceIn(8_000, 192_000)
                            configureBiquad(sampleRate)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 8)
                        }
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N &&
                            outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)
                        ) {
                            pcmEncoding = outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        }
                    }
                    outIdx >= 0 -> {
                        idleSpins = 0
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            val ch = channelCount.coerceAtLeast(1)
                            val bytesPerSample = when (pcmEncoding) {
                                android.media.AudioFormat.ENCODING_PCM_FLOAT,
                                android.media.AudioFormat.ENCODING_PCM_32BIT -> 4
                                android.media.AudioFormat.ENCODING_PCM_24BIT_PACKED -> 3
                                else -> 2
                            }
                            val leBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN)
                            val frames = info.size / (ch * bytesPerSample)
                            val rawPtsMs = if (info.presentationTimeUs >= 0L) {
                                info.presentationTimeUs / 1000L
                            } else {
                                (decodedFrameIndex * 1000L) / sampleRate.coerceAtLeast(8_000)
                            }
                            if (firstPtsMs < 0L) firstPtsMs = rawPtsMs
                            val basePtsMs = if (firstPtsMs > 150L) (rawPtsMs - firstPtsMs).coerceAtLeast(0L) else rawPtsMs

                            fun readSampleNorm(frameIdx: Int, chIdx: Int): Double {
                                val bytePos = info.offset + (frameIdx * ch + chIdx) * bytesPerSample
                                if (bytePos + bytesPerSample > info.offset + info.size) return 0.0
                                return when (pcmEncoding) {
                                    android.media.AudioFormat.ENCODING_PCM_FLOAT ->
                                        leBuf.getFloat(bytePos).toDouble().coerceIn(-1.0, 1.0)
                                    android.media.AudioFormat.ENCODING_PCM_32BIT ->
                                        leBuf.getInt(bytePos) / 2147483648.0
                                    android.media.AudioFormat.ENCODING_PCM_24BIT_PACKED -> {
                                        val b0 = leBuf.get(bytePos).toInt() and 0xFF
                                        val b1 = leBuf.get(bytePos + 1).toInt() and 0xFF
                                        val b2 = leBuf.get(bytePos + 2).toInt()
                                        ((b2 shl 16) or (b1 shl 8) or b0) / 8388608.0
                                    }
                                    else -> leBuf.getShort(bytePos) / 32768.0
                                }
                            }

                            // Anti-aliased 2x boxcar decimation matched cleanly to decStride's biquad rate
                            val stride = decStride
                            var f = 0
                            while (f < frames) {
                                val mid: Double
                                val side: Double
                                if (stride == 2 && f + 1 < frames) {
                                    if (ch >= 2) {
                                        val l = (readSampleNorm(f, 0) + readSampleNorm(f + 1, 0)) * 0.5
                                        val r = (readSampleNorm(f, 1) + readSampleNorm(f + 1, 1)) * 0.5
                                        mid = (l + r) * 0.5
                                        side = (l - r) * 0.5
                                    } else {
                                        mid = (readSampleNorm(f, 0) + readSampleNorm(f + 1, 0)) * 0.5
                                        side = 0.0
                                    }
                                } else if (ch >= 2) {
                                    val l = readSampleNorm(f, 0)
                                    val r = readSampleNorm(f, 1)
                                    mid = (l + r) * 0.5
                                    side = (l - r) * 0.5
                                } else {
                                    mid = readSampleNorm(f, 0)
                                    side = 0.0
                                }

                                // Bandpass filter Mid & Side
                                val ym = b0 * mid + b1 * mx1 + b2 * mx2 - a1 * my1 - a2 * my2
                                mx2 = mx1; mx1 = mid; my2 = my1; my1 = ym

                                val ys = b0 * side + b1 * sx1 + b2 * sx2 - a1 * sy1 - a2 * sy2
                                sx2 = sx1; sx1 = side; sy2 = sy1; sy1 = ys

                                val ms = basePtsMs + (f * 1000L) / sampleRate.coerceAtLeast(8_000)
                                val bIdx = (ms / BUCKET_MS).toInt()
                                if (bIdx in 0 until totalBuckets) {
                                    bucketEnergySum[bIdx] += ym * ym
                                    bucketSideSum[bIdx] += ys * ys
                                    bucketFullSum[bIdx] += mid * mid
                                    bucketCounts[bIdx]++
                                }
                                f += stride
                            }
                            decodedFrameIndex += frames
                            if (basePtsMs >= targetScanMs) {
                                outputDone = true
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                    else -> {
                        if (++idleSpins > 80 && inputDone) break
                    }
                }
            }

            // Convert accumulated bucket energies into vocal-prominence envelope
            var validBuckets = totalBuckets
            while (validBuckets > 0 && bucketCounts[validBuckets - 1] == 0) {
                validBuckets--
            }
            if (validBuckets < 120) return null

            val rawVocal = FloatArray(validBuckets)
            for (i in 0 until validBuckets) {
                val c = bucketCounts[i]
                if (c > 0) {
                    val midBandRms = sqrt(bucketEnergySum[i] / c).toFloat()
                    val sideBandRms = sqrt(bucketSideSum[i] / c).toFloat()
                    val fullRms = sqrt(bucketFullSum[i] / c).toFloat().coerceAtLeast(0.001f)
                    // Center vocal isolation: reward center-panned vocal band energy and suppress wide stereo instruments & sub-bass drums
                    val centerIsolated = (midBandRms - sideBandRms * 0.58f).coerceAtLeast(midBandRms * 0.18f)
                    val vocalBandShare = (midBandRms / fullRms).coerceIn(0.15f, 1.35f)
                    rawVocal[i] = centerIsolated * (0.45f + 0.55f * vocalBandShare)
                }
            }

            // Smooth tiny 3-bucket median/moving average & normalize [0..1] using robust 96th percentile
            val smooth = FloatArray(validBuckets) { i ->
                val p = rawVocal[(i - 1).coerceAtLeast(0)]
                val c = rawVocal[i]
                val n = rawVocal[(i + 1).coerceAtMost(validBuckets - 1)]
                p * 0.22f + c * 0.56f + n * 0.22f
            }
            val sorted = smooth.copyOf().apply { sort() }
            val floor = sorted[(validBuckets * 0.10f).toInt().coerceIn(0, validBuckets - 1)]
            val ceil = sorted[(validBuckets * 0.96f).toInt().coerceIn(0, validBuckets - 1)]
            val span = (ceil - floor).coerceAtLeast(0.005f)

            val vocalNorm = FloatArray(validBuckets)
            val onsetNorm = FloatArray(validBuckets)
            val silenceNorm = FloatArray(validBuckets)
            var prev = 0f
            for (i in 0 until validBuckets) {
                val v = ((smooth[i] - floor) / span).coerceIn(0f, 1f)
                vocalNorm[i] = v
                onsetNorm[i] = (v - prev).coerceAtLeast(0f)
                silenceNorm[i] = if (v < 0.20f) 1f else 0f
                prev = v
            }
            return DecodedVocalEnvelope(vocalNorm, onsetNorm, silenceNorm)
        } catch (_: Throwable) {
            return null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    /**
     * Runs full-span normalized Pearson + onset + silence cross-correlation between the decoded
     * local audio vocal envelope and the LRC's [SongVocalFingerprint] across [-30s .. +45s].
     *
     * Sign convention matches [LrcParser.activeLineIndex]:
     * `effectiveLyricTime = audioPosMs + embeddedOffsetMs + userOffsetMs + autoOffsetMs`
     * So if a lyric at `t_lrc = 20s` is actually sung at `t_audio = 12s`, then `autoOffsetMs = +8000ms`
     */
    private fun correlateAgainstLyrics(
        acoustic: DecodedVocalEnvelope,
        parsedLyrics: ParsedLyrics
    ): LocalVocalOffsetScanResult? {
        val fp = SongVocalFingerprint.build(parsedLyrics, bucketMs = BUCKET_MS)
        val lrcAct = fp.activityProfile
        val lrcEnt = fp.entryProfile
        val lrcSil = fp.silenceProfile
        if (lrcAct.size < 80) return null

        val audLen = acoustic.vocal.size
        val embeddedBuckets = (parsedLyrics.embeddedOffsetMs / BUCKET_MS).toInt()
        val minLagBuckets = (-30_000L / BUCKET_MS).toInt() // -30.0s (lyrics way too early)
        val maxLagBuckets = (45_000L / BUCKET_MS).toInt()  // +45.0s (lyrics way too late)

        fun scoreLag(lagBuckets: Int): Float {
            // Lyric index `j = i + embeddedBuckets + lagBuckets` corresponds to audio bucket `i`
            val shift = embeddedBuckets + lagBuckets
            val iStart = max(0, -shift)
            val iEnd = min(audLen, lrcAct.size - shift)
            val overlap = iEnd - iStart
            if (overlap < 100) return -1f // Need at least 10 seconds of overlapping vocal timeline

            var aMean = 0.0
            var lMean = 0.0
            for (i in iStart until iEnd) {
                aMean += acoustic.vocal[i]
                lMean += lrcAct[i + shift]
            }
            aMean /= overlap
            lMean /= overlap

            var num = 0.0
            var aVar = 0.0
            var lVar = 0.0
            var onsetMatch = 0.0
            var silMatch = 0.0
            for (i in iStart until iEnd) {
                val da = acoustic.vocal[i] - aMean
                val dl = lrcAct[i + shift] - lMean
                num += da * dl
                aVar += da * da
                lVar += dl * dl
                onsetMatch += acoustic.onset[i] * lrcEnt[i + shift]
                silMatch += acoustic.silence[i] * lrcSil[i + shift]
            }
            val denom = sqrt(aVar * lVar)
            if (denom <= 1e-4) return -1f

            val pearson = (num / denom).toFloat()
            val onsetScore = (onsetMatch / overlap).toFloat().coerceIn(0f, 0.25f)
            val silScore = (silMatch / overlap).toFloat().coerceIn(0f, 0.35f)
            // Overlap confidence prevents short 10s edge overlaps from outscoring full 90s alignments
            val fullSpan = min(audLen, lrcAct.size).coerceAtLeast(100)
            val overlapWeight = (overlap.toFloat() / (fullSpan * 0.65f)).coerceIn(0.45f, 1.0f)
            val distPenalty = (abs(lagBuckets) * (BUCKET_MS / 1000f) * 0.0012f).coerceAtMost(0.035f)
            return ((pearson * 0.72f + onsetScore * 0.75f + silScore * 0.32f) * overlapWeight) - distPenalty
        }

        val totalLags = maxLagBuckets - minLagBuckets + 1
        // Detect first genuine sustained vocal onset bucket (used strictly to break close repeated-chorus ties)
        var firstAudioVocalBucket = -1
        var runSustained = 0
        for (i in 0 until audLen) {
            if (acoustic.vocal[i] >= 0.42f) {
                runSustained++
                if (runSustained >= 5) {
                    firstAudioVocalBucket = (i - 4).coerceAtLeast(0)
                    break
                }
            } else {
                runSustained = 0
            }
        }
        val firstLyricBucket = parsedLyrics.lines.firstOrNull { line ->
            val t = line.text.trim()
            t.isNotEmpty() && t != "♪" && !t.startsWith("[")
        }?.let { (it.timestampMs / BUCKET_MS).toInt() } ?: -1

        val scores = FloatArray(totalLags) { -1f }
        var bestIdx = -1
        var bestScore = -1f
        for (lag in minLagBuckets..maxLagBuckets) {
            val sc = scoreLag(lag)
            val idx = lag - minLagBuckets
            scores[idx] = sc
            if (sc > bestScore) {
                bestScore = sc
                bestIdx = idx
            }
        }
        if (bestIdx < 0 || bestScore < 0.22f) return null

        // Only apply first-vocal-entry bonus if a competing peak is within 0.045 of bestScore (repeated-chorus tie)
        if (firstAudioVocalBucket >= 0 && firstLyricBucket >= 0) {
            val zeroIdxCheck = (0 - minLagBuckets).coerceIn(0, scores.lastIndex)
            if (bestScore - scores[zeroIdxCheck] > 0.05f) {
                var tieBestIdx = bestIdx
                var tieBestScore = bestScore
                for (lag in minLagBuckets..maxLagBuckets) {
                    val idx = lag - minLagBuckets
                    if (bestScore - scores[idx] <= 0.045f) {
                        val predictedFirstLyric = firstAudioVocalBucket + embeddedBuckets + lag
                        val entryErrBuckets = abs(predictedFirstLyric - firstLyricBucket)
                        if (entryErrBuckets <= 5) {
                            val boosted = scores[idx] + (1f - entryErrBuckets / 6f) * 0.035f
                            if (boosted > tieBestScore) {
                                tieBestScore = boosted
                                tieBestIdx = idx
                            }
                        }
                    }
                }
                bestIdx = tieBestIdx
            }
        }

        val zeroIdx = (0 - minLagBuckets).coerceIn(0, scores.lastIndex)
        val zeroScore = scores[zeroIdx]
        val bestLagBuckets = bestIdx + minLagBuckets

        // Find strongest competing peak >= 1.5s away to ensure an unambiguous unique global match
        var secondPeak = -1f
        for (idx in scores.indices) {
            if (abs(idx - bestIdx) >= 15 && scores[idx] > secondPeak) {
                secondPeak = scores[idx]
            }
        }
        val peakMargin = bestScore - max(0f, secondPeak)
        val gainOverZero = bestScore - zeroScore

        // Parabolic sub-bucket interpolation for ~20ms precision
        val refinedLagBuckets = if (bestIdx in 1 until scores.lastIndex) {
            val sL = scores[bestIdx - 1]
            val sC = scores[bestIdx]
            val sR = scores[bestIdx + 1]
            val denom = (sL - 2f * sC + sR)
            val frac = if (abs(denom) > 1e-5f) (0.5f * (sL - sR) / denom).coerceIn(-0.5f, 0.5f) else 0f
            bestLagBuckets + frac
        } else {
            bestLagBuckets.toFloat()
        }
        val exactOffsetMs = (refinedLagBuckets * BUCKET_MS).toLong().coerceIn(-30_000L, 45_000L)

        // Two clean outcomes:
        // 1. Significant genuine shift: locks instantly at 0:00 (handles repetitive songs cleanly via first-vocal tie-breaker!).
        // 2. Confirmed 0ms lock: local LRC is already accurate -> lock to 0ms so real-time heuristics never falsely drift it
        val directOnsetDeltaMs = if (firstAudioVocalBucket >= 0 && firstLyricBucket >= 0) {
            ((firstLyricBucket - firstAudioVocalBucket - embeddedBuckets) * BUCKET_MS)
        } else 0L
        val isSignificant = abs(exactOffsetMs) >= 180L &&
            bestScore >= 0.18f &&
            gainOverZero >= 0.028f &&
            (peakMargin >= 0.014f || gainOverZero >= 0.07f)
        val useDirectOnsetFallback = !isSignificant &&
            abs(directOnsetDeltaMs) in 350L..24_000L &&
            zeroScore < 0.34f

        val isConfirmedZero = !isSignificant && zeroScore >= 0.24f && gainOverZero < 0.065f
        val finalOffsetMs = when {
            isSignificant -> exactOffsetMs
            useDirectOnsetFallback -> directOnsetDeltaMs
            else -> 0L
        }
        val confidence = ((bestScore - 0.16f) * 1.55f + peakMargin * 1.6f).coerceIn(0f, 1f)
        return LocalVocalOffsetScanResult(
            offsetMs = finalOffsetMs,
            confidence = confidence,
            zeroScore = zeroScore,
            peakScore = bestScore,
            isSignificantShift = isSignificant || useDirectOnsetFallback,
            isConfirmedZeroLock = isConfirmedZero
        )
    }
}
