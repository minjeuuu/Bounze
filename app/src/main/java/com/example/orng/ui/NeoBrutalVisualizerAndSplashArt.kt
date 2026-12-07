package com.example.orng.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin

/**
 * Adds punchy Neo-Brutalist geometric stamps, halftone grids, starburst stickers,
 * and beat-reactive thick-stroke frames onto both the Splash Screen and Visualizers.
 */
@Composable
fun NeoBrutalReactiveArtOverlay(
    beatPulse: Float,
    phaseRad: Float,
    accentA: Color = Color(0xFFCCFF00),
    accentB: Color = Color(0xFFFF5C93),
    accentC: Color = Color(0xFF7CD4FF),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val pulse = beatPulse.coerceIn(0f, 1.5f)

        // Subtle Neo-Brutalist halftone corner dots
        val dotStep = 22f
        for (gx in 0..5) {
            for (gy in 0..5) {
                drawCircle(
                    color = accentA.copy(alpha = 0.16f + pulse * 0.12f),
                    radius = 2.6f + pulse * 1.4f,
                    center = Offset(24f + gx * dotStep, 24f + gy * dotStep)
                )
            }
        }

        // Orbiting hard-shadow geometric stickers
        val stickerSize = 34f + pulse * 14f
        val orbitX = w * 0.84f + cos(phaseRad) * 14f
        val orbitY = h * 0.18f + sin(phaseRad) * 14f
        rotate(degrees = (phaseRad * 32f) % 360f, pivot = Offset(orbitX, orbitY)) {
            drawRoundRect(
                color = Color.Black,
                topLeft = Offset(orbitX - stickerSize / 2f + 5f, orbitY - stickerSize / 2f + 5f),
                size = Size(stickerSize, stickerSize),
                cornerRadius = CornerRadius(8f, 8f)
            )
            drawRoundRect(
                color = accentB,
                topLeft = Offset(orbitX - stickerSize / 2f, orbitY - stickerSize / 2f),
                size = Size(stickerSize, stickerSize),
                cornerRadius = CornerRadius(8f, 8f)
            )
            drawRoundRect(
                color = Color.Black,
                topLeft = Offset(orbitX - stickerSize / 2f, orbitY - stickerSize / 2f),
                size = Size(stickerSize, stickerSize),
                cornerRadius = CornerRadius(8f, 8f),
                style = Stroke(width = 4f)
            )
        }

        // Bottom-left reactive cyan ring stamp
        val ringCenter = Offset(w * 0.14f, h * 0.82f)
        drawCircle(
            color = Color.Black,
            radius = 22f + pulse * 10f,
            center = ringCenter + Offset(4f, 4f)
        )
        drawCircle(
            color = accentC,
            radius = 22f + pulse * 10f,
            center = ringCenter
        )
        drawCircle(
            color = Color.Black,
            radius = 22f + pulse * 10f,
            center = ringCenter,
            style = Stroke(width = 4f)
        )
    }
}
