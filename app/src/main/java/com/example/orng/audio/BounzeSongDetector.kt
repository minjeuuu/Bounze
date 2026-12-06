package com.example.orng.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaRecorder
import android.net.Uri
import androidx.core.content.ContextCompat
import com.example.orng.data.TrackEntity
import com.example.orng.lyrics.OnlineLyricsRepository
import com.example.orng.lyrics.OnlineLyricsResult
import com.example.orng.online.BounzeOnlineService
import com.example.orng.online.TrackCreditsInfo
import com.example.orng.online.YouTubeMusicService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

enum class DetectorAudioSource(val id: String, val label: String) {
    INTERNAL_STREAM("internal", "Playing Audio / Radio"),
    MICROPHONE("microphone", "Microphone (Room)")
}

enum class DetectorPhase(val label: String) {
    IDLE("READY TO LISTEN"),
    CAPTURING_AUDIO("LISTENING TO AUDIO..."),
    FINGERPRINTING("EXTRACTING SPECTRAL LANDMARKS..."),
    MATCHING("IDENTIFYING EXACT SONG..."),
    ENRICHING("FETCHING ARTWORK, CREDITS & LYRICS..."),
    MATCHED("SONG IDENTIFIED"),
    NO_MATCH("NO EXACT MATCH FOUND"),
    ERROR("DETECTOR ERROR")
}

data class SpectralLandmarkHash(
    val hash: Int,
    val anchorFrame: Int
)

data class AcousticFingerprint(
    val landmarks: List<SpectralLandmarkHash>,
    val chromagram: FloatArray,
    val estimatedBpm: Int,
    val peakRms: Float,
    val durationMs: Long,
    val estimatedKey: String = "C Major",
    val estimatedSnrDb: Float = 20f
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AcousticFingerprint) return false
        return landmarks == other.landmarks &&
            chromagram.contentEquals(other.chromagram) &&
            estimatedBpm == other.estimatedBpm &&
            estimatedKey == other.estimatedKey
    }

    override fun hashCode(): Int {
        var result = landmarks.hashCode()
        result = 31 * result + chromagram.contentHashCode()
        result = 31 * result + estimatedBpm
        result = 31 * result + estimatedKey.hashCode()
        return result
    }
}

data class DetectedSongResult(
    val title: String,
    val artist: String,
    val album: String = "Single",
    val releaseYear: Int = 2026,
    val genre: String = "Music",
    val artworkUrl: String = "",
    val isrc: String = "",
    val label: String = "",
    val composer: String = "",
    val producer: String = "",
    val confidencePercent: Int = 95,
    val matchSource: String = "Acoustic Fingerprint",
    val matchedLocalTrackId: String? = null,
    val youtubeVideoId: String? = null,
    val songLink: String = "",
    val isUnpublishedOrIndie: Boolean = false,
    val syncedLyrics: OnlineLyricsResult? = null,
    val fingerprint: AcousticFingerprint? = null,
    val detectedAtMs: Long = System.currentTimeMillis()
)

data class PcmAudioClip(
    val samples: FloatArray,
    val sampleRate: Int,
    val rmsLevel: Float,
    val snrDb: Float = 20f
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PcmAudioClip) return false
        return samples.contentEquals(other.samples) &&
            sampleRate == other.sampleRate &&
            rmsLevel == other.rmsLevel
    }

    override fun hashCode(): Int {
        var result = samples.contentHashCode()
        result = 31 * result + sampleRate
        result = 31 * result + rmsLevel.hashCode()
        return result
    }
}

/**
 * signal conditioning for acoustic recognition:
 * DC-offset removal
 * 85 Hz 1st-order high-pass rumble filter (removes mic handling, wind & AC hum)
 * 1st-order vocal/melodic pre-emphasis
 * Catmull-Rom cubic interpolation resampling
 * Peak-energy window extraction (skips silence/speech intros)
 * RMS Auto-Gain Control (AGC) normalization & SNR estimation
 */
object AcousticSignalConditioner {

    fun removeDcOffset(samples: FloatArray): FloatArray {
        if (samples.isEmpty()) return samples
        var sum = 0.0
        for (s in samples) sum += s
        val mean = (sum / samples.size).toFloat()
        if (abs(mean) < 1e-5f) return samples
        return FloatArray(samples.size) { samples[it] - mean }
    }

    /**
     * Room-noise rejecting vocal & melodic bandpass (260 Hz – 3,800 Hz):
     * Suppresses AC hum, crowd rumble, and phone mic hiss so melody & vocals cut cleanly through noisy environments.
     */
    fun applyVocalBandpass(samples: FloatArray, sampleRate: Int): FloatArray {
        if (samples.size < 4 || sampleRate <= 0) return samples
        val hpRc = 1.0 / (2.0 * PI * 260.0)
        val dt = 1.0 / sampleRate.toDouble()
        val hpAlpha = (hpRc / (hpRc + dt)).toFloat()
        val lpRc = 1.0 / (2.0 * PI * 3800.0)
        val lpAlpha = (dt / (lpRc + dt)).toFloat()

        val out = FloatArray(samples.size)
        var prevIn = samples[0]
        var hpY = 0f
        var lpY = 0f
        for (i in samples.indices) {
            val x = samples[i]
            hpY = hpAlpha * (hpY + x - prevIn)
            prevIn = x
            lpY += lpAlpha * (hpY - lpY)
            out[i] = lpY
        }
        return out
    }

    /**
     * Linear speed-ratio resampler to recover TikTok Sped-Up (ratio ~0.84) or Slowed+Reverb (ratio ~1.18) audio
     */
    fun resampleBySpeedRatio(samples: FloatArray, speedRatio: Float): FloatArray {
        if (samples.size < 8 || abs(speedRatio - 1.0f) < 0.02f) return samples
        val outLen = (samples.size / speedRatio).toInt().coerceIn(8, samples.size * 2)
        val out = FloatArray(outLen)
        val maxIdx = samples.size - 1
        for (i in 0 until outLen) {
            val pos = i * speedRatio
            val idx = pos.toInt().coerceIn(0, maxIdx - 1)
            val frac = pos - idx
            out[i] = samples[idx] * (1f - frac) + samples[idx + 1] * frac
        }
        return out
    }

    fun applyHighPassRumbleFilter(samples: FloatArray, sampleRate: Int, cutoffHz: Float = 85f): FloatArray {
        if (samples.size < 2) return samples
        val rc = (1.0 / (2.0 * PI * cutoffHz.coerceIn(20f, 300f))).toFloat()
        val dt = 1f / sampleRate.coerceAtLeast(8000).toFloat()
        val alpha = rc / (rc + dt)
        val out = FloatArray(samples.size)
        out[0] = samples[0]
        for (i in 1 until samples.size) {
            out[i] = (alpha * (out[i - 1] + samples[i] - samples[i - 1])).coerceIn(-1f, 1f)
        }
        return out
    }

