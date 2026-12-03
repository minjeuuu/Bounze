package com.example.orng.lyrics

import com.example.orng.audio.AudioTelemetry
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

enum class VoiceSyncGranularity(val id: String, val label: String) {
    SYLLABLE("syllable", "SYLLABLE"),
    WORD("word", "WORD"),
    LINE("line", "LINE");

    fun next(): VoiceSyncGranularity {
        val all = entries
        return all[(all.indexOf(this) + 1) % all.size]
    }
}

enum class SyllableOnsetClass {
    PLOSIVE,       // p, b, t, d, k, g, ch — sharp transient attack
    SIBILANT,      // s, sh, z, f, v, th — high-frequency fricative energy
    NASAL_LIQUID,  // m, n, l, r, y, w — smooth resonant transition
    VOWEL_ONSET    // a, e, i, o, u — pure F1/F2 vocal swell
}

enum class VocalFrameState {
    SILENCE,
    INSTRUMENTAL_ONLY,
    BREATH_PAUSE,
    VOCAL_ATTACK,
    VOCAL_SUSTAIN,
    MELISMA_HOLD
}

data class VocalAcousticFeatures(
    val f1VowelEnergy: Float = 0f,
    val f2PresenceEnergy: Float = 0f,
    val f3AirEnergy: Float = 0f,
    val sibilantEnergy: Float = 0f,
    val percussiveEnergy: Float = 0f,
    val spectralTonality: Float = 0f,
    val spectralCentroidNorm: Float = 0.5f,
    val vocalBandRatio: Float = 0f,
    val isolatedVocalEnergy: Float = 0f,
    val agcNormalizedVocal: Float = 0f,
    val vocalOnsetFlux: Float = 0f,
    val sibilantFlux: Float = 0f,
    val energyDerivative: Float = 0f,
    val isPercussionDominant: Boolean = false,
    val hasValidSignal: Boolean = false
)

data class TimedLyricSyllable(
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val startFrac: Float,
    val endFrac: Float,
    val weight: Float,
    val wordIndex: Int,
    val syllableIndexInWord: Int,
    val isLastInWord: Boolean,
    val onsetClass: SyllableOnsetClass = SyllableOnsetClass.VOWEL_ONSET,
    val isSustainedTarget: Boolean = false
)

data class TimedLyricWord(
    val wordIndex: Int,
    val text: String,
    val trailingSpace: String,
    val startMs: Long,
    val endMs: Long,
    val startFrac: Float,
    val endFrac: Float,
    val syllables: List<TimedLyricSyllable>
)

data class TimedLyricLinePlan(
    val lineIndex: Int,
    val startMs: Long,
    val endMs: Long,
    val words: List<TimedLyricWord>,
    val syllables: List<TimedLyricSyllable>,
    val usesEnhancedTimestamps: Boolean,
    val expectedSyllablesPerSec: Float = 3.2f
)

data class LiveVocalSyncSnapshot(
    val vocalEnergy: Float = 0f,
    val vocalOnsetFlux: Float = 0f,
    val isVoiceActive: Boolean = false,
    val autoDriftMs: Long = 0L,
    val recommendedGlobalOffsetMs: Long = 0L,
    val voiceAdjustedProgress: Float = 0f,
    val activeWordIndex: Int = -1,
    val activeSyllableIndex: Int = -1,
    val activeSyllableFill: Float = 0f,
    val syncConfidence: Float = 0f,
    val syllableSnapCount: Int = 0,
    val frameState: VocalFrameState = VocalFrameState.SILENCE,
    val localTempoRatio: Float = 1.0f,
    val isMelismaHolding: Boolean = false
)

data class RadioPositionLockResult(
    val isLocked: Boolean = false,
    val estimatedSongMs: Long = 0L,
    val matchedLineIndex: Int = -1,
    val confidence: Float = 0f,
    val analyzedSeconds: Float = 0f,
    val statusLabel: String = "LISTENING TO VOCAL RHYTHM..."
)

/**
 * Multi-Band Vocal Formant, Harmonic Prominence & Spectral Centroid Analyzer with Dynamic AGC:
 * - Separates human vocal formants (F1 vowel body, F2/F3 vocal presence, sibilants) from
 *   both heavy bass/kick drums AND soft piano/string ballads via Vocal Band Ratio (VBR)
 *   and spectral flatness (tonality).
 * - Falls back cleanly to `midEnergy` / `trebleEnergy` / `rms` when `fftBins` are unavailable.
 */
object VocalFormantAnalyzer {

    fun analyze(
        telemetry: AudioTelemetry,
        prevF1: Float,
        prevF2: Float,
        prevSibilant: Float,
        prevIsolated: Float,
        agcPeakRef: Float = 0.35f
    ): VocalAcousticFeatures {
        val bins = telemetry.fftBins
        val n = bins.size
        var binSum = 0f
        for (i in 0 until n) binSum += bins[i]
        val hasBins = n >= 24 && binSum > 0.002f

        val f1Vowel: Float
        val f2Presence: Float
        val f3Air: Float
        val sibilant: Float
        val percussive: Float
        val tonality: Float
        val centroidNorm: Float
        val vocalBandRatio: Float

        if (hasBins) {
            var bassSum = 0f
            for (i in 0..3) bassSum += bins[i]
            percussive = ((bassSum / 4f) * 0.65f + telemetry.subBassEnergy * 0.35f).coerceIn(0f, 1f)

            var f1Sum = 0f
            var f1Weight = 0f
            for (i in 4..9) {
                val w = if (i in 5..8) 1.40f else 0.90f
                f1Sum += bins[i] * w
                f1Weight += w
            }
            f1Vowel = (f1Sum / f1Weight).coerceIn(0f, 1f)

            var f2Sum = 0f
            var f2Weight = 0f
            for (i in 10..16) {
                val w = if (i in 11..15) 1.55f else 0.95f
                f2Sum += bins[i] * w
                f2Weight += w
            }
            f2Presence = (f2Sum / f2Weight).coerceIn(0f, 1f)

            var f3Sum = 0f
            for (i in 17..20) f3Sum += bins[i]
            f3Air = (f3Sum / 4f).coerceIn(0f, 1f)

            var sibSum = 0f
            for (i in 18..23) sibSum += bins[i]
            sibilant = (sibSum / 6f).coerceIn(0f, 1f)

            var arithSum = 0f
            var logSum = 0.0
            val count = 14
            for (i in 4..17) {
                val v = bins[i].coerceAtLeast(0.0005f)
                arithSum += v
                logSum += ln(v.toDouble())
            }
            val arithMean = (arithSum / count).coerceAtLeast(0.0005f)
            val geomMean = exp(logSum / count).toFloat()
            val flatness = (geomMean / arithMean).coerceIn(0f, 1f)
            tonality = (1f - flatness).coerceIn(0f, 1f)

            var weightedIdxSum = 0f
            var magSum = 0f
            for (i in 0 until min(n, 32)) {
                val m = bins[i].coerceAtLeast(0f)
                weightedIdxSum += i * m
                magSum += m
            }
            centroidNorm = if (magSum > 0.001f) (weightedIdxSum / (magSum * min(n, 32))).coerceIn(0f, 1f) else 0.4f

            val vocalEnergySum = f1Sum + f2Sum
            val totalEnergySum = (bassSum + vocalEnergySum + f3Sum + 0.001f)
            vocalBandRatio = (vocalEnergySum / totalEnergySum).coerceIn(0f, 1f)
        } else {
            val mid = max(telemetry.midEnergy, telemetry.rms * 0.85f).coerceIn(0f, 1f)
            val treb = telemetry.trebleEnergy.coerceIn(0f, 1f)
            f1Vowel = mid
            f2Presence = (mid * 0.72f + treb * 0.28f).coerceIn(0f, 1f)
            f3Air = treb * 0.8f
            sibilant = treb
            percussive = (telemetry.subBassEnergy * 0.65f + telemetry.bassEnergy * 0.35f).coerceIn(0f, 1f)
            tonality = 0.60f
            centroidNorm = 0.45f
            vocalBandRatio = (mid / (mid + percussive + 0.01f)).coerceIn(0f, 1f)
        }

        val vocalBandRaw = (f1Vowel * 0.44f) + (f2Presence * 0.44f) + (f3Air * 0.06f) + (sibilant * 0.06f)
        val isPercussionDominant = percussive > (vocalBandRaw * 2.15f + 0.08f) && percussive > 0.42f

        val bassAttenuation = if (isPercussionDominant) {
            0.60f
        } else {
            (1f - (percussive * 0.20f)).coerceIn(0.72f, 1.0f)
        }
        val tonalMultiplier = (0.76f + tonality * 0.40f).coerceIn(0.72f, 1.18f)
        val isolated = (vocalBandRaw * tonalMultiplier * bassAttenuation).coerceIn(0f, 1f)
        val agcNorm = (isolated / agcPeakRef.coerceAtLeast(0.035f)).coerceIn(0f, 1f)

        val f1Flux = (f1Vowel - prevF1).coerceAtLeast(0f)
        val f2Flux = (f2Presence - prevF2).coerceAtLeast(0f)
        val sibFlux = (sibilant - prevSibilant).coerceAtLeast(0f)
        val combinedVocalFlux = (f1Flux * 0.40f + f2Flux * 0.60f) * if (isPercussionDominant) 0.55f else 1.0f
        val derivative = isolated - prevIsolated
        val hasValidSignal = isolated > 0.003f || telemetry.rms > 0.003f || hasBins

        return VocalAcousticFeatures(
            f1VowelEnergy = f1Vowel,
            f2PresenceEnergy = f2Presence,
            f3AirEnergy = f3Air,
            sibilantEnergy = sibilant,
            percussiveEnergy = percussive,
            spectralTonality = tonality,
            spectralCentroidNorm = centroidNorm,
            vocalBandRatio = vocalBandRatio,
            isolatedVocalEnergy = isolated,
            agcNormalizedVocal = agcNorm,
            vocalOnsetFlux = combinedVocalFlux.coerceIn(0f, 1f),
            sibilantFlux = sibFlux.coerceIn(0f, 1f),
            energyDerivative = derivative,
            isPercussionDominant = isPercussionDominant,
            hasValidSignal = hasValidSignal
        )
    }
}

