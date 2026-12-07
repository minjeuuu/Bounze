package com.example.orng.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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

@Immutable
data class IntactSyllableSpan(
    val startChar: Int,
    val endChar: Int,
    val startFrac: Float,
    val endFrac: Float
)

object WordIntactSyllableEngine {

    private val vowelClusterRx = Regex("[aeiouyAEIOUYáéíóúÁÉÍÓÚàèìòùÀÈÌÒÙâêîôûÂÊÎÔÛäëïöüÄËÏÖÜãõÃÕ]+")

    fun computeSpans(text: String): List<IntactSyllableSpan> {
        if (text.isBlank()) return emptyList()
        val rawRanges = mutableListOf<IntRange>()
        var i = 0
        while (i < text.length) {
            if (text[i].isWhitespace()) {
                i++
                continue
            }
            val start = i
            while (i < text.length && !text[i].isWhitespace()) i++
            val word = text.substring(start, i)
            rawRanges.addAll(sliceWordCharRanges(word, start))
        }
        if (rawRanges.isEmpty()) return emptyList()

        val totalWeight = rawRanges.sumOf { (it.last - it.first + 1).coerceAtLeast(1) }.toFloat()
        var acc = 0f
        return rawRanges.map { r ->
            val w = (r.last - r.first + 1).coerceAtLeast(1).toFloat() / totalWeight
            val s = IntactSyllableSpan(
                startChar = r.first,
                endChar = r.last + 1,
                startFrac = acc,
                endFrac = (acc + w).coerceAtMost(1f)
            )
            acc += w
            s
        }
    }

    private fun sliceWordCharRanges(word: String, baseOffset: Int): List<IntRange> {
        val hasCjkOrKana = word.any { ch ->
            val c = ch.code
            c in 0x3040..0x30FF || c in 0x4E00..0x9FFF || c in 0xAC00..0xD7AF
        }
        if (hasCjkOrKana) {
            return word.indices.map { idx -> (baseOffset + idx)..(baseOffset + idx) }
        }
        if (word.length <= 3) {
            return listOf(baseOffset until (baseOffset + word.length))
        }
        val vowels = vowelClusterRx.findAll(word).toList()
        if (vowels.size <= 1) {
            return listOf(baseOffset until (baseOffset + word.length))
        }
        val out = mutableListOf<IntRange>()
        var start = 0
        for (idx in 0 until vowels.size - 1) {
            val curEnd = vowels[idx].range.last + 1
            val nextStart = vowels[idx + 1].range.first
            val gap = nextStart - curEnd
            val cut = (if (gap <= 1) curEnd else curEnd + (gap / 2)).coerceIn(start + 1, word.length - 1)
            out.add((baseOffset + start) until (baseOffset + cut))
            start = cut
        }
        if (start < word.length) {
            out.add((baseOffset + start) until (baseOffset + word.length))
        }
        return out
    }
}

@Composable
fun WordIntactSyllableText(
    text: String,
    progress: Float,
    activeColor: Color,
    sungColor: Color,
    upcomingColor: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start,
    glowColor: Color = Color.Transparent
) {
    val cleanText = remember(text) { text.replace("\u2014", " ").replace("\u2013", " ") }
    val spans = remember(cleanText) { WordIntactSyllableEngine.computeSpans(cleanText) }
    val smoothProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium),
        label = "word_intact_progress"
    )

    val annotated = remember(cleanText, spans, smoothProgress, activeColor, sungColor, upcomingColor, glowColor) {
        buildAnnotatedString {
            append(cleanText)
            addStyle(
                SpanStyle(color = upcomingColor, fontWeight = FontWeight.Medium),
                start = 0,
                end = cleanText.length
            )
            for (span in spans) {
                val s = span.startChar.coerceIn(0, cleanText.length)
                val e = span.endChar.coerceIn(s, cleanText.length)
                if (s == e) continue
                when {
                    smoothProgress >= span.startFrac && smoothProgress <= span.endFrac -> {
                        addStyle(
                            SpanStyle(
                                color = activeColor,
                                fontWeight = FontWeight.Black,
                                shadow = if (glowColor != Color.Transparent) {
                                    Shadow(color = glowColor, offset = Offset(0f, 2f), blurRadius = 8f)
                                } else null
                            ),
                            start = s,
                            end = e
                        )
                    }
                    smoothProgress > span.endFrac -> {
                        addStyle(
                            SpanStyle(color = sungColor, fontWeight = FontWeight.Bold),
                            start = s,
                            end = e
                        )
                    }
                }
            }
        }
    }

    Text(
        text = annotated,
        style = style.copy(lineHeight = (style.fontSize.value.coerceAtLeast(16f) * 1.32f).sp),
        textAlign = textAlign,
        softWrap = true,
        modifier = modifier
    )
}