    fun applyPreEmphasis(samples: FloatArray, coeff: Float = 0.93f): FloatArray {
        if (samples.size < 2) return samples
        val out = FloatArray(samples.size)
        out[0] = samples[0]
        for (i in 1 until samples.size) {
            out[i] = (samples[i] - coeff * samples[i - 1]).coerceIn(-1f, 1f)
        }
        return out
    }

    fun normalizeRmsAgc(samples: FloatArray, targetRms: Float = 0.19f, maxGain: Float = 14f): FloatArray {
        if (samples.isEmpty()) return samples
        var sumSq = 0.0
        for (s in samples) sumSq += s * s
        val currentRms = sqrt(sumSq / samples.size).toFloat()
        if (currentRms < 1e-5f) return samples
        val gain = (targetRms / currentRms).coerceIn(0.25f, maxGain)
        if (abs(gain - 1f) < 0.04f) return samples
        return FloatArray(samples.size) { i ->
            val boosted = samples[i] * gain
            if (boosted in -0.90f..0.90f) boosted else tanh(boosted.toDouble()).toFloat() * 0.96f
        }
    }

    fun estimateSnrDb(samples: FloatArray, frameSize: Int = 512): Float {
        if (samples.size < frameSize * 4) return 18f
        val frameCount = samples.size / frameSize
        val rmsValues = FloatArray(frameCount)
        for (f in 0 until frameCount) {
            val base = f * frameSize
            var sq = 0.0
            for (i in 0 until frameSize) {
                val v = samples[base + i].toDouble()
                sq += v * v
            }
            rmsValues[f] = sqrt(sq / frameSize).toFloat()
        }
        rmsValues.sort()
        val noiseFloor = rmsValues[(frameCount * 0.15f).toInt().coerceIn(0, frameCount - 1)].coerceAtLeast(1e-5f)
        val signalPeak = rmsValues[(frameCount * 0.90f).toInt().coerceIn(0, frameCount - 1)].coerceAtLeast(noiseFloor)
        return (20.0 * log10((signalPeak / noiseFloor).toDouble())).toFloat().coerceIn(0f, 60f)
    }

    fun extractHighestEnergyWindow(samples: FloatArray, windowSamples: Int): FloatArray {
        if (samples.size <= windowSamples || windowSamples <= 0) return samples
        val step = (windowSamples / 8).coerceAtLeast(256)
        var bestStart = 0
        var bestEnergy = -1.0
        var start = 0
        while (start + windowSamples <= samples.size) {
            var energy = 0.0
            for (i in start until (start + windowSamples) step 2) {
                val v = samples[i].toDouble()
                energy += v * v
            }
            if (energy > bestEnergy) {
                bestEnergy = energy
                bestStart = start
            }
            start += step
        }
        return samples.copyOfRange(bestStart, bestStart + windowSamples)
    }

    fun resampleCubic(input: FloatArray, srcRate: Int, dstRate: Int): FloatArray {
        if (srcRate == dstRate || input.isEmpty()) return input
        if (input.size < 4) return resampleLinear(input, srcRate, dstRate)
        val ratio = srcRate.toDouble() / dstRate.toDouble()
        val outLen = (input.size / ratio).toInt().coerceAtLeast(1)
        val out = FloatArray(outLen)
        val last = input.lastIndex
        for (i in 0 until outLen) {
            val pos = i * ratio
            val idx = pos.toInt().coerceIn(0, last)
            val t = (pos - idx).toFloat()
            val p0 = input[(idx - 1).coerceIn(0, last)]
            val p1 = input[idx]
            val p2 = input[(idx + 1).coerceIn(0, last)]
            val p3 = input[(idx + 2).coerceIn(0, last)]

            val a0 = -0.5f * p0 + 1.5f * p1 - 1.5f * p2 + 0.5f * p3
            val a1 = p0 - 2.5f * p1 + 2.0f * p2 - 0.5f * p3
            val a2 = -0.5f * p0 + 0.5f * p2
            val a3 = p1
            out[i] = (((a0 * t + a1) * t + a2) * t + a3).coerceIn(-1f, 1f)
        }
        return out
    }

    private fun resampleLinear(input: FloatArray, srcRate: Int, dstRate: Int): FloatArray {
        val ratio = srcRate.toDouble() / dstRate.toDouble()
        val outLen = (input.size / ratio).toInt().coerceAtLeast(1)
        val out = FloatArray(outLen)
        for (i in 0 until outLen) {
            val srcPos = i * ratio
            val idx0 = srcPos.toInt().coerceIn(0, input.lastIndex)
            val idx1 = (idx0 + 1).coerceIn(0, input.lastIndex)
            val frac = (srcPos - idx0).toFloat()
            out[i] = input[idx0] * (1f - frac) + input[idx1] * frac
        }
        return out
    }
}

/**
 * Lock-free circular PCM audio tap fed directly by OrngDspAudioProcessor.
 */
object AudioPcmTapBus {
    private const val CAPACITY = 48_000 * 14 // 14 seconds @ 48 kHz
    private val ring = FloatArray(CAPACITY)

    @Volatile
    private var writeCursor: Long = 0L

    @Volatile
    var currentSampleRate: Int = 44_100
        private set

    @Volatile
    var latestLevel: Float = 0f
        private set

    init {
        ensureRegistered()
    }

    /**
     * Explicitly attaches the internal PCM tap consumer to [OrngDspAudioProcessor].
     * Calling this during service startup ensures instant pre-roll audio on the very first scan.
     */
    fun ensureRegistered() {
        if (OrngDspAudioProcessor.pcmTapConsumer == null) {
            OrngDspAudioProcessor.pcmTapConsumer = ::pushMono
        }
    }

    fun pushMono(sample: Float, sampleRateHz: Int) {
        if (sampleRateHz > 0) currentSampleRate = sampleRateHz
        val idx = (writeCursor % CAPACITY).toInt()
        ring[idx] = sample
        writeCursor++
        val absVal = abs(sample)
        latestLevel = latestLevel * 0.94f + absVal * 0.06f
    }

    fun hasRecentSignal(minRms: Float = 0.003f): Boolean {
        val available = min(writeCursor, currentSampleRate.toLong()).toInt()
        if (available < 512) return false
        var sumSq = 0.0
        val start = writeCursor - available
        for (i in 0 until available step 4) {
            val s = ring[((start + i) % CAPACITY).toInt()].toDouble()
            sumSq += s * s
        }
        val rms = sqrt(sumSq / (available / 4.0)).toFloat()
        return rms >= minRms
    }