/**
 * Two-Stage Automatic Global LRC Offset Calibrator (±20,000 ms):
 *
 * Solves BOTH delayed LRC files (e.g., Voice Of The Heart where vocals enter at 00:07.0 while
 * LRC Line 0 is at 00:12.58) AND early LRC files (vocals enter after Line 0):
 *
 * - **Stage 1 (Adaptive Z-Score Intro Entry Detector):**
 *   Learns the rolling mean & standard deviation of the intro instrumental (piano, strings, pads)
 *   during the first ~1.5s–3s. As soon as human vocal presence (F2 + F3 + VocalBandRatio) jumps
 *   `>= 1.8σ` above the intro floor and sustains for `>= 180 ms`, it immediately snaps
 *   `lockedGlobalOffsetMs = firstLineMs - detectedVocalStartMs` (up to +20,000 ms).
 *
 * - **Stage 2 (Continuous Mid-Song Cross-Correlation Drift Refiner):**
 *   Never gives up after Line 0! Continuously records a 4 Hz live vocal envelope alongside the
 *   player's `positionMs` and cross-correlates it against the LRC's expected vocal-activity curve
 *   across a `[-12,000 ms .. +12,000 ms]` lag window. If the LRC is consistently delayed or early
 *   mid-song, Stage 2 locks onto the true lag peak with consensus verification and smoothly shifts
 *   `lockedGlobalOffsetMs` to zero out the delay.
 */
class AutoLrcOffsetCalibrator {
    private val bucketMs = 250L
    private val maxLiveSamples = 48 // 12 seconds at 4 Hz

    private var lastTrackSignature: Int = 0
    private var lastUpdateWallMs: Long = 0L
    private var lastBucketWallMs: Long = 0L
    private var lastLagSearchWallMs: Long = 0L

    // Stage 1: Intro z-score baseline
    private val introPresenceHistory = ArrayDeque<Float>(40)
    private var sustainedVocalMs: Long = 0L
    private var candidateVocalStartMs: Long = -1L
    private var introCalibrationDone: Boolean = false

    // Stage 2: Mid-song cross-correlation lag finder
    private var songProfile: FloatArray = FloatArray(0)
    private var songEntryProfile: FloatArray = FloatArray(0)
    private val livePosBuckets = ArrayDeque<Int>(maxLiveSamples + 2)
    private val liveVocalValues = ArrayDeque<Float>(maxLiveSamples + 2)
    private val liveOnsetValues = ArrayDeque<Float>(maxLiveSamples + 2)
    private val recentLagEstimatesMs = ArrayDeque<Long>(5)
    private var prevSampleVocal: Float = 0f

    var lockedGlobalOffsetMs: Long = 0L
        private set

    var isLocked: Boolean = false
        private set

    fun reset() {
        lastTrackSignature = 0
        lastUpdateWallMs = 0L
        lastBucketWallMs = 0L
        lastLagSearchWallMs = 0L
        introPresenceHistory.clear()
        sustainedVocalMs = 0L
        candidateVocalStartMs = -1L
        introCalibrationDone = false
        songProfile = FloatArray(0)
        songEntryProfile = FloatArray(0)
        livePosBuckets.clear()
        liveVocalValues.clear()
        liveOnsetValues.clear()
        recentLagEstimatesMs.clear()
        prevSampleVocal = 0f
        lockedGlobalOffsetMs = 0L
        isLocked = false
    }

    private fun buildExpectedSongProfile(parsed: ParsedLyrics) {
        val lastMs = (parsed.lines.lastOrNull()?.timestampMs ?: 0L) + 12_000L
        val totalBuckets = ((lastMs / bucketMs) + 1L).toInt().coerceIn(40, 2_800)
        val profile = FloatArray(totalBuckets) { 0f }
        val entries = FloatArray(totalBuckets) { 0f }

        parsed.lines.forEachIndexed { idx, line ->
            val text = line.text.trim()
            if (text.isEmpty() || text == "♪" || text.startsWith("[")) return@forEachIndexed
            val startMs = line.timestampMs.coerceAtLeast(0L)
            val nextStartMs = parsed.lines.getOrNull(idx + 1)?.timestampMs ?: (startMs + 4_200L)
            val rawSpan = (nextStartMs - startMs).coerceAtLeast(600L)
            val sylCount = VocalSyncLyricsEngine.countLineSyllables(text).coerceAtLeast(1)
            val expectedVocalMs = min(rawSpan, max(950L, sylCount * 330L))
            val density = (sylCount.toFloat() / (expectedVocalMs / 1000f)).coerceIn(0.6f, 5.5f) / 5.5f

            val bStart = (startMs / bucketMs).toInt().coerceIn(0, totalBuckets - 1)
            val bEnd = ((startMs + expectedVocalMs) / bucketMs).toInt().coerceIn(bStart, totalBuckets - 1)
            entries[bStart] = 1.0f
            if (bStart + 1 < totalBuckets) entries[bStart + 1] = max(entries[bStart + 1], 0.55f)

            for (b in bStart..bEnd) {
                val posInLine = if (bEnd > bStart) (b - bStart).toFloat() / (bEnd - bStart) else 0.5f
                val env = if (posInLine < 0.14f) 0.78f else if (posInLine > 0.86f) 0.72f else 1.0f
                profile[b] = max(profile[b], (0.38f + density * 0.62f) * env)
            }
        }
        songProfile = profile
        songEntryProfile = entries
    }

    fun update(
        parsed: ParsedLyrics?,
        positionMs: Long,
        features: VocalAcousticFeatures,
        isPlaying: Boolean
    ): Long {
        if (parsed == null || !parsed.isSynced || parsed.lines.isEmpty()) return 0L

        val firstLyricLine = parsed.lines.firstOrNull { line ->
            val t = line.text.trim()
            t.isNotEmpty() && t != "♪" && !t.startsWith("[")
        } ?: return 0L

        val sig = parsed.lines.size * 31 + firstLyricLine.timestampMs.hashCode() + firstLyricLine.text.hashCode()
        if (sig != lastTrackSignature) {
            reset()
            lastTrackSignature = sig
            buildExpectedSongProfile(parsed)
        }

        val now = System.currentTimeMillis()
        if (!isPlaying || !features.hasValidSignal) {
            lastUpdateWallMs = now
            return lockedGlobalOffsetMs
        }

        val dtMs = if (lastUpdateWallMs == 0L) 16L else (now - lastUpdateWallMs).coerceIn(4L, 120L)
        lastUpdateWallMs = now

        val firstLineMs = firstLyricLine.timestampMs.coerceAtLeast(0L)

        // =========================================================================
        // STAGE 1: Soft-Ballad & Pop Intro Vocal-Entry Calibration (runs before Line 0)
        // =========================================================================
        if (!introCalibrationDone) {
            // Composite vocal-over-piano score: emphasizes F2/F3 vocal formants + VBR + tonality
            val vocalCue = (
                features.f2PresenceEnergy * 0.52f +
                    features.f3AirEnergy * 0.18f +
                    features.f1VowelEnergy * 0.15f +
                    features.vocalBandRatio * 0.15f
                ).coerceIn(0f, 1f)

            if (positionMs > firstLineMs + 2_000L) {
                introCalibrationDone = true
            } else if (positionMs < (firstLineMs - 20_000L).coerceAtLeast(1_500L) || introPresenceHistory.size < 18) {
                if (introPresenceHistory.size >= 36) introPresenceHistory.removeFirst()
                introPresenceHistory.addLast(vocalCue)
            } else {
                var mean = 0f
                for (v in introPresenceHistory) mean += v
                mean /= introPresenceHistory.size.coerceAtLeast(1)

                var varSum = 0f
                for (v in introPresenceHistory) {
                    val d = v - mean
                    varSum += d * d
                }
                val stdDev = sqrt(varSum / introPresenceHistory.size.coerceAtLeast(1)).coerceAtLeast(0.014f)

                val adaptiveEntryThresh = max(mean + stdDev * 1.85f, mean * 1.38f + 0.025f).coerceIn(0.055f, 0.34f)
                val isVocalEntryNow = !features.isPercussionDominant &&
                    vocalCue > adaptiveEntryThresh &&
                    features.f2PresenceEnergy > 0.032f &&
                    features.spectralTonality > 0.18f

                if (isVocalEntryNow) {
                    if (candidateVocalStartMs < 0L) {
                        candidateVocalStartMs = positionMs
                    }
                    sustainedVocalMs += dtMs
                    if (sustainedVocalMs >= 180L) {
                        val delta = firstLineMs - candidateVocalStartMs
                        if (delta in 550L..20_000L) {
                            lockedGlobalOffsetMs = delta
                            isLocked = true
                        }
                        introCalibrationDone = true
                    }
                } else {
                    sustainedVocalMs = (sustainedVocalMs - dtMs * 2L).coerceAtLeast(0L)
                    if (sustainedVocalMs == 0L) {
                        candidateVocalStartMs = -1L
                        if (introPresenceHistory.size >= 36) introPresenceHistory.removeFirst()
                        introPresenceHistory.addLast(vocalCue)
                    }
                }
            }
        }

        // =========================================================================
        // STAGE 2: Continuous Mid-Song Cross-Correlation Lag Refiner (±12,000 ms)
        // =========================================================================
        if (songProfile.size >= 24 && (lastBucketWallMs == 0L || now - lastBucketWallMs >= bucketMs)) {
            lastBucketWallMs = now
            val posBucket = (positionMs / bucketMs).toInt().coerceAtLeast(0)

            // Detect user seek (jump > 2.5s) and reset rolling window cleanly
            val prevBucket = livePosBuckets.lastOrNull()
            if (prevBucket != null && abs(posBucket - prevBucket) > 10) {
                livePosBuckets.clear()
                liveVocalValues.clear()
                liveOnsetValues.clear()
            }

            val vNow = (features.f2PresenceEnergy * 0.55f + features.isolatedVocalEnergy * 0.45f).coerceIn(0f, 1f)
            val onset = (vNow - prevSampleVocal).coerceAtLeast(0f)
            prevSampleVocal = vNow

            if (livePosBuckets.size >= maxLiveSamples) {
                livePosBuckets.removeFirst()
                liveVocalValues.removeFirst()
                liveOnsetValues.removeFirst()
            }
            livePosBuckets.addLast(posBucket)
            liveVocalValues.addLast(vNow)
            liveOnsetValues.addLast(onset)
        }

        // Run Stage 2 lag cross-correlation every 2.0s once we have >= 6 seconds (24 buckets) of live audio
        if (songProfile.size >= 24 && liveVocalValues.size >= 24 && now - lastLagSearchWallMs >= 2_000L) {
            lastLagSearchWallMs = now
            runMidSongLagCorrelation()
        }

        return lockedGlobalOffsetMs
    }

