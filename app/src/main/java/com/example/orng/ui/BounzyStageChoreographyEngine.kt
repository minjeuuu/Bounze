package com.example.orng.ui

import androidx.compose.runtime.Immutable
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class BounzyChoreographyFrame(
    val offsetXFraction: Float,
    val offsetYFraction: Float,
    val rotationDeg: Float,
    val scaleX: Float,
    val scaleY: Float,
    val earBounce: Float,
    val propGlow: Float,
    val particlePhase: Float,
    val expressionVariant: Int
)

enum class BounzyDanceRoutine(val label: String, val bpmRange: IntRange) {
    POP_BOUNCE("Pop Bounce", 105..132),
    EUROVISION_FINALE("Stage Finale", 118..148),
    KPOP_POINT_CHOREO("Point Choreo", 112..140),
    BALLAD_SWAY("Ballad Sway", 58..88),
    ROCK_HEADBANG("Rock Headbang", 130..185),
    CITY_POP_CRUISE("City Pop Cruise", 96..118),
    LOFI_NOD("Lo-Fi Nod", 65..92),
    CLUB_DROP("Club Drop", 124..160),
    JAZZ_SWING("Jazz Swing", 86..126),
    ACOUSTIC_STRUM("Acoustic Strum", 76..108)
}

object BounzyStageChoreographyEngine {

    fun pickRoutine(
        mood: BounzyMood,
        bpm: Float,
        energy: Float,
        title: String,
        artist: String
    ): BounzyDanceRoutine {
        val meta = "$title $artist".lowercase()
        return when {
            mood == BounzyMood.EUROVISION_STAGE_DIVA || mood == BounzyMood.FESTIVAL_CONFETTI_CANNON || mood == BounzyMood.FIREWORKS_FINALE ->
                BounzyDanceRoutine.EUROVISION_FINALE
            mood == BounzyMood.KPOP_LIGHTSTICK_WAVE || mood == BounzyMood.UPBEAT_PARTY_JUMP || mood == BounzyMood.BREAKDANCE_SPIN ->
                BounzyDanceRoutine.KPOP_POINT_CHOREO
            mood == BounzyMood.MIDNIGHT_CITY_POP || mood == BounzyMood.SYNTHWAVE_CRUISE || mood == BounzyMood.SUNSET_BEACH_SWAY ->
                BounzyDanceRoutine.CITY_POP_CRUISE
            mood == BounzyMood.HEADBANG_METAL || mood == BounzyMood.GUITAR_SHRED || mood == BounzyMood.AIR_GUITAR_SOLO || mood == BounzyMood.ROCK_HYPE ->
                BounzyDanceRoutine.ROCK_HEADBANG
            mood == BounzyMood.SAX_JAZZ_GROOVE || mood == BounzyMood.PIANO_VIRTUOSO || mood == BounzyMood.ORCHESTRA_GRAND_FINALE ->
                BounzyDanceRoutine.JAZZ_SWING
            mood == BounzyMood.ACOUSTIC_CAMPFIRE_STRUM || mood == BounzyMood.CHERRY_BLOSSOM_SWAY ->
                BounzyDanceRoutine.ACOUSTIC_STRUM
            mood == BounzyMood.LOFI_CAT_NAP || mood == BounzyMood.RAINY_LOFI || mood == BounzyMood.CHILL_LOFI_SIP || mood == BounzyMood.SLEEPY_CLOUD_DRIFT ->
                BounzyDanceRoutine.LOFI_NOD
            mood == BounzyMood.HEARTBROKEN_RAIN || mood == BounzyMood.EMOTIONAL_TEARS || mood == BounzyMood.SAD_CRYING || mood == BounzyMood.ROMANTIC_SWAY ->
                BounzyDanceRoutine.BALLAD_SWAY
            mood == BounzyMood.RAVE_BASS_DROP || mood == BounzyMood.BEATBOX_BOOMBOX || mood == BounzyMood.VINYL_SCRATCH_DUEL || energy > 0.78f ->
                BounzyDanceRoutine.CLUB_DROP
            meta.contains("eurovision") -> BounzyDanceRoutine.EUROVISION_FINALE
            bpm > 136f -> BounzyDanceRoutine.CLUB_DROP
            bpm in 1f..86f -> BounzyDanceRoutine.BALLAD_SWAY
            else -> BounzyDanceRoutine.POP_BOUNCE
        }
    }