    suspend fun captureInternalClip(
        durationMs: Long = 6_000L,
        targetRate: Int = 16_000,
        onLevelUpdate: (Float, Float) -> Unit = { _, _ -> }
    ): PcmAudioClip? = withContext(Dispatchers.Default) {
        val srcRate = currentSampleRate.coerceIn(8_000, 192_000)
        val preRollSamples = min(writeCursor, (srcRate * 1.5).toLong())
        val startCursor = (writeCursor - preRollSamples).coerceAtLeast(0L)

        val steps = (durationMs / 100L).toInt().coerceAtLeast(10)
        for (s in 1..steps) {
            if (!isActive) return@withContext null
            delay(100L)
            val progress = (s.toFloat() / steps.toFloat()).coerceIn(0f, 1f)
            onLevelUpdate(progress, (latestLevel * 3.8f).coerceIn(0f, 1f))
        }

        val endCursor = writeCursor
        val capturedCount = (endCursor - startCursor).coerceIn(0L, CAPACITY.toLong()).toInt()
        if (capturedCount < 2048) return@withContext null

        val raw = FloatArray(capturedCount)
        var sumSq = 0.0
        for (i in 0 until capturedCount) {
            val v = ring[((startCursor + i) % CAPACITY).toInt()]
            raw[i] = v
            sumSq += v * v
        }
        val rms = sqrt(sumSq / capturedCount).toFloat()
        if (rms < 0.0018f) return@withContext null

        val dcClean = AcousticSignalConditioner.removeDcOffset(raw)
        val resampled = AcousticSignalConditioner.resampleCubic(dcClean, srcRate, targetRate)
        val bestWindow = AcousticSignalConditioner.extractHighestEnergyWindow(
            samples = resampled,
            windowSamples = targetRate * 6
        )
        val snrDb = AcousticSignalConditioner.estimateSnrDb(bestWindow)
        val normalized = AcousticSignalConditioner.normalizeRmsAgc(bestWindow, targetRms = 0.19f)
        PcmAudioClip(samples = normalized, sampleRate = targetRate, rmsLevel = rms, snrDb = snrDb)
    }
}

/**
 * Adaptive Shazam-style Spectral Constellation, Musical Key & Pitch-Class Chromagram Fingerprinter.
 */
object AcousticFingerprinter {

    private const val FFT_SIZE = 1024
    private const val HOP_SIZE = 512
    private val bandBoundsHz = intArrayOf(30, 110, 260, 620, 1450, 3400, 8000)

    private val pitchClassNames = arrayOf(
        "C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"
    )

    private val majorProfile = floatArrayOf(6.35f, 2.23f, 3.48f, 2.33f, 4.38f, 4.09f, 2.52f, 5.19f, 2.39f, 3.66f, 2.29f, 2.88f)
    private val minorProfile = floatArrayOf(6.33f, 2.68f, 3.52f, 5.38f, 2.60f, 3.53f, 2.54f, 4.75f, 3.98f, 2.69f, 3.34f, 3.17f)

    private val hannWindow = FloatArray(FFT_SIZE) { i ->
        (0.5 * (1.0 - cos(2.0 * PI * i / (FFT_SIZE - 1)))).toFloat()
    }

    fun computeFingerprint(clip: PcmAudioClip): AcousticFingerprint {
        val conditioned = AcousticSignalConditioner.applyPreEmphasis(
            AcousticSignalConditioner.removeDcOffset(clip.samples),
            coeff = 0.92f
        )
        val sr = clip.sampleRate.toFloat().coerceAtLeast(8000f)
        if (conditioned.size < FFT_SIZE * 2) {
            return AcousticFingerprint(emptyList(), FloatArray(12), 120, clip.rmsLevel, 0L, "C Major", clip.snrDb)
        }

        val numFrames = ((conditioned.size - FFT_SIZE) / HOP_SIZE).coerceIn(1, 700)
        val real = FloatArray(FFT_SIZE)
        val imag = FloatArray(FFT_SIZE)
        val half = FFT_SIZE / 2

        val framePeaks = ArrayList<List<Int>>(numFrames)
        val chroma = FloatArray(12)
        val fluxEnvelope = FloatArray(numFrames)
        var prevMag = FloatArray(half)
        var peakRms = clip.rmsLevel

        for (f in 0 until numFrames) {
            val offset = f * HOP_SIZE
            var frameSq = 0f
            for (i in 0 until FFT_SIZE) {
                val s = conditioned[offset + i]
                frameSq += s * s
                real[i] = s * hannWindow[i]
                imag[i] = 0f
            }
            val rms = sqrt(frameSq / FFT_SIZE)
            if (rms > peakRms) peakRms = rms

            fftRadix2(real, imag)

            val mag = FloatArray(half)
            var spectralFlux = 0f
            for (k in 1 until half) {
                val m = sqrt(real[k] * real[k] + imag[k] * imag[k])
                mag[k] = m
                val diff = m - prevMag[k]
                if (diff > 0f) spectralFlux += diff

                val freqHz = k * sr / FFT_SIZE
                if (freqHz in 55f..3520f && m > 0.01f) {
                    val midi = (69.0 + 12.0 * log2(freqHz / 440.0)).roundToInt()
                    val pitchClass = ((midi % 12) + 12) % 12
                    chroma[pitchClass] += m
                }
            }
            prevMag = mag
            fluxEnvelope[f] = spectralFlux

            val peaksInFrame = mutableListOf<Int>()
            for (b in 0 until bandBoundsHz.size - 1) {
                val binStart = ((bandBoundsHz[b] * FFT_SIZE) / sr).toInt().coerceIn(3, half - 3)
                val binEnd = ((bandBoundsHz[b + 1] * FFT_SIZE) / sr).toInt().coerceIn(binStart + 1, half - 2)
                var bandSum = 0f
                for (k in binStart until binEnd) bandSum += mag[k]
                val adaptiveFloor = max(0.025f, (bandSum / (binEnd - binStart).coerceAtLeast(1)) * 1.35f)

                var bestBin = -1
                var bestMag = adaptiveFloor
                for (k in binStart until binEnd) {
                    if (mag[k] > bestMag &&
                        mag[k] >= mag[k - 1] &&
                        mag[k] >= mag[k + 1] &&
                        mag[k] >= mag[k - 2] * 0.90f &&
                        mag[k] >= mag[k + 2] * 0.90f
                    ) {
                        bestMag = mag[k]
                        bestBin = k
                    }
                }
                if (bestBin > 0) peaksInFrame.add(bestBin)
            }
            framePeaks.add(peaksInFrame)
        }

        val maxChroma = chroma.maxOrNull()?.takeIf { it > 0f } ?: 1f
        for (i in 0 until 12) chroma[i] /= maxChroma

        val landmarks = mutableListOf<SpectralLandmarkHash>()
        for (t1 in framePeaks.indices) {
            val anchors = framePeaks[t1]
            for (f1 in anchors) {
                val maxT2 = min(framePeaks.lastIndex, t1 + 14)
                for (t2 in (t1 + 1)..maxT2) {
                    val dt = t2 - t1
                    for (f2 in framePeaks[t2]) {
                        val h = ((f1 and 0x3FF) shl 20) or ((f2 and 0x3FF) shl 10) or (dt and 0x3FF)
                        landmarks.add(SpectralLandmarkHash(hash = h, anchorFrame = t1))
                    }
                }
            }
        }

        val bpm = estimateTempoBpm(fluxEnvelope, sr / HOP_SIZE)
        val key = estimateMusicalKey(chroma)
        val durMs = ((conditioned.size.toDouble() / sr) * 1000.0).toLong()
        return AcousticFingerprint(
            landmarks = landmarks,
            chromagram = chroma,
            estimatedBpm = bpm,
            peakRms = peakRms,
            durationMs = durMs,
            estimatedKey = key,
            estimatedSnrDb = clip.snrDb
        )
    }