    private fun runMidSongLagCorrelation() {
        val wLen = liveVocalValues.size
        val rawArr = liveVocalValues.toFloatArray()
        val onsetArr = liveOnsetValues.toFloatArray()
        val posArr = livePosBuckets.toIntArray()

        var minV = Float.MAX_VALUE
        var maxV = 0f
        for (v in rawArr) {
            if (v < minV) minV = v
            if (v > maxV) maxV = v
        }
        val spanV = maxV - minV
        if (spanV < 0.008f) return

        val normLive = FloatArray(wLen) { i -> ((rawArr[i] - minV) / spanV).coerceIn(0f, 1f) }
        val normOnset = FloatArray(wLen) { i -> (onsetArr[i] / spanV).coerceIn(0f, 1f) }

        var wMean = 0f
        for (v in normLive) wMean += v
        wMean /= wLen

        var wVar = 0f
        for (v in normLive) {
            val d = v - wMean
            wVar += d * d
        }
        if (wVar < 0.002f) return

        // Search lag in buckets: [-48 .. +48] => [-12,000 ms .. +12,000 ms]
        val maxLagBuckets = 48
        var bestLag = 0
        var bestScore = -1f
        var zeroLagScore = -1f

        for (lag in -maxLagBuckets..maxLagBuckets) {
            var sMean = 0f
            var validCount = 0
            for (i in 0 until wLen) {
                val idx = posArr[i] + lag
                if (idx in songProfile.indices) {
                    sMean += songProfile[idx]
                    validCount++
                }
            }
            if (validCount < wLen * 0.75f) continue
            sMean /= validCount

            var num = 0f
            var sVar = 0f
            var onsetAlign = 0f
            for (i in 0 until wLen) {
                val idx = posArr[i] + lag
                if (idx in songProfile.indices) {
                    val dw = normLive[i] - wMean
                    val ds = songProfile[idx] - sMean
                    num += dw * ds
                    sVar += ds * ds
                    onsetAlign += normOnset[i] * songEntryProfile[idx]
                }
            }
            val denom = sqrt(wVar * sVar)
            if (denom > 0.001f) {
                val pearson = num / denom
                val bonus = (onsetAlign / validCount).coerceIn(0f, 0.25f)
                val score = pearson * 0.80f + bonus * 0.60f
                if (lag == 0) zeroLagScore = score
                if (score > bestScore) {
                    bestScore = score
                    bestLag = lag
                }
            }
        }

        // Only adopt a mid-song global shift if it clearly beats 0-lag alignment by >= 0.14
        if (bestScore >= 0.34f && (bestScore - zeroLagScore >= 0.14f || isLocked)) {
            val candidateOffsetMs = bestLag * bucketMs
            if (recentLagEstimatesMs.size >= 5) recentLagEstimatesMs.removeFirst()
            recentLagEstimatesMs.addLast(candidateOffsetMs)

            if (recentLagEstimatesMs.size >= 2) {
                val sorted = recentLagEstimatesMs.sorted()
                val medianOffset = sorted[sorted.size / 2]
                // Check consensus: at least 2 estimates within ±1,000 ms of median
                val agreeing = recentLagEstimatesMs.count { abs(it - medianOffset) <= 1_000L }
                if (agreeing >= 2) {
                    lockedGlobalOffsetMs = if (isLocked) {
                        ((lockedGlobalOffsetMs * 0.65f) + (medianOffset * 0.35f)).toLong().coerceIn(-12_000L, 20_000L)
                    } else {
                        medianOffset.coerceIn(-12_000L, 20_000L)
                    }
                    isLocked = true
                }
            }
        }
    }
}

/**
 * Adaptive Rising-Edge Syllable Onset Detector:
 * Maintains a rolling median of vocal spectral flux so it detects genuine syllable articulations
 * immediately on the rising edge across both quiet ballads and fast rap/pop tracks.
 */
class SyllableOnsetDetector {
    private val fluxWindow = ArrayDeque<Float>(12)
    private var prevFlux: Float = 0f
    private var lastTriggerWallMs: Long = 0L
    private var armedAfterDip: Boolean = true

    fun reset() {
        fluxWindow.clear()
        prevFlux = 0f
        lastTriggerWallMs = 0L
        armedAfterDip = true
    }

    fun detectSyllableAttack(
        features: VocalAcousticFeatures,
        expectedClass: SyllableOnsetClass,
        nowWallMs: Long,
        minRefractoryMs: Long = 75L
    ): Boolean {
        val flux = features.vocalOnsetFlux
        if (fluxWindow.size >= 10) fluxWindow.removeFirst()
        fluxWindow.addLast(flux)

        val sorted = fluxWindow.sorted()
        val medianFlux = if (sorted.isNotEmpty()) sorted[sorted.size / 2] else 0.012f

        if (flux < medianFlux * 1.05f || features.energyDerivative < -0.008f) {
            armedAfterDip = true
        }

        val elapsed = nowWallMs - lastTriggerWallMs
        if (elapsed < minRefractoryMs || features.isPercussionDominant) {
            prevFlux = flux
            return false
        }

        val adaptiveThresh = (medianFlux * 1.55f + 0.016f).coerceIn(0.018f, 0.14f)
        val sibilantThresh = (medianFlux * 1.40f + 0.022f).coerceIn(0.024f, 0.18f)
        val risingEdge = flux > prevFlux * 1.06f || features.energyDerivative > 0.018f

        val triggered = when (expectedClass) {
            SyllableOnsetClass.SIBILANT ->
                (features.sibilantFlux > sibilantThresh || flux > adaptiveThresh * 0.90f) && risingEdge
            SyllableOnsetClass.PLOSIVE ->
                flux > adaptiveThresh && risingEdge
            SyllableOnsetClass.NASAL_LIQUID, SyllableOnsetClass.VOWEL_ONSET ->
                (flux > adaptiveThresh * 0.78f || features.energyDerivative > 0.022f) &&
                    features.agcNormalizedVocal > 0.18f
        }

        prevFlux = flux
        if (triggered && (armedAfterDip || elapsed >= 140L)) {
            lastTriggerWallMs = nowWallMs
            armedAfterDip = false
            return true
        }
        return false
    }
}

object VocalSyncLyricsEngine {

    private val latinVowelChars = setOf(
        'a', 'e', 'i', 'o', 'u', 'y',
        'á', 'é', 'í', 'ó', 'ú', 'à', 'è', 'ì', 'ò', 'ù',
        'â', 'ê', 'î', 'ô', 'û', 'ä', 'ë', 'ï', 'ö', 'ü',
        'ã', 'õ', 'å', 'ø', 'æ', 'œ', 'ą', 'ę', 'ő', 'ű', 'ă', 'ơ', 'ư'
    )

