package com.example.orng.lyrics

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import kotlin.math.abs

data class WordIntactSyllableSpan(
    val startChar: Int,
    val endChar: Int,
    val startFrac: Float,
    val endFrac: Float,
    val vowelWeight: Float,
    val isWordBoundary: Boolean
)

/**
 * BOUNZE! Vocal Sync Precision Master Engine
 *
 * Solves out-of-sync vocals & broken mid-word syllable cuts:
 *  - Dynamically detects speaker (148ms), wired (125ms), USB DAC (115ms),
 *    BLE Audio (190ms), and Bluetooth A2DP (235ms) playback latency.
 *  - Computes linguistic vowel-nucleus, diphthong, East Asian mora (merging
 *    Japanese small kana & prolongation marks), and punctuation breath weights
 *    without ever inserting artificial spaces or splitting words across boxes.
 *  - Fuses real-time vocal energy & onset flux with timeline progress under a
 *    strict monotonic forward lock so highlighted syllables stay glued to the voice.
 */
object VocalSyncMasterEngine {

    private val latinVowels = setOf(
        'a', 'e', 'i', 'o', 'u', 'y',
        'á', 'é', 'í', 'ó', 'ú', 'à', 'è', 'ì', 'ò', 'ù',
        'â', 'ê', 'î', 'ô', 'û', 'ä', 'ë', 'ï', 'ö', 'ü', 'ā', 'ē', 'ī', 'ō', 'ū'
    )

    private val breathPunctuation = setOf(',', ';', '—', '–', '…', '.', '!', '?')

    private val smallKanaOrProlong = setOf(
        'ゃ', 'ゅ', 'ょ', 'ぁ', 'ぃ', 'ぅ', 'ぇ', 'ぉ', 'っ', 'ゎ',
        'ャ', 'ュ', 'ョ', 'ァ', 'ィ', 'ゥ', 'ェ', 'ォ', 'ッ', 'ヮ', 'ー', '・'
    )

    @Volatile private var cachedRouteLeadMs: Long = 148L
    @Volatile private var lastRouteProbeMs: Long = 0L

    fun getAudioOutputLeadMs(context: Context?): Long {
        if (context == null) return cachedRouteLeadMs
        val now = System.currentTimeMillis()
        if (now - lastRouteProbeMs < 2_500L) return cachedRouteLeadMs
        lastRouteProbeMs = now
        cachedRouteLeadMs = runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return@runCatching 148L
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val outs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                when {
                    outs.any { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP } -> 235L
                    outs.any {
                        it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                            it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
                    } -> 190L
                    outs.any {
                        it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                            it.type == AudioDeviceInfo.TYPE_USB_DEVICE
                    } -> 115L
                    outs.any {
                        it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
                    } -> 125L
                    else -> 148L
                }
            } else {
                148L
            }
        }.getOrDefault(148L)
        return cachedRouteLeadMs
    }

    fun analyzeIntactSyllables(lineText: String): List<WordIntactSyllableSpan> {
        if (lineText.isBlank()) return emptyList()

        data class RawSpan(val s: Int, val e: Int, val weight: Float, val wordEnd: Boolean)
        val raw = mutableListOf<RawSpan>()

        var i = 0
        val n = lineText.length
        while (i < n) {
            if (lineText[i].isWhitespace()) {
                i++
                continue
            }
            val wStart = i
            while (i < n && !lineText[i].isWhitespace()) i++
            val wEnd = i
            val word = lineText.substring(wStart, wEnd)
            val tailBreath = if (word.lastOrNull() in breathPunctuation) 0.58f else 0f

            val hasEastAsian = word.any { ch ->
                val c = ch.code
                c in 0xAC00..0xD7AF || c in 0x3040..0x30FF || c in 0x4E00..0x9FFF || c in 0x3400..0x4DBF
            }
            if (hasEastAsian) {
                var k = wStart
                while (k < wEnd) {
                    var endK = k + 1
                    while (endK < wEnd && lineText[endK] in smallKanaOrProlong) {
                        endK++
                    }
                    val moraHold = if (endK - k > 1) 0.45f else 0f
                    val isEnd = endK == wEnd
                    raw.add(RawSpan(k, endK, 1.0f + moraHold + (if (isEnd) tailBreath else 0f), isEnd))
                    k = endK
                }
                continue
            }

            val letterCount = word.count { it.isLetter() }
            if (letterCount <= 3) {
                raw.add(RawSpan(wStart, wEnd, 0.92f + tailBreath, true))
                continue
            }

            var segStart = 0
            var idx = 0
            while (idx < word.length) {
                if (word[idx].lowercaseChar() in latinVowels) {
                    val vStart = idx
                    while (idx + 1 < word.length && word[idx + 1].lowercaseChar() in latinVowels) {
                        idx++
                    }
                    val vowelCluster = idx - vStart + 1
                    var nextV = idx + 1
                    while (nextV < word.length && word[nextV].lowercaseChar() !in latinVowels) {
                        nextV++
                    }
                    if (nextV < word.length) {
                        val consCount = nextV - (idx + 1)
                        val splitAt = when {
                            consCount <= 1 -> idx + 1
                            consCount == 2 -> idx + 2
                            else -> idx + 1 + (consCount / 2)
                        }
                        if (splitAt > segStart && splitAt < word.length) {
                            val w = 0.85f + (vowelCluster * 0.28f) + ((splitAt - segStart) * 0.055f)
                            raw.add(RawSpan(wStart + segStart, wStart + splitAt, w, false))
                            segStart = splitAt
                            idx = splitAt
                            continue
                        }
                    }
                }
                idx++
            }
            if (segStart < word.length) {
                val tail = word.substring(segStart)
                val vCount = tail.count { it.lowercaseChar() in latinVowels }.coerceAtLeast(1)
                val w = 0.95f + (vCount * 0.30f) + tailBreath
                raw.add(RawSpan(wStart + segStart, wEnd, w, true))
            }
        }

        if (raw.isEmpty()) return emptyList()

        // Slight phrase-final sustain on the final syllable of every vocal phrase
        val last = raw.lastIndex
        val weighted = raw.mapIndexed { idx, seg ->
            val endHold = if (idx == last) 1.24f else 1.0f
            seg.copy(weight = seg.weight * endHold)
        }
        val total = weighted.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(0.01f)
        var acc = 0f
        return weighted.map { seg ->
            val sf = acc / total
            acc += seg.weight
            val ef = (acc / total).coerceAtMost(1.0f)
            WordIntactSyllableSpan(seg.s, seg.e, sf, ef, seg.weight, seg.wordEnd)
        }
    }

    fun computeLockedCursor(
        baselineFrac: Float,
        previousCursor: Float,
        vocalEnergy: Float,
        vocalOnset: Float,
        isPlaying: Boolean,
        seekedBackward: Boolean
    ): Float {
        val base = baselineFrac.coerceIn(0f, 1f)
        if (!isPlaying || seekedBackward) return base

        val energyOffset = when {
            vocalEnergy < 0.13f -> -0.032f
            vocalOnset > 0.42f -> +0.036f
            else -> ((vocalEnergy.coerceIn(0f, 1f) - 0.35f) * 0.062f).coerceIn(-0.048f, 0.058f)
        }
        val clamped = (base + energyOffset).coerceIn(
            (base - 0.060f).coerceAtLeast(0f),
            (base + 0.060f).coerceAtMost(1f)
        )
        val smooth = previousCursor + (clamped - previousCursor) * 0.36f
        return if (abs(base - previousCursor) > 0.20f) {
            base
        } else {
            smooth.coerceAtLeast(previousCursor).coerceIn(0f, 1f)
        }
    }
}