    fun computeSimilarity(query: AcousticFingerprint, candidate: AcousticFingerprint): Float {
        if (query.landmarks.isEmpty() || candidate.landmarks.isEmpty()) return 0f
        val candByHash = HashMap<Int, MutableList<Int>>(candidate.landmarks.size)
        for (lm in candidate.landmarks) {
            candByHash.getOrPut(lm.hash) { mutableListOf() }.add(lm.anchorFrame)
        }

        val offsetHistogram = HashMap<Int, Int>()
        var bestAlignedCount = 0
        for (q in query.landmarks) {
            val targets = candByHash[q.hash] ?: continue
            for (tFrame in targets) {
                val delta = tFrame - q.anchorFrame
                val count = (offsetHistogram[delta] ?: 0) + 1
                offsetHistogram[delta] = count
                if (count > bestAlignedCount) bestAlignedCount = count
            }
        }

        val landmarkScore = (bestAlignedCount.toFloat() / max(10, query.landmarks.size / 4).toFloat()).coerceIn(0f, 1f)

        var dot = 0f
        var normA = 0f
        var normB = 0f
        for (i in 0 until 12) {
            dot += query.chromagram[i] * candidate.chromagram[i]
            normA += query.chromagram[i] * query.chromagram[i]
            normB += candidate.chromagram[i] * candidate.chromagram[i]
        }
        val chromaCosine = if (normA > 0f && normB > 0f) {
            (dot / (sqrt(normA) * sqrt(normB))).coerceIn(0f, 1f)
        } else 0f

        val bpmDiff = abs(query.estimatedBpm - candidate.estimatedBpm)
        val tempoScore = when {
            bpmDiff <= 3 -> 1.0f
            bpmDiff <= 8 -> 0.85f
            abs(query.estimatedBpm * 2 - candidate.estimatedBpm) <= 5 -> 0.85f
            abs(query.estimatedBpm - candidate.estimatedBpm * 2) <= 5 -> 0.85f
            else -> 0.55f
        }

        if (landmarkScore < 0.08f) {
            return (landmarkScore * 0.85f + chromaCosine * 0.08f).coerceIn(0f, 0.25f)
        }
        return (landmarkScore * 0.76f + chromaCosine * 0.17f + tempoScore * 0.07f).coerceIn(0f, 1f)
    }

    private fun estimateMusicalKey(chroma: FloatArray): String {
        var bestKey = "C Major"
        var bestCorr = -999f
        for (root in 0 until 12) {
            var corrMaj = 0f
            var corrMin = 0f
            for (step in 0 until 12) {
                val c = chroma[(root + step) % 12]
                corrMaj += c * majorProfile[step]
                corrMin += c * minorProfile[step]
            }
            if (corrMaj > bestCorr) {
                bestCorr = corrMaj
                bestKey = "${pitchClassNames[root]} Major"
            }
            if (corrMin > bestCorr) {
                bestCorr = corrMin
                bestKey = "${pitchClassNames[root]} Minor"
            }
        }
        return bestKey
    }

    private fun estimateTempoBpm(flux: FloatArray, frameRateHz: Float): Int {
        if (flux.size < 32) return 120
        val minLag = (frameRateHz * 60f / 190f).toInt().coerceAtLeast(2)
        val maxLag = (frameRateHz * 60f / 68f).toInt().coerceAtMost(flux.size / 2)
        var bestLag = minLag
        var bestCorr = -1f
        for (lag in minLag..maxLag) {
            var corr = 0f
            for (i in 0 until flux.size - lag) {
                corr += flux[i] * flux[i + lag]
            }
            if (corr > bestCorr) {
                bestCorr = corr
                bestLag = lag
            }
        }
        return ((frameRateHz * 60f) / bestLag.coerceAtLeast(1)).roundToInt().coerceIn(68, 190)
    }

    private fun fftRadix2(real: FloatArray, imag: FloatArray) {
        val n = real.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = real[i]; real[i] = real[j]; real[j] = tr
                val ti = imag[i]; imag[i] = imag[j]; imag[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val ang = (-2.0 * PI / len).toFloat()
            val wLenR = cos(ang)
            val wLenI = sin(ang)
            var i = 0
            while (i < n) {
                var wR = 1f
                var wI = 0f
                val half = len shr 1
                for (k in 0 until half) {
                    val uR = real[i + k]
                    val uI = imag[i + k]
                    val vR = real[i + k + half] * wR - imag[i + k + half] * wI
                    val vI = real[i + k + half] * wI + imag[i + k + half] * wR
                    real[i + k] = uR + vR
                    imag[i + k] = uI + vI
                    real[i + k + half] = uR - vR
                    imag[i + k + half] = uI - vI
                    val nextWR = wR * wLenR - wI * wLenI
                    wI = wR * wLenI + wI * wLenR
                    wR = nextWR
                }
                i += len
            }
            len = len shl 1
        }
    }
}

/**
 * Multi-Window Offline Acoustic Fingerprint Cache for local library & unpublished demo tracks.
 * Extracts 3 representative windows (15%, 40%, 70%) per track so ANY part of an unpublished
 * or local song is recognized offline with high accuracy.
 */
object LocalLibraryFingerprintCache {

    private val trackFingerprints = ConcurrentHashMap<String, List<AcousticFingerprint>>()
    private val sampleOffsets: List<Float> = listOf(0.15f, 0.40f, 0.70f)

    fun clear() {
        trackFingerprints.clear()
    }

    fun getOrExtractFingerprints(context: Context, track: TrackEntity): List<AcousticFingerprint> {
        trackFingerprints[track.id]?.let { return it }
        if (track.isDemo || track.uriString.isBlank()) return emptyList()

        val uri = Uri.parse(track.uriString)
        val extracted = sampleOffsets.mapNotNull { frac ->
            val clip = decodeSnippetFromUri(context, uri, track.durationMs, frac) ?: return@mapNotNull null
            AcousticFingerprinter.computeFingerprint(clip).takeIf { it.landmarks.isNotEmpty() }
        }
        if (extracted.isNotEmpty()) {
            trackFingerprints[track.id] = extracted
        }
        return extracted
    }