    private val cyrillicVowelChars = setOf(
        'а', 'е', 'ё', 'и', 'о', 'у', 'ы', 'э', 'ю', 'я',
        'є', 'і', 'ї', 'ә', 'ө', 'ү', 'ұ', 'ъ'
    )

    private val greekVowelChars = setOf(
        'α', 'ε', 'η', 'ι', 'ο', 'υ', 'ω',
        'ά', 'έ', 'ή', 'ί', 'ό', 'ύ', 'ώ', 'ϊ', 'ϋ'
    )

    private val georgianVowelChars = setOf('ა', 'ე', 'ი', 'ო', 'უ')
    private val armenianVowelChars = setOf('ա', 'ե', 'է', 'ը', 'ի', 'ո', 'օ', 'ւ')

    private val smallJapaneseKana = setOf(
        'ゃ', 'ゅ', 'ょ', 'ぁ', 'ぃ', 'ぅ', 'ぇ', 'ぉ', 'っ', 'ー',
        'ャ', 'ュ', 'ョ', 'ァ', 'ィ', 'ゥ', 'ェ', 'ォ', 'ッ'
    )

    private val plosiveStarts = setOf('p', 'b', 't', 'd', 'k', 'g', 'c', 'q', 'п', 'б', 'т', 'д', 'к', 'г')
    private val sibilantStarts = setOf('s', 'z', 'f', 'v', 'x', 'с', 'з', 'ш', 'щ', 'ж', 'ф', 'в', 'σ', 'ζ')
    private val nasalLiquidStarts = setOf('m', 'n', 'l', 'r', 'w', 'y', 'h', 'м', 'н', 'л', 'р', 'й', 'х')

    private fun isVowel(ch: Char): Boolean {
        val low = ch.lowercaseChar()
        return latinVowelChars.contains(low) ||
            cyrillicVowelChars.contains(low) ||
            greekVowelChars.contains(low) ||
            georgianVowelChars.contains(low) ||
            armenianVowelChars.contains(low)
    }

    private fun isSyllabicScript(ch: Char): Boolean {
        val c = ch.code
        return c in 0xAC00..0xD7AF || // Hangul
            c in 0x3040..0x30FF ||    // Kana
            c in 0x4E00..0x9FFF ||    // CJK
            c in 0x1780..0x17FF ||    // Khmer
            c in 0x0E00..0x0EFF ||    // Thai / Lao
            c in 0x1000..0x109F       // Burmese
    }

    fun classifySyllableOnset(syllable: String): SyllableOnsetClass {
        val first = syllable.trimStart().firstOrNull()?.lowercaseChar() ?: return SyllableOnsetClass.VOWEL_ONSET
        return when {
            isVowel(first) -> SyllableOnsetClass.VOWEL_ONSET
            plosiveStarts.contains(first) -> SyllableOnsetClass.PLOSIVE
            sibilantStarts.contains(first) -> SyllableOnsetClass.SIBILANT
            nasalLiquidStarts.contains(first) -> SyllableOnsetClass.NASAL_LIQUID
            else -> SyllableOnsetClass.PLOSIVE
        }
    }

    fun splitWordIntoSyllables(word: String): List<String> {
        if (word.isBlank()) return emptyList()
        if (word.length <= 2) return listOf(word)

        if (word.any { isSyllabicScript(it) }) {
            val out = mutableListOf<String>()
            var i = 0
            while (i < word.length) {
                val ch = word[i]
                if (isSyllabicScript(ch)) {
                    val sb = StringBuilder().append(ch)
                    while (i + 1 < word.length && (
                            smallJapaneseKana.contains(word[i + 1]) ||
                                Character.getType(word[i + 1]) == Character.NON_SPACING_MARK.toInt() ||
                                Character.getType(word[i + 1]) == Character.COMBINING_SPACING_MARK.toInt() ||
                                !word[i + 1].isLetterOrDigit()
                            )
                    ) {
                        sb.append(word[i + 1])
                        i++
                    }
                    out.add(sb.toString())
                    i++
                } else {
                    val start = i
                    while (i < word.length && !isSyllabicScript(word[i])) i++
                    out.addAll(splitAlphabeticWord(word.substring(start, i)))
                }
            }
            return out.filter { it.isNotEmpty() }
        }

        return splitAlphabeticWord(word)
    }

    private fun splitAlphabeticWord(word: String): List<String> {
        if (word.length <= 3) return listOf(word)

        val nuclei = mutableListOf<IntRange>()
        var i = 0
        while (i < word.length) {
            if (isVowel(word[i])) {
                val start = i
                while (i + 1 < word.length && isVowel(word[i + 1])) i++
                nuclei.add(start..i)
            }
            i++
        }

        if (nuclei.size >= 2) {
            val last = nuclei.last()
            val trailingPart = word.substring(last.first).lowercase()
            if (trailingPart == "e" && last.first == word.lastIndex && !word.endsWith("le", ignoreCase = true)) {
                nuclei.removeAt(nuclei.lastIndex)
            }
        }

        if (nuclei.size <= 1) return listOf(word)

        val cutPoints = mutableListOf<Int>()
        for (n in 0 until nuclei.lastIndex) {
            val vEnd = nuclei[n].last
            val nextVStart = nuclei[n + 1].first
            val consonantSpan = nextVStart - vEnd - 1

            val cut = when {
                consonantSpan <= 0 -> nextVStart
                consonantSpan == 1 -> vEnd + 1
                else -> {
                    val pair = word.substring(nextVStart - 2, nextVStart).lowercase()
                    val indivisibleOnset = pair in setOf(
                        "ng", "ch", "sh", "th", "ph", "wh", "bh", "mh", "dh", "gh", "fh",
                        "tr", "dr", "br", "cr", "gr", "pr", "fr", "bl", "cl", "fl", "gl", "pl", "sl", "st", "sp"
                    )
                    if (indivisibleOnset) nextVStart - 2 else vEnd + 2
                }
            }
            if (cut in 1 until word.length) cutPoints.add(cut)
        }

        if (cutPoints.isEmpty()) return listOf(word)

        val result = mutableListOf<String>()
        var prev = 0
        for (cp in cutPoints.distinct().sorted()) {
            if (cp > prev) {
                result.add(word.substring(prev, cp))
                prev = cp
            }
        }
        if (prev < word.length) result.add(word.substring(prev))
        return result.filter { it.isNotEmpty() }
    }

    fun countLineSyllables(text: String): Int {
        if (text.isBlank()) return 0
        return text.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .sumOf { splitWordIntoSyllables(it).size.coerceAtLeast(1) }
    }

    private fun syllablePhoneticWeight(
        syllable: String,
        isLastInWord: Boolean,
        isLastInLine: Boolean
    ): Float {
        var w = 1.0f
        val vowelCount = syllable.count { isVowel(it) }
        if (vowelCount >= 2) w += 0.30f
        if (syllable.any { it in setOf('á', 'é', 'í', 'ó', 'ú', 'ー', '~') }) w += 0.24f
        if (syllable.length >= 4) w += 0.16f
        if (isLastInWord) {
            when {
                syllable.endsWith(",") || syllable.endsWith(";") -> w += 0.52f
                syllable.endsWith(".") || syllable.endsWith("!") || syllable.endsWith("?") -> w += 0.72f
                syllable.endsWith("—") || syllable.endsWith("-") -> w += 0.42f
            }
        }
        if (isLastInLine) w *= 1.32f
        return w.coerceIn(0.65f, 3.2f)
    }

