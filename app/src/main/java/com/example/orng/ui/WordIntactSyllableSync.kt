package com.example.orng.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp

data class IntactSyllableSpan(
    val startChar: Int,
    val endChar: Int,
    val startFrac: Float,
    val endFrac: Float
)

fun buildWordIntactSyllableSpans(lineText: String): List<IntactSyllableSpan> {
    if (lineText.isBlank()) return emptyList()
    val vowels = setOf(
        'a', 'e', 'i', 'o', 'u', 'y',
        'á', 'é', 'í', 'ó', 'ú', 'à', 'è', 'ì', 'ò', 'ù', 'â', 'ê', 'î', 'ô', 'û', 'ä', 'ë', 'ï', 'ö', 'ü'
    )
    val rawRanges = mutableListOf<Pair<Int, Int>>()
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
        val isCjkOrHangul = word.any { ch ->
            val c = ch.code
            c in 0xAC00..0xD7AF || c in 0x3040..0x30FF || c in 0x4E00..0x9FFF
        }
        if (isCjkOrHangul) {
            for (k in wStart until wEnd) rawRanges.add(k to (k + 1))
            continue
        }
        if (word.length <= 3) {
            rawRanges.add(wStart to wEnd)
            continue
        }
        var segStart = 0
        var idx = 0
        while (idx < word.length) {
            if (word[idx].lowercaseChar() in vowels) {
                while (idx + 1 < word.length && word[idx + 1].lowercaseChar() in vowels) idx++
                var nextV = idx + 1
                while (nextV < word.length && word[nextV].lowercaseChar() !in vowels) nextV++
                if (nextV < word.length) {
                    val cCount = nextV - (idx + 1)
                    val split = if (cCount <= 1) idx + 1 else idx + 1 + (cCount / 2)
                    if (split > segStart && split < word.length) {
                        rawRanges.add((wStart + segStart) to (wStart + split))
                        segStart = split
                        idx = split
                        continue
                    }
                }
            }
            idx++
        }
        if (segStart < word.length) rawRanges.add((wStart + segStart) to wEnd)
    }

    val total = rawRanges.sumOf { (it.second - it.first).coerceAtLeast(1) }.coerceAtLeast(1)
    var acc = 0
    return rawRanges.map { (s, e) ->
        val w = (e - s).coerceAtLeast(1)
        val sf = acc.toFloat() / total.toFloat()
        acc += w
        val ef = acc.toFloat() / total.toFloat()
        IntactSyllableSpan(s, e, sf, ef)
    }
}

/**
 * Keeps every word completely intact in ONE AnnotatedString Text block while
 * bolding the currently sung syllable in real time with smooth spring tracking.
 */
@Composable
fun WordIntactSyllableText(
    lineText: String,
    voiceCursorFrac: Float,
    isActiveLine: Boolean,
    activeColor: Color,
    sungColor: Color,
    unsungColor: Color,
    style: TextStyle,
    textAlign: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier
) {
    val cursor by animateFloatAsState(
        targetValue = voiceCursorFrac.coerceIn(0f, 1.02f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "intactSyllableCursor"
    )
    val spans = remember(lineText) { buildWordIntactSyllableSpans(lineText) }
    val annotated = remember(lineText, spans, cursor, isActiveLine, activeColor, sungColor, unsungColor) {
        buildAnnotatedString {
            append(lineText)
            if (!isActiveLine) {
                addStyle(SpanStyle(color = unsungColor, fontWeight = FontWeight.Medium), 0, lineText.length)
                return@buildAnnotatedString
            }
            addStyle(SpanStyle(color = unsungColor, fontWeight = FontWeight.Normal), 0, lineText.length)
            for (sp in spans) {
                val s = sp.startChar.coerceIn(0, lineText.length)
                val e = sp.endChar.coerceIn(s, lineText.length)
                if (s >= e) continue
                when {
                    cursor >= sp.startFrac && cursor <= sp.endFrac + 0.018f -> {
                        addStyle(
                            SpanStyle(
                                color = activeColor,
                                fontWeight = FontWeight.Black,
                                shadow = Shadow(
                                    color = activeColor.copy(alpha = 0.42f),
                                    offset = Offset.Zero,
                                    blurRadius = 10f
                                )
                            ),
                            s,
                            e
                        )
                    }
                    cursor > sp.endFrac -> {
                        addStyle(
                            SpanStyle(color = sungColor, fontWeight = FontWeight.SemiBold),
                            s,
                            e
                        )
                    }
                }
            }
        }
    }
    Text(
        text = annotated,
        style = style.copy(lineHeight = (style.fontSize.value * 1.32f).sp),
        textAlign = textAlign,
        softWrap = true,
        modifier = modifier
    )
}