    fun matchAgainstLocalLibrary(
        context: Context,
        queryFingerprint: AcousticFingerprint,
        localTracks: List<TrackEntity>,
        minSimilarity: Float = 0.40f
    ): Pair<TrackEntity, Float>? {
        if (queryFingerprint.landmarks.isEmpty() || localTracks.isEmpty()) return null
        var bestTrack: TrackEntity? = null
        var bestScore = minSimilarity

        val candidates = localTracks.filter { !it.isDemo && it.uriString.isNotBlank() }.take(50)
        for (track in candidates) {
            val candFps = getOrExtractFingerprints(context, track)
            for (candFp in candFps) {
                val sim = AcousticFingerprinter.computeSimilarity(queryFingerprint, candFp)
                if (sim > bestScore) {
                    bestScore = sim
                    bestTrack = track
                }
            }
        }
        return bestTrack?.let { it to bestScore }
    }

    private fun decodeSnippetFromUri(
        context: Context,
        uri: Uri,
        durationMs: Long,
        positionFraction: Float
    ): PcmAudioClip? = runCatching {
        val extractor = MediaExtractor()
        extractor.setDataSource(context, uri, null)

        var audioTrackIndex = -1
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val fmt = extractor.getTrackFormat(i)
            val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/")) {
                audioTrackIndex = i
                format = fmt
                break
            }
        }
        if (audioTrackIndex < 0 || format == null) {
            extractor.release()
            return@runCatching null
        }

        extractor.selectTrack(audioTrackIndex)
        val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
        val codec = MediaCodec.createDecoderByType(mime)
        codec.configure(format, null, null, 0)
        codec.start()

        val seekUs = ((durationMs.coerceAtLeast(15_000L) * positionFraction).toLong() * 1000L)
        extractor.seekTo(seekUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

        var outSampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        var outChannels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 8)
        val maxMonoSamples = outSampleRate * 5
        val monoAccum = FloatArray(maxMonoSamples)
        var monoWrite = 0

        val info = MediaCodec.BufferInfo()
        var inputDone = false
        var outputDone = false
        var iterations = 0

        try {
            while (!outputDone && monoWrite < maxMonoSamples && iterations < 350) {
                iterations++
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(5_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 5_000L)
                if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val newFmt = codec.outputFormat
                    if (newFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        outSampleRate = newFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    }
                    if (newFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                        outChannels = newFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 8)
                    }
                } else if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        val totalShorts = shortBuf.remaining()
                        val frames = totalShorts / outChannels
                        for (f in 0 until frames) {
                            if (monoWrite >= maxMonoSamples) break
                            var sumCh = 0f
                            for (c in 0 until outChannels) {
                                sumCh += shortBuf.get() / 32768f
                            }
                            monoAccum[monoWrite++] = sumCh / outChannels
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                }
            }
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            runCatching { extractor.release() }
        }

        if (monoWrite < outSampleRate) return@runCatching null
        val trimmed = monoAccum.copyOf(monoWrite)
        val resampled = AcousticSignalConditioner.resampleCubic(trimmed, outSampleRate, 16_000)
        PcmAudioClip(samples = resampled, sampleRate = 16_000, rmsLevel = 0.2f)
    }.getOrNull()
}

/**
 * Full Shazam-style Song Identification Orchestrator for BOUNZE
 */
object BounzeSongDetector {

