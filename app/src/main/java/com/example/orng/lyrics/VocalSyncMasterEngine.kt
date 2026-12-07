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

    @Volatile private var cachedVisualLeadMs: Long = 85L
    @Volatile private var lastProbeMs: Long = 0L

    fun getVisualAnticipationLeadMs(context: Context?): Long {
        if (context == null) return cachedVisualLeadMs
        val now = System.currentTimeMillis()
        if (now - lastProbeMs < 2_500L) return cachedVisualLeadMs
        lastProbeMs = now
        cachedVisualLeadMs = runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return@runCatching 85L
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val outs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                when {
                    outs.any { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP } -> 165L
                    outs.any {
                        it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                            it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
                    } -> 125L
                    outs.any {
                        it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                            it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
                    } -> 65L
                    else -> 85L
                }
            } else {
                85L
            }
        }.getOrDefault(85L)
        return cachedVisualLeadMs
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
            val tailBreath = if (word.lastOrNull() in breathPunctuation) 0.52f else 0f

            val hasEastAsian = word.any { ch ->
                val c = ch.code
                c in 0xAC00..0xD7AF || c in 0x3040..0x30FF || c in 0x4E00..0x9FFF || c in 0x3400..0x4DBF
            }
            if (hasEastAsian) {
                var k = wStart
                while (k < wEnd) {
                    var endK = k + 1
                    while (endK < wEnd && lineText[endK] in smallKanaOrProlong) endK++
                    val moraHold = if (endK - k > 1) 0.40f else 0f
                    val isEnd = endK == wEnd
                    raw.add(RawSpan(k, endK, 1.0f + moraHold + (if (isEnd) tailBreath else 0f), isEnd))
                    k = endK
                }
                continue
            }

            val letters = word.count { it.isLetter() }
            if (letters <= 4) {
                raw.add(RawSpan(wStart, wEnd, 0.95f + tailBreath, true))
                continue
            }

            var segStart = 0
            var idx = 0
            while (idx < word.length) {
                if (word[idx].lowercaseChar() in latinVowels) {
                    val vStart = idx
                    while (idx + 1 < word.length && word[idx + 1].lowercaseChar() in latinVowels) idx++
                    val vowelCluster = idx - vStart + 1
                    var nextV = idx + 1
                    while (nextV < word.length && word[nextV].lowercaseChar() !in latinVowels) nextV++
                    if (nextV < word.length) {
                        val consCount = nextV - (idx + 1)
                        val splitAt = when {
                            consCount <= 1 -> idx + 1
                            consCount == 2 -> idx + 2
                            else -> idx + 1 + (consCount / 2)
                        }
                        if (splitAt > segStart && splitAt < word.length) {
                            val w = 0.88f + (vowelCluster * 0.25f) + ((splitAt - segStart) * 0.05f)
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
                raw.add(RawSpan(wStart + segStart, wEnd, 0.96f + (vCount * 0.26f) + tailBreath, true))
            }
        }

        if (raw.isEmpty()) return emptyList()
        val last = raw.lastIndex
        val weighted = raw.mapIndexed { idx, seg ->
            seg.copy(weight = seg.weight * if (idx == last) 1.18f else 1.0f)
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

    fun computeExactCursor(
        lineProgressFrac: Float,
        previousCursor: Float,
        vocalEnergy: Float,
        vocalOnset: Float,
        isPlaying: Boolean,
        seekedBackward: Boolean
    ): Float {
        val base = lineProgressFrac.coerceIn(0f, 1f)
        if (!isPlaying || seekedBackward || abs(base - previousCursor) > 0.16f) return base

        val microNudge = when {
            vocalOnset > 0.46f -> +0.024f
            vocalEnergy < 0.11f -> -0.014f
            else -> ((vocalEnergy.coerceIn(0f, 1f) - 0.36f) * 0.036f).coerceIn(-0.025f, 0.030f)
        }
        val target = (base + microNudge).coerceIn(
            (base - 0.035f).coerceAtLeast(0f),
            (base + 0.038f).coerceAtMost(1f)
        )
        val blended = previousCursor + (target - previousCursor) * 0.52f
        return blended.coerceAtLeast(previousCursor).coerceIn(0f, 1f)
    }
}
