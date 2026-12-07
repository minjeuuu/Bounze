package com.example.orng.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NeoBrutalReactiveArtOverlay(
    beatPulse: Float,
    phaseRad: Float,
    accentA: Color = Color(0xFFCCFF00),
    accentB: Color = Color(0xFFFF4F9A),
    accentC: Color = Color(0xFF7CD4FF),
    accentD: Color = Color(0xFFFFD84D),
    inkColor: Color = Color(0xFF0B0B0F),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val pulse = beatPulse.coerceIn(0f, 1.5f)
        val strokePx = 2.6.dp.toPx()

        val dotStep = 26.dp.toPx()
        var y = dotStep * 0.5f
        var rIdx = 0
        while (y < size.height) {
            var x = if (rIdx % 2 == 0) dotStep * 0.5f else dotStep
            while (x < size.width) {
                val edgeDist = minOf(x, size.width - x, y, size.height - y)
                if (edgeDist < size.minDimension * 0.25f) {
                    drawCircle(
                        color = inkColor.copy(alpha = 0.09f),
                        radius = (1.6f + pulse * 0.9f).dp.toPx(),
                        center = Offset(x, y)
                    )
                }
                x += dotStep
            }
            y += dotStep
            rIdx++
        }

        drawStarburstBadge(
            center = Offset(size.width * 0.12f, size.height * 0.14f),
            radius = (20f + pulse * 9f).dp.toPx(),
            rotationDeg = phaseRad * 28f,
            fill = accentA,
            ink = inkColor,
            strokePx = strokePx
        )

        drawLightningBoltBadge(
            center = Offset(size.width * 0.13f, size.height * 0.84f),
            radius = (19f + pulse * 7f).dp.toPx(),
            rotationDeg = -14f + sin(phaseRad) * 8f,
            fill = accentD,
            ink = inkColor,
            strokePx = strokePx
        )

        val discRadius = (22f + pulse * 6.5f).dp.toPx()
        val discCenter = Offset(size.width * 0.87f, size.height * 0.84f)
        drawCircle(inkColor, discRadius, discCenter + Offset(3.dp.toPx(), 3.dp.toPx()))
        drawCircle(inkColor, discRadius, discCenter)
        drawCircle(accentB, discRadius * 0.44f, discCenter)
        drawCircle(inkColor, discRadius * 0.14f, discCenter)

        val pillW = (46f + pulse * 6f).dp.toPx()
        val pillH = 22.dp.toPx()
        val pillTL = Offset(size.width * 0.86f - pillW * 0.5f, size.height * 0.14f - pillH * 0.5f)
        rotate(degrees = 10f + sin(phaseRad) * 6f, pivot = pillTL + Offset(pillW * 0.5f, pillH * 0.5f)) {
            drawRoundRect(inkColor, pillTL + Offset(3.dp.toPx(), 3.dp.toPx()), Size(pillW, pillH), CornerRadius(8.dp.toPx()))
            drawRoundRect(accentC, pillTL, Size(pillW, pillH), CornerRadius(8.dp.toPx()))
            drawRoundRect(inkColor, pillTL, Size(pillW, pillH), CornerRadius(8.dp.toPx()), style = Stroke(strokePx))
        }

        val pad = 12.dp.toPx()
        val arm = (14f + pulse * 4f).dp.toPx()
        val corners = listOf(
            Offset(pad, pad) to Pair(Offset(arm, 0f), Offset(0f, arm)),
            Offset(size.width - pad, pad) to Pair(Offset(-arm, 0f), Offset(0f, arm)),
            Offset(pad, size.height - pad) to Pair(Offset(arm, 0f), Offset(0f, -arm)),
            Offset(size.width - pad, size.height - pad) to Pair(Offset(-arm, 0f), Offset(0f, -arm))
        )
        for ((origin, dirs) in corners) {
            drawLine(inkColor, origin, origin + dirs.first, strokeWidth = strokePx, cap = StrokeCap.Square)
            drawLine(inkColor, origin, origin + dirs.second, strokeWidth = strokePx, cap = StrokeCap.Square)
        }
    }
}

private fun DrawScope.drawStarburstBadge(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    fill: Color,
    ink: Color,
    strokePx: Float
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val pts = 8
        val path = Path()
        for (i in 0 until pts * 2) {
            val r = if (i % 2 == 0) radius else radius * 0.48f
            val angle = i * PI / pts
            val x = center.x + (cos(angle) * r).toFloat()
            val y = center.y + (sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, fill)
        drawPath(path, ink, style = Stroke(width = strokePx, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawLightningBoltBadge(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    fill: Color,
    ink: Color,
    strokePx: Float
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val p = Path().apply {
            moveTo(center.x + radius * 0.14f, center.y - radius)
            lineTo(center.x - radius * 0.48f, center.y + radius * 0.08f)
            lineTo(center.x + radius * 0.04f, center.y + radius * 0.08f)
            lineTo(center.x - radius * 0.18f, center.y + radius)
            lineTo(center.x + radius * 0.48f, center.y - radius * 0.10f)
            lineTo(center.x - radius * 0.04f, center.y - radius * 0.10f)
            close()
        }
        drawPath(p, fill)
        drawPath(p, ink, style = Stroke(width = strokePx, join = StrokeJoin.Round))
    }
}