    fun evaluateFrame(
        routine: BounzyDanceRoutine,
        phaseRad: Float,
        beatPulse: Float,
        vocalLevel: Float,
        energy: Float,
        tapBoost: Float = 0f
    ): BounzyChoreographyFrame {
        val p = phaseRad
        val b = beatPulse.coerceIn(0f, 1.4f)
        val v = vocalLevel.coerceIn(0f, 1f)
        val e = energy.coerceIn(0.15f, 1f)
        val s1 = sin(p)
        val c1 = cos(p)
        val s2 = sin(p * 2f)
        val c2 = cos(p * 2f)

        return when (routine) {
            BounzyDanceRoutine.EUROVISION_FINALE -> BounzyChoreographyFrame(
                offsetXFraction = c1 * 0.06f,
                offsetYFraction = -abs(s1) * (0.09f + b * 0.05f) - tapBoost * 0.08f,
                rotationDeg = s1 * 10f + c2 * 3f,
                scaleX = 1f + b * 0.08f - abs(s1) * 0.04f,
                scaleY = 1f - b * 0.06f + abs(s1) * 0.07f,
                earBounce = abs(s2) * (0.4f + b * 0.6f),
                propGlow = (0.55f + b * 0.45f).coerceIn(0f, 1f),
                particlePhase = (p / (2.0 * PI).toFloat()) % 1f,
                expressionVariant = if (v > 0.45f) 2 else 1
            )
            BounzyDanceRoutine.KPOP_POINT_CHOREO -> BounzyChoreographyFrame(
                offsetXFraction = sin(p) * 0.085f,
                offsetYFraction = -abs(sin(p * 2f)) * (0.075f + b * 0.045f) - tapBoost * 0.07f,
                rotationDeg = sin(p) * 12f,
                scaleX = 1f + (1f - abs(s2)) * 0.07f,
                scaleY = 1f - (1f - abs(s2)) * 0.05f + b * 0.05f,
                earBounce = abs(s1) * (0.5f + e * 0.5f),
                propGlow = (0.45f + b * 0.55f).coerceIn(0f, 1f),
                particlePhase = ((p * 1.5f) / (2.0 * PI).toFloat()) % 1f,
                expressionVariant = if (b > 0.6f) 3 else 1
            )
            BounzyDanceRoutine.BALLAD_SWAY -> BounzyChoreographyFrame(
                offsetXFraction = s1 * 0.045f,
                offsetYFraction = c1 * 0.022f - tapBoost * 0.04f,
                rotationDeg = s1 * 5.2f,
                scaleX = 1f + c1 * 0.025f,
                scaleY = 1f - c1 * 0.022f + v * 0.03f,
                earBounce = 0.15f + v * 0.25f,
                propGlow = (0.30f + v * 0.45f).coerceIn(0f, 1f),
                particlePhase = ((p * 0.5f) / (2.0 * PI).toFloat()) % 1f,
                expressionVariant = if (v > 0.35f) 4 else 0
            )
            BounzyDanceRoutine.ROCK_HEADBANG -> BounzyChoreographyFrame(
                offsetXFraction = c2 * 0.05f,
                offsetYFraction = -abs(s2) * (0.10f + b * 0.06f) - tapBoost * 0.09f,
                rotationDeg = s2 * 16f,
                scaleX = 1f + b * 0.10f,
                scaleY = 1f - b * 0.09f,
                earBounce = abs(s2) * 0.95f,
                propGlow = (0.50f + b * 0.50f).coerceIn(0f, 1f),
                particlePhase = ((p * 2f) / (2.0 * PI).toFloat()) % 1f,
                expressionVariant = 3
            )
            BounzyDanceRoutine.CITY_POP_CRUISE -> BounzyChoreographyFrame(
                offsetXFraction = s1 * 0.07f,
                offsetYFraction = c2 * 0.035f - tapBoost * 0.05f,
                rotationDeg = c1 * 6.5f,
                scaleX = 1f + s2 * 0.035f,
                scaleY = 1f - s2 * 0.03f,
                earBounce = 0.30f + b * 0.35f,
                propGlow = (0.50f + abs(s1) * 0.4f).coerceIn(0f, 1f),
                particlePhase = (p / (2.0 * PI).toFloat()) % 1f,
                expressionVariant = 2
            )
            BounzyDanceRoutine.LOFI_NOD -> BounzyChoreographyFrame(
                offsetXFraction = s1 * 0.022f,
                offsetYFraction = (s1 * 0.5f + 0.5f) * 0.028f - tapBoost * 0.04f,
                rotationDeg = s1 * 3.8f,
                scaleX = 1f + (1f - abs(s1)) * 0.02f,
                scaleY = 1f - (1f - abs(s1)) * 0.02f,
                earBounce = 0.12f,
                propGlow = 0.35f,
                particlePhase = ((p * 0.4f) / (2.0 * PI).toFloat()) % 1f,
                expressionVariant = 0
            )
            BounzyDanceRoutine.CLUB_DROP -> BounzyChoreographyFrame(
                offsetXFraction = s1 * 0.075f,
                offsetYFraction = -abs(s2) * (0.11f + b * 0.07f) - tapBoost * 0.10f,
                rotationDeg = c1 * 13f,
                scaleX = 1f + b * 0.12f,
                scaleY = 1f - b * 0.10f,
                earBounce = (0.4f + b * 0.6f).coerceIn(0f, 1f),
                propGlow = (0.60f + b * 0.40f).coerceIn(0f, 1f),
                particlePhase = ((p * 2.2f) / (2.0 * PI).toFloat()) % 1f,
                expressionVariant = 3
            )
            BounzyDanceRoutine.JAZZ_SWING -> BounzyChoreographyFrame(
                offsetXFraction = sin(p) * 0.06f,
                offsetYFraction = -abs(sin(p * 1.5f)) * 0.045f - tapBoost * 0.05f,
                rotationDeg = cos(p) * 7.5f,
                scaleX = 1f + b * 0.04f,
                scaleY = 1f - b * 0.03f,
                earBounce = 0.25f + b * 0.35f,
                propGlow = (0.40f + v * 0.40f).coerceIn(0f, 1f),
                particlePhase = (p / (2.0 * PI).toFloat()) % 1f,
                expressionVariant = 2
            )
            BounzyDanceRoutine.ACOUSTIC_STRUM -> BounzyChoreographyFrame(
                offsetXFraction = s1 * 0.038f,
                offsetYFraction = -abs(s1) * 0.04f - tapBoost * 0.05f,
                rotationDeg = s1 * 6f,
                scaleX = 1f + b * 0.03f,
                scaleY = 1f - b * 0.025f,
                earBounce = 0.22f + b * 0.25f,
                propGlow = (0.45f + abs(c1) * 0.35f).coerceIn(0f, 1f),
                particlePhase = ((p * 0.7f) / (2.0 * PI).toFloat()) % 1f,
                expressionVariant = 1
            )
            BounzyDanceRoutine.POP_BOUNCE -> BounzyChoreographyFrame(
                offsetXFraction = s1 * 0.055f,
                offsetYFraction = -abs(s1) * (0.075f + b * 0.045f) - tapBoost * 0.07f,
                rotationDeg = s1 * 8.5f,
                scaleX = 1f + b * 0.065f,
                scaleY = 1f - b * 0.055f,
                earBounce = 0.30f + b * 0.50f,
                propGlow = (0.40f + b * 0.50f).coerceIn(0f, 1f),
                particlePhase = (p / (2.0 * PI).toFloat()) % 1f,
                expressionVariant = 1
            )
        }
    }
}
