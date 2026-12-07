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
import com.example.orng.lyrics.VocalSyncMasterEngine

@Composable
fun WordIntactSyllableLine(
    lineText: String,
    voiceCursorFrac: Float,
    isActiveLine: Boolean,
    activeSyllableColor: Color,
    sungColor: Color,
    unsungColor: Color,
    textStyle: TextStyle,
    textAlign: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier
) {
    val smoothCursor by animateFloatAsState(
        targetValue = if (isActiveLine) voiceCursorFrac.coerceIn(0f, 1.02f) else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 780f
        ),
        label = "wordIntactSyllableCursor"
    )

    val spans = remember(lineText) { VocalSyncMasterEngine.analyzeIntactSyllables(lineText) }

    val styled = remember(
        lineText,
        spans,
        smoothCursor,
        isActiveLine,
        activeSyllableColor,
        sungColor,
        unsungColor
    ) {
        buildAnnotatedString {
            append(lineText)
            if (lineText.isEmpty()) return@buildAnnotatedString

            if (!isActiveLine) {
                addStyle(
                    SpanStyle(color = unsungColor, fontWeight = FontWeight.Medium),
                    0,
                    lineText.length
                )
                return@buildAnnotatedString
            }

            addStyle(
                SpanStyle(color = unsungColor, fontWeight = FontWeight.Medium),
                0,
                lineText.length
            )

            var activeIdx = spans.indexOfFirst {
                smoothCursor >= it.startFrac && smoothCursor <= it.endFrac
            }
            if (activeIdx < 0 && spans.isNotEmpty() && smoothCursor > 0f) {
                activeIdx = if (smoothCursor >= 1f) spans.lastIndex else 0
            }

            for (idx in spans.indices) {
                val sp = spans[idx]
                val s = sp.startChar.coerceIn(0, lineText.length)
                val e = sp.endChar.coerceIn(s, lineText.length)
                if (s >= e) continue

                when {
                    idx == activeIdx && smoothCursor > 0.001f -> {
                        addStyle(
                            SpanStyle(
                                color = activeSyllableColor,
                                fontWeight = FontWeight.Black,
                                shadow = Shadow(
                                    color = activeSyllableColor.copy(alpha = 0.38f),
                                    offset = Offset.Zero,
                                    blurRadius = 10f
                                )
                            ),
                            s,
                            e
                        )
                    }
                    idx < activeIdx || smoothCursor >= 0.992f -> {
                        addStyle(
                            SpanStyle(
                                color = sungColor,
                                fontWeight = FontWeight.Bold
                            ),
                            s,
                            e
                        )
                    }
                }
            }
        }
    }

    Text(
        text = styled,
        style = textStyle.copy(lineHeight = (textStyle.fontSize.value * 1.34f).sp),
        textAlign = textAlign,
        softWrap = true,
        modifier = modifier
    )
}