    private const val UA = "BounzeAudioStudio/3.3 (Android; AcousticRecognizer)"
    private const val MAX_HISTORY_ITEMS = 40

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(14, TimeUnit.SECONDS)
            .callTimeout(18, TimeUnit.SECONDS)
            .followRedirects(true)
            .connectionPool(ConnectionPool(6, 3, TimeUnit.MINUTES))
            .build()
    }

    private val historyList = CopyOnWriteArrayList<DetectedSongResult>()

    val recentDetections: List<DetectedSongResult>
        get() = historyList.toList()

    fun clearHistory() {
        historyList.clear()
    }

    private fun recordDetection(result: DetectedSongResult) {
        historyList.removeAll {
            it.title.equals(result.title, ignoreCase = true) &&
                it.artist.equals(result.artist, ignoreCase = true)
        }
        historyList.add(0, result)
        while (historyList.size > MAX_HISTORY_ITEMS) {
            historyList.removeAt(historyList.lastIndex)
        }
    }

    fun hasMicrophonePermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    suspend fun captureMicrophoneClip(
        context: Context,
        durationMs: Long = 6_000L,
        sampleRate: Int = 16_000,
        onLevelUpdate: (Float, Float) -> Unit = { _, _ -> }
    ): PcmAudioClip? = withContext(Dispatchers.IO) {
        if (!hasMicrophonePermission(context)) return@withContext null

        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val audioSources = intArrayOf(
            MediaRecorder.AudioSource.UNPROCESSED,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC
        )
        var recorder: AudioRecord? = null
        for (src in audioSources) {
            val candidate = runCatching {
                AudioRecord(
                    src,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf * 2
                )
            }.getOrNull()
            if (candidate != null) {
                if (candidate.state == AudioRecord.STATE_INITIALIZED) {
                    recorder = candidate
                    break
                } else {
                    runCatching { candidate.release() }
                }
            }
        }
        if (recorder == null) return@withContext null

        val targetSamples = ((sampleRate * durationMs) / 1000L).toInt().coerceAtLeast(sampleRate * 2)
        val outSamples = FloatArray(targetSamples)
        val readBuf = ShortArray(1024)
        var totalRead = 0
        var sumSq = 0.0

        try {
            recorder.startRecording()
            while (isActive && totalRead < targetSamples) {
                val n = recorder.read(readBuf, 0, min(readBuf.size, targetSamples - totalRead))
                if (n <= 0) break
                var chunkSq = 0.0
                for (i in 0 until n) {
                    val f = readBuf[i] / 32768f
                    outSamples[totalRead + i] = f
                    chunkSq += f * f
                }
                totalRead += n
                sumSq += chunkSq
                val chunkRms = sqrt(chunkSq / n).toFloat()
                val progress = (totalRead.toFloat() / targetSamples.toFloat()).coerceIn(0f, 1f)
                onLevelUpdate(progress, (chunkRms * 5.8f).coerceIn(0f, 1f))
            }
        } finally {
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
        }

        if (totalRead < sampleRate) return@withContext null
        val trimmed = if (totalRead == outSamples.size) outSamples else outSamples.copyOf(totalRead)
        val rms = sqrt(sumSq / totalRead).toFloat()
        val dcClean = AcousticSignalConditioner.removeDcOffset(trimmed)
        val rumbleClean = AcousticSignalConditioner.applyHighPassRumbleFilter(dcClean, sampleRate, 85f)
        val snrDb = AcousticSignalConditioner.estimateSnrDb(rumbleClean)
        val normalized = AcousticSignalConditioner.normalizeRmsAgc(rumbleClean, targetRms = 0.19f)
        PcmAudioClip(samples = normalized, sampleRate = sampleRate, rmsLevel = rms, snrDb = snrDb)
    }

    suspend fun identifyByLyricSnippet(
        heardWords: String,
        localTracks: List<TrackEntity> = emptyList()
    ): List<DetectedSongResult> = withContext(Dispatchers.IO) {
        val clean = heardWords.trim()
        if (clean.length < 3) return@withContext emptyList()

        val (ytHits, metaHits, lrclibHits) = coroutineScope {
            val ytDef = async(Dispatchers.IO) {
                runCatching { YouTubeMusicService.searchMusic("$clean lyrics", videosOnly = false) }.getOrDefault(emptyList())
            }
            val metaDef = async(Dispatchers.IO) {
                runCatching { BounzeOnlineService.searchOnlineArtworkAndTags(clean, "") }.getOrDefault(emptyList())
            }
            val lrcDef = async(Dispatchers.IO) {
                runCatching {
                    val enc = java.net.URLEncoder.encode(clean, "UTF-8")
                    val req = Request.Builder()
                        .url("https://lrclib.net/api/search?q=$enc")
                        .header("User-Agent", UA)
                        .get()
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@runCatching emptyList<DetectedSongResult>()
                        val arr = org.json.JSONArray(resp.body?.string() ?: "[]")
                        buildList {
                            for (i in 0 until min(arr.length(), 5)) {
                                val o = arr.optJSONObject(i) ?: continue
                                val t = o.optString("trackName").trim()
                                val a = o.optString("artistName").trim()
                                if (t.isNotBlank() && a.isNotBlank()) {
                                    add(
                                        DetectedSongResult(
                                            title = t,
                                            artist = a,
                                            album = o.optString("albumName").ifBlank { "Single" },
                                            confidencePercent = 94,
                                            matchSource = "LRCLIB Exact Lyric Match"
                                        )
                                    )
                                }
                            }
                        }
                    }
                }.getOrDefault(emptyList())
            }
            Triple(ytDef.await(), metaDef.await(), lrcDef.await())
        }

        val cleanWords = clean.lowercase(Locale.US).split(Regex("\\s+")).filter { it.length >= 2 }
        val localHits = localTracks.filter { tr ->
            val hay = "${tr.title} ${tr.artist} ${tr.album}".lowercase(Locale.US)
            cleanWords.isNotEmpty() && cleanWords.all { hay.contains(it) }
        }.take(3).map { tr ->
            DetectedSongResult(
                title = tr.title,
                artist = tr.artist,
                album = tr.album,
                releaseYear = tr.year,
                genre = tr.genre,
                artworkUrl = tr.artUri.orEmpty(),
                matchedLocalTrackId = tr.id,
                confidencePercent = 96,
                matchSource = "Local Library Exact Match"
            )
        }

        val combined = buildList {
            addAll(localHits)
            addAll(lrclibHits)
            metaHits.take(4).forEach { m ->
                add(
                    DetectedSongResult(
                        title = m.title,
                        artist = m.artist,
                        album = m.album,
                        releaseYear = m.year,
                        genre = m.genre,
                        artworkUrl = m.artworkUrl,
                        confidencePercent = 90,
                        matchSource = "Lyric / Catalog Match (${m.sourceProvider})"
                    )
                )
            }
            ytHits.take(6).forEach { yt ->
                add(
                    DetectedSongResult(
                        title = yt.title,
                        artist = yt.artist,
                        album = yt.album,
                        artworkUrl = yt.thumbnailUrl,
                        youtubeVideoId = yt.videoId,
                        isUnpublishedOrIndie = true,
                        confidencePercent = 86,
                        matchSource = "YouTube / Unreleased Match"
                    )
                )
            }
        }
        combined.distinctBy { "${it.title.lowercase(Locale.US)}|${it.artist.lowercase(Locale.US)}" }
    }

    suspend fun identifySong(
        context: Context,
        source: DetectorAudioSource,
        activeStreamUrl: String? = null,
        activeRadioStationName: String = "",
        localTracks: List<TrackEntity> = emptyList(),
        auddApiToken: String = "test",
        onPhaseChange: (DetectorPhase) -> Unit = {},
        onLevelUpdate: (Float, Float) -> Unit = { _, _ -> }
    ): DetectedSongResult? = withContext(Dispatchers.IO) {
        onPhaseChange(DetectorPhase.CAPTURING_AUDIO)

        var icyParsedTitle = ""
        var icyParsedArtist = ""
        if (source == DetectorAudioSource.INTERNAL_STREAM && !activeStreamUrl.isNullOrBlank()) {
            val icy = runCatching { BounzeOnlineService.fetchIcyNowPlaying(activeStreamUrl) }.getOrNull()
            if (icy != null) {
                val exact = OnlineLyricsRepository.extractExactRadioSong(
                    icyRawTitle = icy.rawStreamTitle,
                    icyArtist = icy.artist,
                    stationName = activeRadioStationName.ifBlank { icy.stationName }
                )
                if (exact != null) {
                    icyParsedTitle = exact.title
                    icyParsedArtist = exact.artist
                }
            }
        }

        val clip = when (source) {
            DetectorAudioSource.INTERNAL_STREAM ->
                AudioPcmTapBus.captureInternalClip(durationMs = 6_000L, targetRate = 16_000, onLevelUpdate = onLevelUpdate)
            DetectorAudioSource.MICROPHONE ->
                captureMicrophoneClip(context = context, durationMs = 6_000L, sampleRate = 16_000, onLevelUpdate = onLevelUpdate)
        }

        val fingerprint = if (clip != null) {
            onPhaseChange(DetectorPhase.FINGERPRINTING)
            AcousticFingerprinter.computeFingerprint(clip)
        } else null

        onPhaseChange(DetectorPhase.MATCHING)

        var recognizedTitle = icyParsedTitle
        var recognizedArtist = icyParsedArtist
        var recognizedAlbum = ""
        var recognizedYear = 2026
        var recognizedIsrc = ""
        var recognizedLabel = ""
        var recognizedArt = ""
        var recognizedSongLink = ""
        var isUnpublished = false
        var matchSource = if (icyParsedTitle.isNotBlank()) "Live ICY + Acoustic" else "Acoustic Fingerprint"
        var confidence = if (icyParsedTitle.isNotBlank()) 98 else 92
        var matchedLocalId: String? = null

        if (fingerprint != null && localTracks.isNotEmpty()) {
            val localHit = LocalLibraryFingerprintCache.matchAgainstLocalLibrary(
                context = context,
                queryFingerprint = fingerprint,
                localTracks = localTracks,
                minSimilarity = 0.34f
            )
            if (localHit != null) {
                val (trk, sim) = localHit
                matchedLocalId = trk.id
                if (recognizedTitle.isBlank()) {
                    recognizedTitle = trk.title
                    recognizedArtist = trk.artist
                    recognizedAlbum = trk.album
                    recognizedYear = trk.year
                    isUnpublished = true
                    matchSource = "Offline Constellation Match"
                    confidence = (85 + (sim * 14f).roundToInt()).coerceIn(85, 99)
                }
            }
        }

        if (clip != null) {
            val auddMatch = recognizeClipMultiPass(clip, auddApiToken)
            if (auddMatch != null) {
                recognizedTitle = auddMatch.title
                recognizedArtist = auddMatch.artist
                recognizedAlbum = auddMatch.album
                recognizedYear = auddMatch.releaseYear
                recognizedIsrc = auddMatch.isrc
                recognizedLabel = auddMatch.label
                recognizedArt = auddMatch.artworkUrl
                recognizedSongLink = auddMatch.songLink
                isUnpublished = auddMatch.isUnpublishedOrIndie
                matchSource = auddMatch.matchSource
                confidence = auddMatch.confidencePercent
            }
        }

        if (recognizedTitle.isBlank() || recognizedArtist.isBlank()) {
            onPhaseChange(DetectorPhase.NO_MATCH)
            return@withContext null
        }

        if (matchedLocalId == null) {
            matchedLocalId = localTracks.firstOrNull { tr ->
                tr.title.equals(recognizedTitle, ignoreCase = true) &&
                    tr.artist.contains(recognizedArtist, ignoreCase = true)
            }?.id
        }

        onPhaseChange(DetectorPhase.ENRICHING)

        val (artMatches, credits, lyrics, ytMatch) = coroutineScope {
            val artDeferred = async(Dispatchers.IO) {
                runCatching {
                    BounzeOnlineService.searchOnlineArtworkAndTags(recognizedTitle, recognizedArtist)
                }.getOrDefault(emptyList())
            }
            val creditsDeferred = async(Dispatchers.IO) {
                runCatching {
                    BounzeOnlineService.fetchExtendedTrackCredits(recognizedTitle, recognizedArtist)
                }.getOrDefault(TrackCreditsInfo())
            }
            val lyricsDeferred = async(Dispatchers.IO) {
                runCatching {
                    OnlineLyricsRepository.fetchLyrics(
                        title = recognizedTitle,
                        artist = recognizedArtist,
                        album = recognizedAlbum
                    )
                }.getOrNull()
            }
            val ytDeferred = async(Dispatchers.IO) {
                runCatching {
                    YouTubeMusicService.searchMusic("$recognizedArtist $recognizedTitle", videosOnly = false)
                        .firstOrNull()
                        ?: YouTubeMusicService.findVideoIdForTrack(recognizedTitle, recognizedArtist)
                }.getOrNull()
            }
            Quadruple(artDeferred.await(), creditsDeferred.await(), lyricsDeferred.await(), ytDeferred.await())
        }

        val bestMeta = artMatches.firstOrNull()
        val finalArtwork = bestMeta?.artworkUrl
            ?.takeIf { it.startsWith("http") }
            ?.let { BounzeOnlineService.upgradeToMaxResArtwork(it) }
            ?: recognizedArt.ifBlank { ytMatch?.thumbnailUrl.orEmpty() }

        val result = DetectedSongResult(
            title = recognizedTitle,
            artist = recognizedArtist,
            album = recognizedAlbum.ifBlank { bestMeta?.album ?: "Single" },
            releaseYear = bestMeta?.year ?: recognizedYear,
            genre = bestMeta?.genre ?: credits.genre.ifBlank { "Music" },
            artworkUrl = finalArtwork,
            isrc = recognizedIsrc.ifBlank { credits.isrc },
            label = recognizedLabel.ifBlank { credits.distributor },
            composer = credits.composer,
            producer = credits.producer,
            confidencePercent = confidence,
            matchSource = matchSource,
            matchedLocalTrackId = matchedLocalId,
            youtubeVideoId = ytMatch?.videoId,
            songLink = recognizedSongLink,
            isUnpublishedOrIndie = isUnpublished || (bestMeta == null && ytMatch != null),
            syncedLyrics = lyrics,
            fingerprint = fingerprint
        )

        recordDetection(result)
        onPhaseChange(DetectorPhase.MATCHED)
        result
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private suspend fun recognizeClipMultiPass(
        clip: PcmAudioClip,
        auddApiToken: String
    ): DetectedSongResult? {
        val wavBytes = encodeMonoPcmToWav(clip.samples, clip.sampleRate)
        val pass1 = recognizeViaAudD(wavBytes, auddApiToken)
        if (pass1 != null) return pass1

        if (clip.samples.size >= clip.sampleRate * 3) {
            val focused = AcousticSignalConditioner.extractHighestEnergyWindow(
                samples = clip.samples,
                windowSamples = (clip.sampleRate * 4.5f).toInt().coerceAtMost(clip.samples.size)
            )
            val vocalCleaned = AcousticSignalConditioner.normalizeRmsAgc(
                AcousticSignalConditioner.applyVocalBandpass(
                    AcousticSignalConditioner.applyPreEmphasis(focused, coeff = 0.94f),
                    clip.sampleRate
                ),
                targetRms = 0.22f
            )
            val retryWav = encodeMonoPcmToWav(vocalCleaned, clip.sampleRate)
            val (peakHit, humHit) = coroutineScope {
                val d1 = async(Dispatchers.IO) { recognizeViaAudD(retryWav, auddApiToken) }
                val d2 = async(Dispatchers.IO) { recognizeViaAudDHumming(retryWav, auddApiToken) }
                d1.await() to d2.await()
            }
            if (peakHit != null) return peakHit
            if (humHit != null) return humHit
        }

        if (clip.samples.size >= clip.sampleRate * 4) {
            val tailStart = (clip.samples.size - clip.sampleRate * 4).coerceAtLeast(0)
            val tailSlice = clip.samples.copyOfRange(tailStart, clip.samples.size)
            val slowedRecovery = AcousticSignalConditioner.resampleBySpeedRatio(tailSlice, 0.84f)
            val spedUpRecovery = AcousticSignalConditioner.resampleBySpeedRatio(tailSlice, 1.18f)
            val (tailHit, speedHit) = coroutineScope {
                val dTail = async(Dispatchers.IO) {
                    recognizeViaAudD(encodeMonoPcmToWav(tailSlice, clip.sampleRate), auddApiToken)
                }
                val dSpeed = async(Dispatchers.IO) {
                    recognizeViaAudD(encodeMonoPcmToWav(slowedRecovery, clip.sampleRate), auddApiToken)
                        ?: recognizeViaAudD(encodeMonoPcmToWav(spedUpRecovery, clip.sampleRate), auddApiToken)
                }
                dTail.await() to dSpeed.await()
            }
            if (tailHit != null) return tailHit
            if (speedHit != null) return speedHit.copy(matchSource = "Tempo-Normalized Acoustic Match")
        }
        return null
    }

    private fun recognizeViaAudD(wavBytes: ByteArray, apiToken: String): DetectedSongResult? = runCatching {
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("api_token", apiToken.ifBlank { "test" })
            .addFormDataPart("return", "apple_music,spotify,deezer")
            .addFormDataPart(
                "file",
                "bounze_sample.wav",
                wavBytes.toRequestBody("audio/wav".toMediaType())
            )
            .build()

        val req = Request.Builder()
            .url("https://api.audd.io/")
            .header("User-Agent", UA)
            .post(body)
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val raw = resp.body?.string() ?: return@runCatching null
            val root = JSONObject(raw)
            if (root.optString("status") != "success") return@runCatching null
            val res = root.optJSONObject("result") ?: return@runCatching null
            val title = res.optString("title").trim()
            val artist = res.optString("artist").trim()
            if (title.isBlank() || artist.isBlank()) return@runCatching null

            val album = res.optString("album").trim()
            val releaseDate = res.optString("release_date").trim()
            val year = releaseDate.take(4).toIntOrNull() ?: 2026
            val label = res.optString("label").trim()
            val isrc = res.optString("isrc").trim()
            val songLink = res.optString("song_link").trim()
            val timecodeRaw = res.optString("timecode").trim()
            val timecodeMs = runCatching {
                val tcParts = timecodeRaw.split(':')
                when (tcParts.size) {
                    2 -> (tcParts[0].toLong() * 60L + tcParts[1].toLong()) * 1000L
                    3 -> (tcParts[0].toLong() * 3600L + tcParts[1].toLong() * 60L + tcParts[2].toLong()) * 1000L
                    else -> 0L
                }
            }.getOrDefault(0L)
            if (timecodeMs > 0L) {
                val liveRadioUrl = com.example.orng.lyrics.LiveRadioLyricsBus.state.value.streamUrl
                if (liveRadioUrl.isNotBlank()) {
                    com.example.orng.lyrics.LiveRadioLyricsBus.updateClock(
                        streamUrl = liveRadioUrl,
                        anchorSongMs = timecodeMs,
                        anchorWallMs = System.currentTimeMillis(),
                        isAudioLocked = true
                    )
                }
            }

            val appleObj = res.optJSONObject("apple_music")
            val spotifyObj = res.optJSONObject("spotify")
            val deezerObj = res.optJSONObject("deezer")

            // Prioritize Spotify exact capitalization for Title & Artist, while preferring
            // Apple Music 3000x3000 ultra-high-resolution square artwork
            val spotifyTitle = spotifyObj?.optString("name")?.trim().orEmpty()
            val spotifyArtist = spotifyObj?.optJSONArray("artists")
                ?.optJSONObject(0)
                ?.optString("name")
                ?.trim()
                .orEmpty()
            val deezerTitle = deezerObj?.optString("title")?.trim().orEmpty()
            val deezerArtist = deezerObj?.optJSONObject("artist")?.optString("name")?.trim().orEmpty()

            val canonicalTitle = spotifyTitle.ifBlank { deezerTitle }.ifBlank { title }
            val canonicalArtist = spotifyArtist.ifBlank { deezerArtist }.ifBlank { artist }

            val appleArt = appleObj
                ?.optJSONObject("artwork")
                ?.optString("url")
                ?.replace("{w}", "3000")
                ?.replace("{h}", "3000")
                .orEmpty()
            val spotifyArt = spotifyObj
                ?.optJSONObject("album")
                ?.optJSONArray("images")
                ?.optJSONObject(0)
                ?.optString("url")
                .orEmpty()
            val deezerArt = deezerObj
                ?.optJSONObject("album")
                ?.optString("cover_xl")
                .orEmpty()

            DetectedSongResult(
                title = canonicalTitle,
                artist = canonicalArtist,
                album = album.ifBlank { spotifyObj?.optJSONObject("album")?.optString("name").orEmpty() }.ifBlank { "Single" },
                releaseYear = year,
                artworkUrl = appleArt.ifBlank { spotifyArt }.ifBlank { deezerArt },
                isrc = isrc,
                label = label,
                songLink = songLink,
                confidencePercent = 99,
                matchSource = "Acoustic Fingerprint + Spotify/Apple Studio",
                isUnpublishedOrIndie = appleObj == null && spotifyObj == null
            )
        }
    }.getOrNull()

    private fun recognizeViaAudDHumming(wavBytes: ByteArray, apiToken: String): DetectedSongResult? = runCatching {
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("api_token", apiToken.ifBlank { "test" })
            .addFormDataPart(
                "file",
                "bounze_hum.wav",
                wavBytes.toRequestBody("audio/wav".toMediaType())
            )
            .build()

        val req = Request.Builder()
            .url("https://api.audd.io/recognizeWithOffset/")
            .header("User-Agent", UA)
            .post(body)
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val raw = resp.body?.string() ?: return@runCatching null
            val root = JSONObject(raw)
            if (root.optString("status") != "success") return@runCatching null
            val list = root.optJSONObject("result")?.optJSONArray("list") ?: return@runCatching null
            if (list.length() == 0) return@runCatching null
            val top = list.optJSONObject(0) ?: return@runCatching null
            val title = top.optString("title").trim()
            val artist = top.optString("artist").trim()
            if (title.isBlank() || artist.isBlank()) return@runCatching null
            DetectedSongResult(
                title = title,
                artist = artist,
                album = "Single",
                confidencePercent = 91,
                matchSource = "Acoustic Melodic Offset Match",
                isUnpublishedOrIndie = true
            )
        }
    }.getOrNull()

    fun encodeMonoPcmToWav(samples: FloatArray, sampleRate: Int): ByteArray {
        val numSamples = samples.size
        val dataSize = numSamples * 2
        val totalSize = 36 + dataSize
        val baos = ByteArrayOutputStream(44 + dataSize)
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)

        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(totalSize)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16)
        header.putShort(1)
        header.putShort(1)
        header.putInt(sampleRate)
        header.putInt(sampleRate * 2)
        header.putShort(2)
        header.putShort(16)
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataSize)
        baos.write(header.array())

        val pcmBuf = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) {
            val clamped = (s * 32767f).toInt().coerceIn(-32768, 32767).toShort()
            pcmBuf.putShort(clamped)
        }
        baos.write(pcmBuf.array())
        return baos.toByteArray()
    }
}