    fun buildLinePlan(
        lineIndex: Int,
        line: LyricLine,
        nextLineStartMs: Long
    ): TimedLyricLinePlan {
        val startMs = line.timestampMs.coerceAtLeast(0L)
        val rawSpan = (nextLineStartMs - startMs).coerceAtLeast(600L)
        val vocalSpanMs = when {
            rawSpan > 7_500L -> (rawSpan * 0.72f).toLong().coerceAtLeast(2_000L)
            rawSpan > 4_500L -> (rawSpan * 0.84f).toLong().coerceAtLeast(1_400L)
            else -> (rawSpan * 0.93f).toLong().coerceAtLeast(550L)
        }
        val endMs = startMs + vocalSpanMs

        if (line.words.isNotEmpty()) {
            val timedWords = mutableListOf<TimedLyricWord>()
            val allSyllables = mutableListOf<TimedLyricSyllable>()

            line.words.forEachIndexed { wIdx, lw ->
                val rawWord = lw.text.trim()
                if (rawWord.isEmpty()) return@forEachIndexed
                val wStart = lw.timestampMs.coerceIn(startMs, endMs)
                val wEnd = (line.words.getOrNull(wIdx + 1)?.timestampMs ?: endMs)
                    .coerceIn(wStart + 70L, max(endMs, wStart + 70L))
                val trailingSpace = if (lw.text.endsWith(" ") || wIdx < line.words.lastIndex) " " else ""

                val sylTexts = splitWordIntoSyllables(rawWord)
                val sylWeights = sylTexts.mapIndexed { sIdx, st ->
                    syllablePhoneticWeight(st, sIdx == sylTexts.lastIndex, wIdx == line.words.lastIndex && sIdx == sylTexts.lastIndex)
                }
                val totalW = sylWeights.sum().coerceAtLeast(0.01f)
                var accW = 0f
                val wordSyllables = sylTexts.mapIndexed { sIdx, st ->
                    val sStart = wStart + ((accW / totalW) * (wEnd - wStart)).toLong()
                    accW += sylWeights[sIdx]
                    val sEnd = wStart + ((accW / totalW) * (wEnd - wStart)).toLong()
                    val sf = ((sStart - startMs).toFloat() / vocalSpanMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
                    val ef = ((sEnd - startMs).toFloat() / vocalSpanMs.coerceAtLeast(1L)).coerceIn(sf, 1f)
                    val isLastInLine = wIdx == line.words.lastIndex && sIdx == sylTexts.lastIndex
                    TimedLyricSyllable(
                        text = st,
                        startMs = sStart,
                        endMs = sEnd.coerceAtLeast(sStart + 35L),
                        startFrac = sf,
                        endFrac = ef,
                        weight = sylWeights[sIdx],
                        wordIndex = timedWords.size,
                        syllableIndexInWord = sIdx,
                        isLastInWord = sIdx == sylTexts.lastIndex,
                        onsetClass = classifySyllableOnset(st),
                        isSustainedTarget = isLastInLine || sylWeights[sIdx] >= 1.45f
                    )
                }
                allSyllables.addAll(wordSyllables)
                timedWords.add(
                    TimedLyricWord(
                        timedWords.size, rawWord, trailingSpace, wStart, wEnd,
                        ((wStart - startMs).toFloat() / vocalSpanMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                        ((wEnd - startMs).toFloat() / vocalSpanMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                        wordSyllables
                    )
                )
            }
            val expectedRate = (allSyllables.size.toFloat() / (vocalSpanMs / 1000f).coerceAtLeast(0.4f)).coerceIn(0.8f, 9.0f)
            return TimedLyricLinePlan(lineIndex, startMs, endMs, timedWords, allSyllables, true, expectedRate)
        }

        val rawText = line.text.trim()
        if (rawText.isEmpty()) return TimedLyricLinePlan(lineIndex, startMs, endMs, emptyList(), emptyList(), false)

        val rawWords = rawText.split(Regex("\\s+")).filter { it.isNotBlank() }
        val wordSyllableLists = rawWords.map { splitWordIntoSyllables(it) }
        val flatWeights = mutableListOf<Float>()
        wordSyllableLists.forEachIndexed { wIdx, syls ->
            syls.forEachIndexed { sIdx, st ->
                flatWeights.add(syllablePhoneticWeight(st, sIdx == syls.lastIndex, wIdx == wordSyllableLists.lastIndex && sIdx == syls.lastIndex))
            }
        }
        val totalWeight = flatWeights.sum().coerceAtLeast(0.01f)

        val timedWords = mutableListOf<TimedLyricWord>()
        val allSyllables = mutableListOf<TimedLyricSyllable>()
        var accWeight = 0f
        var flatIdx = 0

        rawWords.forEachIndexed { wIdx, wordStr ->
            val syls = wordSyllableLists[wIdx]
            val wStartFrac = (accWeight / totalWeight).coerceIn(0f, 1f)
            val wStartMs = startMs + (wStartFrac * vocalSpanMs).toLong()
            val wordSyllables = mutableListOf<TimedLyricSyllable>()

            syls.forEachIndexed { sIdx, st ->
                val weight = flatWeights[flatIdx++]
                val sStartFrac = (accWeight / totalWeight).coerceIn(0f, 1f)
                accWeight += weight
                val sEndFrac = (accWeight / totalWeight).coerceIn(sStartFrac, 1f)
                val sStartMs = startMs + (sStartFrac * vocalSpanMs).toLong()
                val sEndMs = startMs + (sEndFrac * vocalSpanMs).toLong()
                val isLastInLine = wIdx == rawWords.lastIndex && sIdx == syls.lastIndex
                val timedSyl = TimedLyricSyllable(
                    text = st,
                    startMs = sStartMs,
                    endMs = sEndMs.coerceAtLeast(sStartMs + 35L),
                    startFrac = sStartFrac,
                    endFrac = sEndFrac,
                    weight = weight,
                    wordIndex = wIdx,
                    syllableIndexInWord = sIdx,
                    isLastInWord = sIdx == syls.lastIndex,
                    onsetClass = classifySyllableOnset(st),
                    isSustainedTarget = isLastInLine || weight >= 1.45f
                )
                wordSyllables.add(timedSyl)
                allSyllables.add(timedSyl)
            }

            val wEndFrac = (accWeight / totalWeight).coerceIn(wStartFrac, 1f)
            val wEndMs = startMs + (wEndFrac * vocalSpanMs).toLong()
            timedWords.add(
                TimedLyricWord(wIdx, wordStr, if (wIdx < rawWords.lastIndex) " " else "", wStartMs, wEndMs.coerceAtLeast(wStartMs + 50L), wStartFrac, wEndFrac, wordSyllables)
            )
        }
        val expectedRate = (allSyllables.size.toFloat() / (vocalSpanMs / 1000f).coerceAtLeast(0.4f)).coerceIn(0.8f, 9.0f)
        return TimedLyricLinePlan(lineIndex, startMs, endMs, timedWords, allSyllables, false, expectedRate)
    }

    fun computeVocalFormantEnergy(telemetry: AudioTelemetry): Float {
        return VocalFormantAnalyzer.analyze(telemetry, 0f, 0f, 0f, 0f).isolatedVocalEnergy
    }
}

/**
 * 3-Channel Consensus Real-Time Radio Mid-Song Position Detector:
 *
 * Fixes premature wrong-verse locks (e.g., locking 10s ahead on `00:19` instead of `00:09`):
 * - Uses a 3-channel fingerprint: (1) vocal formant energy, (2) phrase-entry onset pulses,
 *   and (3) inter-phrase silence/breath mask over a 5.5s–16s window (22–64 buckets).
 * - Requires BOTH a **peak-to-second-peak ambiguity margin** AND **2-consecutive-scan temporal
 *   consensus** (the second scan must agree with `firstCandidate + elapsedWallMs` within `±1,500 ms`)
 *   before locking.
 * - Once locked, advances `trackedSongMs` smoothly at 1:1 real-time wall-clock speed and ONLY
 *   applies tight `±1,200 ms` forward-safe phase nudges—never teleporting backward to an earlier chorus.
 */
class RadioSongPositionDetector {
    private val bucketMs = 250L
    private val minAcquireBuckets = 22 // 5.5 seconds for unambiguous rhythm fingerprint
    private val maxLiveBuckets = 64    // 16 seconds rolling memory

    private val liveRawVocal = ArrayDeque<Float>(maxLiveBuckets + 2)
    private val liveOnsetProfile = ArrayDeque<Float>(maxLiveBuckets + 2)
    private var songProfile: FloatArray = FloatArray(0)
    private var songEntryProfile: FloatArray = FloatArray(0)
    private var songSilenceProfile: FloatArray = FloatArray(0)
    private var songProfileHash: Int = 0
    private var songMaxMs: Long = 0L

    private var lastFrameWallMs: Long = 0L
    private var lastSampleWallMs: Long = 0L
    private var lastSearchWallMs: Long = 0L
    private var prevVocalSample: Float = 0f

    // 2-Scan temporal consensus state before locking
    private var pendingCandidateMs: Long = -1L
    private var pendingCandidateWallMs: Long = 0L
    private var consensusCount: Int = 0

    private var isTrackingLocked: Boolean = false
    private var trackedSongMs: Long = 0L
    private var lockedConfidence: Float = 0f
    private var consecutiveLowLocalCorr: Int = 0
    private var currentLock: RadioPositionLockResult = RadioPositionLockResult()

    fun reset() {
        liveRawVocal.clear()
        liveOnsetProfile.clear()
        lastFrameWallMs = 0L
        lastSampleWallMs = 0L
        lastSearchWallMs = 0L
        prevVocalSample = 0f
        pendingCandidateMs = -1L
        pendingCandidateWallMs = 0L
        consensusCount = 0
        isTrackingLocked = false
        trackedSongMs = 0L
        lockedConfidence = 0f
        consecutiveLowLocalCorr = 0
        currentLock = RadioPositionLockResult()
    }

    fun anchorToSongMs(songMs: Long, parsed: ParsedLyrics) {
        val clamped = songMs.coerceAtLeast(0L)
        isTrackingLocked = true
        trackedSongMs = clamped
        lockedConfidence = 0.96f
        consecutiveLowLocalCorr = 0
        lastFrameWallMs = System.currentTimeMillis()
        lastSearchWallMs = lastFrameWallMs
        val idx = LrcParser.activeLineIndex(parsed, clamped, 0L).coerceAtLeast(0)
        currentLock = RadioPositionLockResult(
            isLocked = true,
            estimatedSongMs = clamped,
            matchedLineIndex = idx,
            confidence = 0.96f,
            analyzedSeconds = (liveRawVocal.size * bucketMs) / 1000f,
            statusLabel = "SYNC LOCKED AT ${LrcParser.formatTimestamp(clamped)}"
        )
    }

    private fun ensureSongProfile(parsed: ParsedLyrics) {
        val hash = parsed.lines.size * 31 + (parsed.lines.firstOrNull()?.timestampMs?.hashCode() ?: 0) +
            (parsed.lines.lastOrNull()?.timestampMs?.hashCode() ?: 0)
        if (hash == songProfileHash && songProfile.isNotEmpty()) return
        songProfileHash = hash
        isTrackingLocked = false
        pendingCandidateMs = -1L
        consensusCount = 0

        if (!parsed.isSynced || parsed.lines.isEmpty()) {
            songProfile = FloatArray(0)
            songEntryProfile = FloatArray(0)
            songSilenceProfile = FloatArray(0)
            songMaxMs = 0L
            return
        }

        songMaxMs = (parsed.lines.last().timestampMs + 8_000L).coerceAtLeast(30_000L)
        val totalBuckets = ((songMaxMs / bucketMs) + 1L).toInt().coerceIn(40, 2_800)
        val profile = FloatArray(totalBuckets) { 0f }
        val entries = FloatArray(totalBuckets) { 0f }

        parsed.lines.forEachIndexed { idx, line ->
            val text = line.text.trim()
            if (text.isEmpty() || text == "♪" || text.startsWith("[")) return@forEachIndexed
            val startMs = line.timestampMs.coerceAtLeast(0L)
            val nextStartMs = parsed.lines.getOrNull(idx + 1)?.timestampMs ?: (startMs + 4_000L)
            val rawSpan = (nextStartMs - startMs).coerceAtLeast(600L)
            val sylCount = VocalSyncLyricsEngine.countLineSyllables(text).coerceAtLeast(1)
            val expectedVocalMs = min(rawSpan, max(900L, sylCount * 320L))
            val density = (sylCount.toFloat() / (expectedVocalMs / 1000f)).coerceIn(0.6f, 5.5f) / 5.5f

            val bStart = (startMs / bucketMs).toInt().coerceIn(0, totalBuckets - 1)
            val bEnd = ((startMs + expectedVocalMs) / bucketMs).toInt().coerceIn(bStart, totalBuckets - 1)
            entries[bStart] = 1.0f
            if (bStart + 1 < totalBuckets) entries[bStart + 1] = max(entries[bStart + 1], 0.5f)

            for (b in bStart..bEnd) {
                val posInLine = if (bEnd > bStart) (b - bStart).toFloat() / (bEnd - bStart) else 0.5f
                val env = if (posInLine < 0.15f) 0.75f else if (posInLine > 0.85f) 0.70f else 1.0f
                profile[b] = max(profile[b], (0.35f + density * 0.65f) * env)
            }
        }
        val silence = FloatArray(totalBuckets) { b -> if (profile[b] < 0.12f) 1.0f else 0.0f }
        songProfile = profile
        songEntryProfile = entries
        songSilenceProfile = silence
    }

    fun feedAndDetect(
        parsed: ParsedLyrics,
        telemetry: AudioTelemetry,
        isPlaying: Boolean
    ): RadioPositionLockResult {
        if (!isPlaying || !parsed.isSynced || parsed.lines.isEmpty()) {
            lastFrameWallMs = 0L
            return currentLock
        }
        ensureSongProfile(parsed)
        if (songProfile.size < 24) return currentLock

        val now = System.currentTimeMillis()
        val dtWall = if (lastFrameWallMs == 0L) 0L else (now - lastFrameWallMs).coerceIn(0L, 500L)
        lastFrameWallMs = now

        if (lastSampleWallMs == 0L || now - lastSampleWallMs >= bucketMs) {
            lastSampleWallMs = now
            val rawVocal = max(
                VocalSyncLyricsEngine.computeVocalFormantEnergy(telemetry),
                telemetry.rms * 0.60f
            ).coerceIn(0f, 1f)
            val onsetPulse = (rawVocal - prevVocalSample).coerceAtLeast(0f)
            prevVocalSample = rawVocal

            if (liveRawVocal.size >= maxLiveBuckets) liveRawVocal.removeFirst()
            if (liveOnsetProfile.size >= maxLiveBuckets) liveOnsetProfile.removeFirst()
            liveRawVocal.addLast(rawVocal)
            liveOnsetProfile.addLast(onsetPulse)
        }

        val analyzedSec = (liveRawVocal.size * bucketMs) / 1000f

        if (isTrackingLocked) {
            trackedSongMs = (trackedSongMs + dtWall).coerceIn(0L, songMaxMs)
            val liveLineIdx = LrcParser.activeLineIndex(parsed, trackedSongMs, 0L).coerceAtLeast(0)
            currentLock = currentLock.copy(
                isLocked = true,
                estimatedSongMs = trackedSongMs,
                matchedLineIndex = liveLineIdx,
                analyzedSeconds = analyzedSec,
                statusLabel = "AUTO-LOCKED AT ${LrcParser.formatTimestamp(trackedSongMs)} (${(lockedConfidence * 100).toInt()}%)"
            )
            if (now - lastSearchWallMs < 3_000L || liveRawVocal.size < minAcquireBuckets) {
                return currentLock
            }
        } else {
            if (liveRawVocal.size < minAcquireBuckets) {
                currentLock = currentLock.copy(
                    analyzedSeconds = analyzedSec,
                    statusLabel = "DETECTING SONG POSITION (${String.format("%.1f", analyzedSec)}s / 5.5s)..."
                )
                return currentLock
            }
            if (now - lastSearchWallMs < 1_000L) return currentLock
        }

        lastSearchWallMs = now

        val rawArr = liveRawVocal.toFloatArray()
        val wLen = rawArr.size
        var minV = Float.MAX_VALUE
        var maxV = 0f
        for (v in rawArr) {
            if (v < minV) minV = v
            if (v > maxV) maxV = v
        }
        val spanV = maxV - minV

        if (spanV < 0.002f) {
            if (!isTrackingLocked && analyzedSec >= 10.0f) {
                val firstStart = parsed.lines.firstOrNull()?.timestampMs ?: 0L
                anchorToSongMs(firstStart, parsed)
            }
            return currentLock
        }

        val window = FloatArray(wLen) { idx -> ((rawArr[idx] - minV) / spanV).coerceIn(0f, 1f) }
        val onsetRaw = liveOnsetProfile.toFloatArray()
        val onsetWindow = FloatArray(wLen) { idx -> (onsetRaw[idx] / spanV).coerceIn(0f, 1f) }
        val silenceWindow = FloatArray(wLen) { idx -> if (window[idx] < 0.16f) 1.0f else 0.0f }

        val maxOffset = songProfile.size - wLen
        if (maxOffset <= 0) return currentLock

        var wMean = 0f
        for (v in window) wMean += v
        wMean /= wLen

        var wVar = 0f
        for (v in window) {
            val d = v - wMean
            wVar += d * d
        }
        if (wVar < 0.0008f) return currentLock

        val searchStart: Int
        val searchEnd: Int
        if (isTrackingLocked) {
            val expectedOffset = ((trackedSongMs / bucketMs).toInt() - wLen).coerceIn(0, maxOffset)
            searchStart = (expectedOffset - 10).coerceIn(0, maxOffset)
            searchEnd = (expectedOffset + 10).coerceIn(searchStart, maxOffset)
        } else {
            searchStart = 0
            searchEnd = maxOffset
        }

        var bestOffset = searchStart
        var bestScore = -1f
        var secondBestScore = -1f

        for (offset in searchStart..searchEnd) {
            var sMean = 0f
            for (i in 0 until wLen) sMean += songProfile[offset + i]
            sMean /= wLen

            var num = 0f
            var sVar = 0f
            var onsetAlign = 0f
            var silenceAlign = 0f
            for (i in 0 until wLen) {
                val dw = window[i] - wMean
                val ds = songProfile[offset + i] - sMean
                num += dw * ds
                sVar += ds * ds
                onsetAlign += onsetWindow[i] * songEntryProfile[offset + i]
                silenceAlign += silenceWindow[i] * songSilenceProfile[offset + i]
            }
            val denom = sqrt(wVar * sVar)
            if (denom > 0.0001f) {
                val pearson = num / denom
                val onsetBonus = (onsetAlign / wLen).coerceIn(0f, 0.25f)
                val silenceBonus = (silenceAlign / wLen).coerceIn(0f, 0.20f)
                val score = pearson * 0.74f + onsetBonus * 0.65f + silenceBonus * 0.45f
                if (score > bestScore) {
                    if (abs(offset - bestOffset) >= 12) {
                        secondBestScore = max(secondBestScore, bestScore)
                    }
                    bestScore = score
                    bestOffset = offset
                } else if (abs(offset - bestOffset) >= 12 && score > secondBestScore) {
                    secondBestScore = score
                }
            }
        }

        val candidateMs = (bestOffset + wLen) * bucketMs
        val ambiguityMargin = (bestScore - secondBestScore).coerceAtLeast(0f)
        val confidence = ((bestScore * 0.75f + ambiguityMargin * 0.90f + 0.15f) / 0.95f).coerceIn(0f, 1f)

        if (isTrackingLocked) {
            if (bestScore >= 0.34f) {
                consecutiveLowLocalCorr = 0
                val delta = (candidateMs - trackedSongMs).coerceIn(-1_200L, 1_200L)
                // Only nudge gently if delta is meaningful (> 300 ms) so cursor stays silky smooth
                if (abs(delta) >= 300L) {
                    trackedSongMs = (trackedSongMs + (delta * 0.25f).toLong()).coerceIn(0L, songMaxMs)
                }
                lockedConfidence = (lockedConfidence * 0.75f + confidence * 0.25f).coerceIn(0.55f, 0.99f)
            } else {
                consecutiveLowLocalCorr++
                // If local correlation stays completely dead for 4 consecutive checks (12s), unlock & re-acquire
                if (consecutiveLowLocalCorr >= 4) {
                    isTrackingLocked = false
                    pendingCandidateMs = -1L
                    consensusCount = 0
                    consecutiveLowLocalCorr = 0
                }
            }
        } else {
            val expectedFromPending = if (pendingCandidateMs >= 0L) {
                pendingCandidateMs + (now - pendingCandidateWallMs)
            } else -1L

            if (expectedFromPending >= 0L && abs(candidateMs - expectedFromPending) <= 1_500L) {
                consensusCount++
            } else {
                consensusCount = 1
            }
            pendingCandidateMs = candidateMs
            pendingCandidateWallMs = now

            val strongUnambiguousLock = bestScore >= 0.36f && ambiguityMargin >= 0.06f && consensusCount >= 2
            val timeoutLock = analyzedSec >= 10.5f && bestScore >= 0.24f
            if (strongUnambiguousLock || timeoutLock) {
                isTrackingLocked = true
                trackedSongMs = candidateMs.coerceIn(0L, songMaxMs)
                lockedConfidence = confidence.coerceIn(0.50f, 0.99f)
                consecutiveLowLocalCorr = 0
            }
        }

        val finalMs = if (isTrackingLocked) trackedSongMs else candidateMs
        val matchedLineIdx = LrcParser.activeLineIndex(parsed, finalMs, 0L).coerceAtLeast(0)
        currentLock = RadioPositionLockResult(
            isLocked = isTrackingLocked,
            estimatedSongMs = finalMs,
            matchedLineIndex = matchedLineIdx,
            confidence = if (isTrackingLocked) lockedConfidence else confidence,
            analyzedSeconds = analyzedSec,
            statusLabel = if (isTrackingLocked) {
                "AUTO-LOCKED AT ${LrcParser.formatTimestamp(finalMs)} (${(lockedConfidence * 100).toInt()}%)"
            } else {
                "VERIFYING LIVE PART (${String.format("%.1f", analyzedSec)}s)..."
            }
        )
        return currentLock
    }
}

/**
 * Zero-Ping-Pong, Zero-Delay Syllable-by-Syllable Voice-Locked Alignment Tracker:
 *
 * Key guarantees:
 * 1. **Strictly Monotonic Within Active Line:** Uses real `positionMs` seek detection
 *    (`positionMs < lastRawPositionMs - 650L`) instead of comparing `linearFrac` vs `voiceCursorFrac`.
 *    Eliminates 100% of backward syllable resets (`時` -> `今` -> `時`).
 * 2. **Automatic Delayed/Early LRC Offset Calibration:** Runs the 2-stage `AutoLrcOffsetCalibrator`
 *    during both the intro (for soft ballads) and mid-song (cross-correlation lag refiner), exposing
 *    `recommendedGlobalOffsetMs` in every snapshot.
 * 3. **Monotonic LRC Floor + Rising-Edge Onset Stepping:** Fast verses stay locked to every syllable
 *    without lagging, while sustained ballad notes hold smoothly via melisma detection.
 */
class LiveVocalSyncTracker {
    private val onsetDetector = SyllableOnsetDetector()
    private val globalOffsetCalibrator = AutoLrcOffsetCalibrator()

    private var lastLineIndex: Int = -1
    private var lastRawPositionMs: Long = -1L
    private var lastUpdateWallMs: Long = 0L
    private var lastSyllableAttackWallMs: Long = 0L

    private var prevF1: Float = 0f
    private var prevF2: Float = 0f
    private var prevSibilant: Float = 0f
    private var prevIsolated: Float = 0f
    private var smoothedVocalEnergy: Float = 0f
    private var adaptiveNoiseFloor: Float = 0.025f
    private var agcPeakEnergy: Float = 0.22f

    private var lockedSyllableIdx: Int = 0
    private var syllableInternalFill: Float = 0f
    private var voiceCursorFrac: Float = 0f
    private var lineVocalEntered: Boolean = false
    private var silenceHoldMs: Long = 0L
    private var sustainHoldMs: Long = 0L
    private var calibratedDriftMs: Float = 0f
    private var localTempoRatio: Float = 1.0f
    private var syllableSnapCount: Int = 0

    private val recentEntryDrifts = ArrayDeque<Float>(9)
    private val recentAttackIntervalsMs = ArrayDeque<Long>(8)
    private val predictiveVisualLeadMs: Long = 80L

    fun reset() {
        onsetDetector.reset()
        globalOffsetCalibrator.reset()
        lastLineIndex = -1
        lastRawPositionMs = -1L
        lastUpdateWallMs = 0L
        lastSyllableAttackWallMs = 0L
        prevF1 = 0f
        prevF2 = 0f
        prevSibilant = 0f
        prevIsolated = 0f
        smoothedVocalEnergy = 0f
        adaptiveNoiseFloor = 0.025f
        agcPeakEnergy = 0.22f
        lockedSyllableIdx = 0
        syllableInternalFill = 0f
        voiceCursorFrac = 0f
        lineVocalEntered = false
        silenceHoldMs = 0L
        sustainHoldMs = 0L
        calibratedDriftMs = 0f
        localTempoRatio = 1.0f
        syllableSnapCount = 0
        recentEntryDrifts.clear()
        recentAttackIntervalsMs.clear()
    }

    fun step(
        plan: TimedLyricLinePlan?,
        positionMs: Long,
        telemetry: AudioTelemetry,
        isPlaying: Boolean,
        voiceSyncEnabled: Boolean,
        parsedLyrics: ParsedLyrics? = null
    ): LiveVocalSyncSnapshot {
        val nowWall = System.currentTimeMillis()
        val dtMs = if (lastUpdateWallMs == 0L) 16L else (nowWall - lastUpdateWallMs).coerceIn(4L, 120L)
        val dtSec = dtMs / 1000f
        lastUpdateWallMs = nowWall

        // Detect genuine backward user seek (> 650 ms backward jump in real playback position)
        val userSeekedBackward = lastRawPositionMs >= 0L && positionMs < lastRawPositionMs - 650L
        lastRawPositionMs = positionMs

        val features = VocalFormantAnalyzer.analyze(
            telemetry = telemetry,
            prevF1 = prevF1,
            prevF2 = prevF2,
            prevSibilant = prevSibilant,
            prevIsolated = prevIsolated,
            agcPeakRef = agcPeakEnergy
        )
        prevF1 = features.f1VowelEnergy
        prevF2 = features.f2PresenceEnergy
        prevSibilant = features.sibilantEnergy
        prevIsolated = features.isolatedVocalEnergy

        smoothedVocalEnergy = smoothedVocalEnergy * 0.55f + features.isolatedVocalEnergy * 0.45f

        if (isPlaying && features.hasValidSignal) {
            agcPeakEnergy = if (smoothedVocalEnergy > agcPeakEnergy) {
                agcPeakEnergy * 0.70f + smoothedVocalEnergy * 0.30f
            } else {
                (agcPeakEnergy * 0.992f).coerceAtLeast(0.055f)
            }
            val floorRate = if (smoothedVocalEnergy < adaptiveNoiseFloor) 0.16f else 0.012f
            adaptiveNoiseFloor = (adaptiveNoiseFloor + (smoothedVocalEnergy - adaptiveNoiseFloor) * floorRate)
                .coerceIn(0.008f, agcPeakEnergy * 0.55f)
        }

        // Run 2-stage automatic global offset calibration (intro z-score + mid-song cross-correlation)
        val autoGlobalOffsetMs = if (voiceSyncEnabled && parsedLyrics != null) {
            globalOffsetCalibrator.update(parsedLyrics, positionMs, features, isPlaying)
        } else {
            0L
        }

        val vocalThreshold = (adaptiveNoiseFloor + (agcPeakEnergy - adaptiveNoiseFloor) * 0.20f)
            .coerceIn(0.016f, 0.35f)
        val isVoiceActive = isPlaying && features.hasValidSignal && !features.isPercussionDominant &&
            (smoothedVocalEnergy > vocalThreshold || features.vocalOnsetFlux > 0.025f)

        if (isVoiceActive) {
            silenceHoldMs = 0L
            if (features.vocalOnsetFlux < 0.022f && features.agcNormalizedVocal > 0.28f) {
                sustainHoldMs = (sustainHoldMs + dtMs).coerceAtMost(4_000L)
            } else {
                sustainHoldMs = 0L
            }
        } else if (isPlaying) {
            silenceHoldMs = (silenceHoldMs + dtMs).coerceAtMost(5_000L)
            sustainHoldMs = 0L
        }

        val totalAutoDriftMs = autoGlobalOffsetMs + calibratedDriftMs.toLong()
        val confidence = if (globalOffsetCalibrator.isLocked && autoGlobalOffsetMs != 0L) {
            0.94f
        } else {
            (recentEntryDrifts.size / 3f).coerceIn(0f, 1f)
        }

        if (plan == null || plan.syllables.isEmpty()) {
            return LiveVocalSyncSnapshot(
                vocalEnergy = features.agcNormalizedVocal,
                vocalOnsetFlux = features.vocalOnsetFlux,
                isVoiceActive = isVoiceActive,
                autoDriftMs = totalAutoDriftMs,
                recommendedGlobalOffsetMs = totalAutoDriftMs,
                syncConfidence = confidence,
                syllableSnapCount = syllableSnapCount,
                frameState = if (!isPlaying) VocalFrameState.SILENCE else if (isVoiceActive) VocalFrameState.VOCAL_SUSTAIN else VocalFrameState.INSTRUMENTAL_ONLY,
                localTempoRatio = localTempoRatio
            )
        }

        val spanMs = (plan.endMs - plan.startMs).coerceAtLeast(500L)
        val effectivePosMs = positionMs + if (voiceSyncEnabled) (totalAutoDriftMs + predictiveVisualLeadMs) else 0L
        val linearFrac = ((effectivePosMs - plan.startMs).toFloat() / spanMs.toFloat()).coerceIn(0f, 1f)

        if (plan.lineIndex != lastLineIndex || userSeekedBackward) {
            lastLineIndex = plan.lineIndex
            onsetDetector.reset()
            syllableSnapCount = 0
            sustainHoldMs = 0L
            val initIdx = plan.syllables.indexOfLast { linearFrac >= it.startFrac }.coerceIn(0, plan.syllables.lastIndex)
            lockedSyllableIdx = initIdx
            val syl = plan.syllables[initIdx]
            val sylSpan = (syl.endFrac - syl.startFrac).coerceAtLeast(0.005f)
            syllableInternalFill = ((linearFrac - syl.startFrac) / sylSpan).coerceIn(0f, 1f)
            voiceCursorFrac = linearFrac
            lineVocalEntered = isVoiceActive || !features.hasValidSignal || linearFrac > 0.16f
        }

        var frameState = VocalFrameState.SILENCE
        var isMelismaHolding = false

        if (!voiceSyncEnabled || !isPlaying || !features.hasValidSignal) {
            val lrcIdx = plan.syllables.indexOfLast { linearFrac >= it.startFrac }.coerceIn(0, plan.syllables.lastIndex)
            lockedSyllableIdx = max(lockedSyllableIdx, lrcIdx)
            val syl = plan.syllables[lockedSyllableIdx]
            val sylSpan = (syl.endFrac - syl.startFrac).coerceAtLeast(0.005f)
            val targetFill = ((linearFrac - syl.startFrac) / sylSpan).coerceIn(0f, 1f)
            syllableInternalFill = if (lrcIdx > lockedSyllableIdx) targetFill else max(syllableInternalFill, targetFill)
            voiceCursorFrac = max(voiceCursorFrac, linearFrac)
            frameState = if (isPlaying) VocalFrameState.VOCAL_SUSTAIN else VocalFrameState.SILENCE
        } else {
            if (!lineVocalEntered && isVoiceActive) {
                lineVocalEntered = true
                val entryDeltaMs = (plan.startMs - (positionMs + autoGlobalOffsetMs)).toFloat()
                if (abs(entryDeltaMs) <= 4_500f) {
                    if (recentEntryDrifts.size >= 7) recentEntryDrifts.removeFirst()
                    recentEntryDrifts.addLast(entryDeltaMs)
                    val sorted = recentEntryDrifts.sorted()
                    val medianDrift = sorted[sorted.size / 2]
                    val blend = if (recentEntryDrifts.size == 1) 0.45f else 0.30f
                    calibratedDriftMs = (calibratedDriftMs * (1f - blend) + medianDrift * blend)
                        .coerceIn(-4_500f, 4_500f)
                }
                lastSyllableAttackWallMs = nowWall
            }

            val nextSyl = plan.syllables.getOrNull(lockedSyllableIdx + 1)
            val nextAttack = nextSyl != null && onsetDetector.detectSyllableAttack(
                features = features,
                expectedClass = nextSyl.onsetClass,
                nowWallMs = nowWall,
                minRefractoryMs = 75L
            )

            // Cap onset lead to +0.20f ahead of LRC clock so cursor stays tightly bound to the singer
            if (nextAttack && nextSyl != null && (syllableInternalFill >= 0.25f || nowWall - lastSyllableAttackWallMs >= 100L)) {
                if (nextSyl.startFrac <= linearFrac + 0.20f) {
                    val gapMs = nowWall - lastSyllableAttackWallMs
                    if (gapMs in 75L..1_500L) {
                        if (recentAttackIntervalsMs.size >= 6) recentAttackIntervalsMs.removeFirst()
                        recentAttackIntervalsMs.addLast(gapMs)
                        val avgGapSec = (recentAttackIntervalsMs.average() / 1000.0).toFloat().coerceAtLeast(0.085f)
                        val liveRate = 1f / avgGapSec
                        val ratio = (liveRate / plan.expectedSyllablesPerSec.coerceAtLeast(0.8f)).coerceIn(0.68f, 1.75f)
                        localTempoRatio = localTempoRatio * 0.65f + ratio * 0.35f
                    }
                    lockedSyllableIdx = (lockedSyllableIdx + 1).coerceAtMost(plan.syllables.lastIndex)
                    syllableInternalFill = 0.08f
                    lastSyllableAttackWallMs = nowWall
                    syllableSnapCount++
                    frameState = VocalFrameState.VOCAL_ATTACK
                }
            } else {
                val activeSyl = plan.syllables[lockedSyllableIdx.coerceIn(0, plan.syllables.lastIndex)]
                val expectedSylSec = ((activeSyl.endMs - activeSyl.startMs).coerceAtLeast(80L) / 1000f) / localTempoRatio

                when {
                    activeSyl.isSustainedTarget && isVoiceActive && sustainHoldMs >= 260L && features.vocalOnsetFlux < 0.025f && linearFrac < activeSyl.endFrac + 0.10f -> {
                        isMelismaHolding = true
                        frameState = VocalFrameState.MELISMA_HOLD
                        syllableInternalFill = (syllableInternalFill + (dtSec / expectedSylSec) * 0.28f).coerceIn(0f, 0.96f)
                    }
                    isVoiceActive -> {
                        frameState = VocalFrameState.VOCAL_SUSTAIN
                        val speedBoost = 0.94f + features.agcNormalizedVocal * 0.26f
                        syllableInternalFill += (dtSec / expectedSylSec) * speedBoost
                        if (syllableInternalFill >= 1.0f && lockedSyllableIdx < plan.syllables.lastIndex) {
                            // Only auto-advance into next syllable if we're not way ahead of LRC clock
                            if (plan.syllables[lockedSyllableIdx + 1].startFrac <= linearFrac + 0.18f) {
                                lockedSyllableIdx++
                                syllableInternalFill = 0.05f
                                lastSyllableAttackWallMs = nowWall
                            } else {
                                syllableInternalFill = 0.98f
                            }
                        } else {
                            syllableInternalFill = syllableInternalFill.coerceIn(0f, 1f)
                        }
                    }
                    else -> {
                        frameState = VocalFrameState.INSTRUMENTAL_ONLY
                    }
                }
            }

            // Strictly Monotonic LRC Floor: never lag behind fast verses AND never jump backward!
            val lrcSylIdx = plan.syllables.indexOfLast { linearFrac >= it.startFrac }.coerceIn(0, plan.syllables.lastIndex)
            if (lrcSylIdx > lockedSyllableIdx) {
                lockedSyllableIdx = lrcSylIdx
                val syl = plan.syllables[lrcSylIdx]
                val sylSpan = (syl.endFrac - syl.startFrac).coerceAtLeast(0.005f)
                syllableInternalFill = ((linearFrac - syl.startFrac) / sylSpan).coerceIn(0f, 1f)
            } else if (lrcSylIdx == lockedSyllableIdx) {
                val syl = plan.syllables[lrcSylIdx]
                val sylSpan = (syl.endFrac - syl.startFrac).coerceAtLeast(0.005f)
                val lrcFill = ((linearFrac - syl.startFrac) / sylSpan).coerceIn(0f, 1f)
                syllableInternalFill = max(syllableInternalFill, lrcFill)
            }

            val finalSyl = plan.syllables[lockedSyllableIdx.coerceIn(0, plan.syllables.lastIndex)]
            val finalSpan = (finalSyl.endFrac - finalSyl.startFrac).coerceAtLeast(0.005f)
            val computedFrac = (finalSyl.startFrac + finalSpan * syllableInternalFill).coerceIn(0f, 1f)
            voiceCursorFrac = max(voiceCursorFrac, max(linearFrac, computedFrac)).coerceIn(0f, 1f)
        }

        val activeSyl = plan.syllables[lockedSyllableIdx.coerceIn(0, plan.syllables.lastIndex)]
        return LiveVocalSyncSnapshot(
            vocalEnergy = features.agcNormalizedVocal,
            vocalOnsetFlux = features.vocalOnsetFlux,
            isVoiceActive = isVoiceActive,
            autoDriftMs = totalAutoDriftMs,
            recommendedGlobalOffsetMs = totalAutoDriftMs,
            voiceAdjustedProgress = voiceCursorFrac,
            activeWordIndex = activeSyl.wordIndex,
            activeSyllableIndex = lockedSyllableIdx,
            activeSyllableFill = syllableInternalFill.coerceIn(0f, 1f),
            syncConfidence = confidence,
            syllableSnapCount = syllableSnapCount,
            frameState = frameState,
            localTempoRatio = localTempoRatio,
            isMelismaHolding = isMelismaHolding
        )
    }
}
