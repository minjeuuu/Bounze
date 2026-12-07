package com.example.orng.ui

import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class BounzyMood(val label: String) {
    HAPPY_BOUNCE("BOUNCING"),
    RUNNING("SPRINTING"),
    LISTENING_VIBE("VIBING"),
    ANGRY_STOMP("GRUMPY!"),
    SLEEPY_ZZZ("SLEEPY"),
    DANCING_GROOVE("DANCING"),
    DJ_SCRATCH("DJ MODE"),
    EXCITED_JUMP("HYPED!"),
    SHADES_COOL("COOL"),
    LOADING_SPIN("LOADING"),
    WINK_GUIDE("GUIDE"),
    CELEBRATE("PARTY!"),
    SAD_CRYING("FEELS"),
    ROCK_HYPE("ROCK ON!"),
    SINGING_KARAOKE("SINGING!"),
    READING_BOOK("READING"),
    SEARCH_DETECTIVE("FINDING"),
    FLOATING_ZEN("ZEN FOCUS"),
    PAINTING_STUDIO("CREATING"),
    WAVE_GREETING("HELLO!"),
    GUITAR_SHRED("SHREDDING!"),
    CONDUCTOR_MAESTRO("MAESTRO"),
    VINYL_SPIN_HUG("VINYL LOVE"),
    KARAOKE_STAR("SUPERSTAR"),
    HEART_EYES_LOVE("IN LOVE!"),
    DISCO_FEVER("DISCO!"),
    RAINY_LOFI("LO-FI RAIN"),
    CROWN_CHAMPION("CHAMPION!"),
    SYNTH_KEYTAR("SYNTH JAM!"),
    CASSETTE_BOOGIE("TAPE JAM"),
    MOONWALK_SLIDE("MOONWALK!"),
    DRUMMER_BEAT("DRUM SOLO!"),
    RADIO_TUNER("ON AIR!"),
    STAR_GAZER("STAR GAZE"),
    FIRE_FLAME_HYPE("ON FIRE!"),
    BUBBLE_CHILL("BUBBLY!"),
    CAST_BEAM("CASTING!"),
    VINYL_CRATE("DIGGIN'!"),
    HEARTBROKEN_RAIN("HEARTBREAK"),
    RAVE_BASS_DROP("BASS DROP!"),
    SLOWED_REVERB_FLOAT("SLOWED"),
    ROMANTIC_SWAY("ROMANTIC"),
    CHILL_LOFI_SIP("LO-FI CHILL"),
    SPEED_DEMON_HYPER("HYPER!"),
    UPBEAT_PARTY_JUMP("DANCE PARTY!"),
    EMOTIONAL_TEARS("CRYING"),
    AIR_GUITAR_SOLO("AIR GUITAR!"),
    BREAKDANCE_SPIN("BREAKDANCE!"),
    HEADBANG_METAL("HEADBANG!"),
    PIANO_VIRTUOSO("PIANO SOLO"),
    SAX_JAZZ_GROOVE("JAZZ SAX"),
    VIOLIN_EMOTE("ORCHESTRA"),
    SKATEBOARD_CRUISE("SKATE VIBE"),
    GAMER_COMBO("GAMER MODE"),
    ASTRONAUT_ZERO_G("ZERO-G!"),
    COFFEE_MORNING_VIBE("MORNING SIP"),
    SUNSET_BEACH_SWAY("SUNSET WAVE"),
    CYBER_GLITCH_PULSE("CYBER PULSE"),
    FIREWORKS_FINALE("FINALE!"),
    SLEEPY_CLOUD_DRIFT("DREAMY"),
    EUROVISION_STAGE_DIVA("STAGE DIVA"),
    KPOP_LIGHTSTICK_WAVE("LIGHTSTICK"),
    LOFI_CAT_NAP("CAT NAP"),
    SYNTHWAVE_CRUISE("SYNTHWAVE"),
    ORCHESTRA_GRAND_FINALE("SYMPHONY"),
    VINYL_SCRATCH_DUEL("SCRATCH DUEL"),
    NEON_SKATER_FLIP("KICKFLIP"),
    KARAOKE_MIC_DROP("MIC DROP"),
    CHAMPION_TROPHY_HOIST("TROPHY"),
    MIDNIGHT_CITY_POP("CITY POP"),
    CHERRY_BLOSSOM_SWAY("SAKURA"),
    CYBER_HOLOGRAM_DANCE("HOLOGRAM"),
    ACOUSTIC_CAMPFIRE_STRUM("CAMPFIRE"),
    FESTIVAL_CONFETTI_CANNON("CONFETTI"),
    BEATBOX_BOOMBOX("BOOMBOX"),
    VINYL_RECORD_COLLECTOR("CRATE DIG"),
    PARTY_JAM_HOST("JAM HOST"),
    PARTY_SYNC_DANCE("SYNC JAM"),
    PARTY_CROWD_WAVE("CROWD WAVE"),
    BEAM_THROW_SEND("BEAMING!"),
    BEAM_CATCH_DROP("CAUGHT IT!"),
    ROCKET_FILE_DELIVERY("DELIVERED!"),
    REPLAY_HYPE_REVEAL("REPLAY DROP!"),
    REPLAY_CROWN_FLEX("TOP LISTENER")
}

/**
 * Real-Time Multi-Modal Music & Lyric Emotion Awareness Engine:
 * Reads live audio telemetry (bass drops, beat pulses, RMS energy), active synced lyrics emotion
 * (multilingual sad/cry/love/party/chill cues), DSP state (Karaoke, Slowed+Reverb, Sped-Up),
 * and track metadata (BPM, genre, favorite) so Bounzy reacts instantaneously to every song moment
 */
object BounzyMusicReactor {
    private val sadKeywords = Regex(
        "(\\b(sad|cry|crying|cried|tears|tear|heartbreak|broken|lonely|alone|goodbye|farewell|miss you|missing|hurt|hurts|pain|ballad|melancholy|sorry|regret|empty|bleed|dying|leave me|let go|forget me|without you|longing|sorrow|grief|ache|aching|memories|brokenness|silently|weep|weeping|sob|broken-hearted|acoustic ballad)\\b|눈물|슬퍼|아파|울어|이별|그리워|미안|涙|泣|悲し|さよなら|luha|iyak|sakit|paalam|iniwan|wasak|llor|triste|adiós|боль|слёз|արցունք|ցավ|մենակ|կարոտ|լաց|հեռու|տխուր|pleure|tristesse|piangere|schmerz|traurig|saudade|tęsknię|smutek)",
        RegexOption.IGNORE_CASE
    )
    private val heartbreakKeywords = Regex(
        "(\\b(heartbreak|broken heart|shattered|teardrop|crying in the rain|sobbing|left me|cheated|never again|fell apart|broke my heart|cant breathe|can't breathe|walked away|lost you|losing you|still hurt|still miss)\\b|가슴이 아파|심장|心が折れ|durog ang puso|սիրտս կոտրվ|կոտրված սիրտ|corazón roto|cœur brisé|cuore spezzato)",
        RegexOption.IGNORE_CASE
    )
    private val rockKeywords = Regex("\\b(rock|metal|punk|grunge|hardcore|heavy|phonk|dubstep|drum ?& ?bass|dnb|rage|thrash|emo|screamo|guitar solo|rebel|riot)\\b", RegexOption.IGNORE_CASE)
    // Strictly genuine dance/club/party signals | never match generic "pop", "k-pop", "j-pop", "latin", or "vibe"
    private val danceKeywords = Regex(
        "(\\b(dance|dancing|dancefloor|disco|funk|house|edm|club|party|rave|electro|boogie|twerk|hands up|turn up|jump around|everybody jump|move your body|on the floor|shake it|get down)\\b|춤춰|파티|신나게|踊ろ|sayaw|baila|bailar|bailando|danser|tanzen|պար)",
        RegexOption.IGNORE_CASE
    )
    private val chillKeywords = Regex("\\b(lo-?fi|chill|ambient|sleep|study|jazz|acoustic|piano|classical|bossa|r&b|soul|indie|dream|moon|midnight|night|soft|gentle|whisper|lullaby|warm|sunset|wind|breeze)\\b", RegexOption.IGNORE_CASE)
    private val loveKeywords = Regex(
        "(\\b(love|lover|heart|kiss|sweet|crush|darling|baby|forever|romance|hold me|angel|beautiful|marry|yours|soulmate|belong|devoted|embrace|tender|precious)\\b|사랑|좋아해|愛|恋|mahal|ibig|kilig|amor|amour|te amo|սեր|սիրում|սիրտ|հոգի|իմ սեր|kocham|ti amo|je t'aime|ich liebe)",
        RegexOption.IGNORE_CASE
    )
    private val discoKeywords = Regex("\\b(disco|funk|retro|80s|synthwave|city ?pop|nu-?disco|groove|boogie)\\b", RegexOption.IGNORE_CASE)
    private val rainLofiKeywords = Regex("\\b(rain|raining|lo-?fi|lofi|study|midnight|coffee|cafe|acoustic|piano)\\b", RegexOption.IGNORE_CASE)
    private val jazzKeywords = Regex("\\b(jazz|sax|saxophone|brass|swing|blues|bossa|lounge|smooth jazz)\\b", RegexOption.IGNORE_CASE)
    private val pianoKeywords = Regex("\\b(piano|ballad|sonata|nocturne|keys|concerto|classical)\\b", RegexOption.IGNORE_CASE)
    private val violinKeywords = Regex("\\b(violin|strings|orchestra|symphony|cello|cinematic|soundtrack|ost|score)\\b", RegexOption.IGNORE_CASE)
    private val cyberKeywords = Regex("\\b(cyber|glitch|hyperpop|techno|trance|future ?bass|synth|neon|vaporwave|retrowave|arcade|8-?bit|chiptune)\\b", RegexOption.IGNORE_CASE)
    private val spaceKeywords = Regex("\\b(space|galaxy|cosmos|astronaut|orbit|planet|starlight|supernova|interstellar|moon|universe)\\b", RegexOption.IGNORE_CASE)
    private val beachKeywords = Regex("\\b(summer|beach|tropical|island|sunset|ocean|waves|surf|reggae|hawaii|coast)\\b", RegexOption.IGNORE_CASE)
    private val skateKeywords = Regex("\\b(skate|skater|pop ?punk|indie ?rock|garage|street|cruisin|cruising)\\b", RegexOption.IGNORE_CASE)
    private val metalKeywords = Regex("\\b(metal|heavy ?metal|deathcore|metalcore|thrash|headbang|nu-?metal|hard ?rock)\\b", RegexOption.IGNORE_CASE)
    private val breakdanceKeywords = Regex("\\b(breakbeat|breakdance|b-?boy|boom ?bap|old ?school|freestyle|cypher|turntablism)\\b", RegexOption.IGNORE_CASE)
    private val hiphopKeywords = Regex("\\b(hip[\\s-]?hop|rap|trap|drill|phonk|grime|gangsta|bars|mixtape|banger|hype)\\b", RegexOption.IGNORE_CASE)
    private val sleepFocusKeywords = Regex("\\b(sleep|lullaby|meditation|ambient|focus|study|white ?noise|brown ?noise|asmr|relax|calm|deep ?sleep)\\b", RegexOption.IGNORE_CASE)
    private val finaleKeywords = Regex("\\b(firework|fireworks|anthem|finale|victory|champion|glory|celebration|eurovision|festival)\\b", RegexOption.IGNORE_CASE)

    private val hypeDancePool = listOf(
        BounzyMood.DANCING_GROOVE,
        BounzyMood.UPBEAT_PARTY_JUMP,
        BounzyMood.MOONWALK_SLIDE,
        BounzyMood.BREAKDANCE_SPIN,
        BounzyMood.DISCO_FEVER,
        BounzyMood.RAVE_BASS_DROP,
        BounzyMood.DJ_SCRATCH,
        BounzyMood.SKATEBOARD_CRUISE
    )

    fun trackChoreoSeed(track: com.example.orng.data.TrackEntity?): Int {
        if (track == null) return 0
        return kotlin.math.abs("${track.id}|${track.title}|${track.artist}".hashCode())
    }

    private val fireRageLyricKeywords = Regex(
        "(\\b(fire|burn|burning|flame|flames|wild|crazy|scream|fight|angry|mad|rage|hate|explode|boom|thunder|lightning|rebel|monster)\\b|불|미쳐|화나|炎|燃|galit|apoy|fuego|rabia)",
        RegexOption.IGNORE_CASE
    )
    private val singMusicLyricKeywords = Regex(
        "(\\b(sing|singing|song|melody|voice|music|chorus|microphone|la la|oh oh|na na|ooh)\\b|노래|목소리|歌|声|awit|himig|kanta|canta|canción)",
        RegexOption.IGNORE_CASE
    )
    private val sleepyNightLyricKeywords = Regex(
        "(\\b(sleep|sleeping|goodnight|lullaby|pillow|tired|asleep|close your eyes|dreaming|midnight|darkness)\\b|잘자|꿈|眠|夢|tulog|antok|panaginip|duerme|sueño)",
        RegexOption.IGNORE_CASE
    )
    private val happySmileLyricKeywords = Regex(
        "(\\b(happy|smile|smiling|laugh|laughing|joy|sunshine|wonderful|amazing|celebrate|yay|hooray|alright|good time|best day)\\b|행복|웃어|笑|嬉|saya|ngiti|masaya|feliz|sonrisa)",
        RegexOption.IGNORE_CASE
    )
    private val coffeeMorningLyricKeywords = Regex(
        "(\\b(coffee|morning|wake up|woke up|sunrise|breakfast|tea|latte|cafe)\\b|아침|커피|朝|コーヒー|kape|umaga|mañana|café)",
        RegexOption.IGNORE_CASE
    )

    fun resolveMoodForTrack(
        track: com.example.orng.data.TrackEntity?,
        isPlaying: Boolean,
        telemetry: com.example.orng.audio.AudioTelemetry,
        activeLyricLine: String = "",
        karaokeStrength: Float = 0f,
        reverbWet: Float = 0f,
        playbackSpeed: Float = 1.0f,
        isBuffering: Boolean = false,
        isRadioStream: Boolean = false,
        fullLyricsContext: String = "",
        sustainedEnergy: Float = telemetry.overallEnergy,
        vocalPresence: Float = telemetry.midEnergy
    ): BounzyMood {

        if (track == null) return BounzyMood.WINK_GUIDE
        if (isBuffering) return BounzyMood.LOADING_SPIN
        if (!isPlaying) return BounzyMood.SLEEPY_ZZZ

        val meta = "${track.genre} ${track.title} ${track.album} ${track.moodTags}"
        val lyric = activeLyricLine.trim()
        val combined = "$meta $lyric"
        val bpm = track.bpm
        val bass = telemetry.bassEnergy.coerceIn(0f, 1f)
        val mid = vocalPresence.coerceIn(0f, 1f)
        val treble = telemetry.trebleEnergy.coerceIn(0f, 1f)
        val energy = sustainedEnergy.coerceIn(0f, 1f)

        // 1. Explicit DSP & Playback Modes (clear, intentional states)
        if (karaokeStrength >= 0.30f) {
            return if (energy >= 0.56f) {
                BounzyMood.KARAOKE_STAR
            } else {
                BounzyMood.SINGING_KARAOKE
            }
        }
        if (playbackSpeed <= 0.88f && reverbWet >= 0.14f) {
            return BounzyMood.SLOWED_REVERB_FLOAT
        }
        if (playbackSpeed >= 1.18f) {
            return BounzyMood.SPEED_DEMON_HYPER
        }

        // 2. Analyze whole-song narrative & emotional DNA from full lyrics + meta + acoustic vocal-to-bass ratio
        val vocalToBassRatio = mid / (bass + 0.08f)
        val acousticFeelsEmotional = (bpm in 45..92) ||
            (vocalToBassRatio >= 1.35f && bass < 0.48f) ||
            pianoKeywords.containsMatchIn(meta) ||
            violinKeywords.containsMatchIn(meta) ||
            sadKeywords.containsMatchIn(meta) ||
            heartbreakKeywords.containsMatchIn(meta)
        val narrative = analyzeSongMessage(
            meta = meta,
            fullLyrics = fullLyricsContext.ifBlank { lyric },
            bpm = bpm,
            isFavorite = track.isFavorite
        )
        val songIsEmotional = narrative.primary == SongNarrativeTheme.HEARTBREAK ||
            narrative.primary == SongNarrativeTheme.ROMANTIC ||
            narrative.primary == SongNarrativeTheme.DREAMY_NIGHT ||
            narrative.primary == SongNarrativeTheme.CHILL_COZY ||
            (narrative.primary == SongNarrativeTheme.NEUTRAL && acousticFeelsEmotional)

        // 3. Real-time active lyric meaning & emotional cue awareness (message always beats tempo!)
        if (lyric.length >= 2) {
            when {
                heartbreakKeywords.containsMatchIn(lyric) ||
                    deepLossLyricKeywords.containsMatchIn(lyric) ->
                    return if (energy < 0.44f) {
                        BounzyMood.HEARTBROKEN_RAIN
                    } else {
                        BounzyMood.EMOTIONAL_TEARS
                    }
                sadKeywords.containsMatchIn(lyric) ->
                    return if (energy < 0.36f) {
                        BounzyMood.SAD_CRYING
                    } else {
                        BounzyMood.EMOTIONAL_TEARS
                    }
                empowerLyricKeywords.containsMatchIn(lyric) ->
                    return when {
                        narrative.primary == SongNarrativeTheme.HEARTBREAK -> BounzyMood.EMOTIONAL_TEARS
                        energy >= 0.58f -> BounzyMood.FIREWORKS_FINALE
                        else -> BounzyMood.CROWN_CHAMPION
                    }
                fireRageLyricKeywords.containsMatchIn(lyric) ->
                    return when {
                        songIsEmotional -> BounzyMood.EMOTIONAL_TEARS
                        bass >= 0.62f && energy >= 0.58f -> BounzyMood.HEADBANG_METAL
                        energy >= 0.50f -> BounzyMood.FIRE_FLAME_HYPE
                        else -> BounzyMood.ANGRY_STOMP
                    }
                finaleKeywords.containsMatchIn(lyric) && !songIsEmotional ->
                    return if (energy >= 0.52f) {
                        BounzyMood.FIREWORKS_FINALE
                    } else {
                        BounzyMood.CROWN_CHAMPION
                    }
                loveKeywords.containsMatchIn(lyric) ||
                    devotionLyricKeywords.containsMatchIn(lyric) ->
                    return when {
                        narrative.primary == SongNarrativeTheme.HEARTBREAK ->
                            BounzyMood.EMOTIONAL_TEARS
                        energy < 0.54f -> BounzyMood.ROMANTIC_SWAY
                        else -> BounzyMood.HEART_EYES_LOVE
                    }
                rainLofiKeywords.containsMatchIn(lyric) &&
                    (lyric.contains("rain", true) ||
                        lyric.contains("ulan", true) ||
                        lyric.contains("lluvia", true) ||
                        lyric.contains("wind", true) ||
                        lyric.contains("քամի", true)) ->
                    return if (narrative.primary == SongNarrativeTheme.HEARTBREAK) {
                        BounzyMood.HEARTBROKEN_RAIN
                    } else {
                        BounzyMood.RAINY_LOFI
                    }
                coffeeMorningLyricKeywords.containsMatchIn(lyric) ->
                    return BounzyMood.COFFEE_MORNING_VIBE
                spaceKeywords.containsMatchIn(lyric) ||
                    nostalgiaNightLyricKeywords.containsMatchIn(lyric) ->
                    return if (energy >= 0.56f && !songIsEmotional) {
                        BounzyMood.ASTRONAUT_ZERO_G
                    } else {
                        BounzyMood.STAR_GAZER
                    }
                beachKeywords.containsMatchIn(lyric) ->
                    return BounzyMood.SUNSET_BEACH_SWAY
                sleepyNightLyricKeywords.containsMatchIn(lyric) ->
                    return BounzyMood.SLEEPY_CLOUD_DRIFT
                happySmileLyricKeywords.containsMatchIn(lyric) &&
                    !songIsEmotional ->
                    return if (energy >= 0.60f) {
                        BounzyMood.CELEBRATE
                    } else {
                        BounzyMood.HAPPY_BOUNCE
                    }
                danceKeywords.containsMatchIn(lyric) && !songIsEmotional && bass >= 0.40f ->
                    return when {
                        bass >= 0.68f && energy >= 0.68f -> BounzyMood.RAVE_BASS_DROP
                        energy >= 0.62f -> BounzyMood.UPBEAT_PARTY_JUMP
                        else -> BounzyMood.DANCING_GROOVE
                    }
                singMusicLyricKeywords.containsMatchIn(lyric) &&
                    narrative.primary != SongNarrativeTheme.HEARTBREAK ->
                    return if (songIsEmotional) {
                        BounzyMood.ROMANTIC_SWAY
                    } else if (energy >= 0.58f) {
                        BounzyMood.KARAOKE_STAR
                    } else {
                        BounzyMood.SINGING_KARAOKE
                    }
            }
        }

        // 4. Whole-song message & emotional DNA (stays deeply faithful across verses & choruses | never dances on ballads!)
        if (narrative.confidence >= 2) {
            when (narrative.primary) {
                SongNarrativeTheme.HEARTBREAK -> return when {
                    energy < 0.30f -> BounzyMood.HEARTBROKEN_RAIN
                    energy < 0.50f -> BounzyMood.SAD_CRYING
                    else -> BounzyMood.EMOTIONAL_TEARS
                }
                SongNarrativeTheme.ROMANTIC -> return when {
                    energy < 0.54f -> BounzyMood.ROMANTIC_SWAY
                    else -> BounzyMood.HEART_EYES_LOVE
                }
                SongNarrativeTheme.EMPOWERING -> return when {
                    energy >= 0.62f -> BounzyMood.FIREWORKS_FINALE
                    mid >= 0.44f -> BounzyMood.CROWN_CHAMPION
                    else -> BounzyMood.SINGING_KARAOKE
                }
                SongNarrativeTheme.FIERY_REBEL -> return when {
                    metalKeywords.containsMatchIn(meta) && energy >= 0.56f ->
                        BounzyMood.HEADBANG_METAL
                    energy >= 0.56f -> BounzyMood.FIRE_FLAME_HYPE
                    else -> BounzyMood.AIR_GUITAR_SOLO
                }
                SongNarrativeTheme.DREAMY_NIGHT -> return when {
                    energy < 0.34f -> BounzyMood.SLEEPY_CLOUD_DRIFT
                    spaceKeywords.containsMatchIn(combined) && energy >= 0.52f ->
                        BounzyMood.ASTRONAUT_ZERO_G
                    else -> BounzyMood.STAR_GAZER
                }
                SongNarrativeTheme.CHILL_COZY -> return when {
                    beachKeywords.containsMatchIn(combined) ->
                        BounzyMood.SUNSET_BEACH_SWAY
                    meta.contains("rain", true) -> BounzyMood.RAINY_LOFI
                    meta.contains("coffee", true) || meta.contains("cafe", true) ->
                        BounzyMood.COFFEE_MORNING_VIBE
                    else -> BounzyMood.CHILL_LOFI_SIP
                }
                SongNarrativeTheme.JOY_PARTY -> return when {
                    bass >= 0.72f && energy >= 0.72f && bpm >= 120 ->
                        BounzyMood.RAVE_BASS_DROP
                    energy >= 0.62f && bass >= 0.45f -> BounzyMood.UPBEAT_PARTY_JUMP
                    mid >= 0.45f -> BounzyMood.HAPPY_BOUNCE
                    else -> BounzyMood.DANCING_GROOVE
                }
                SongNarrativeTheme.NEUTRAL -> Unit
            }
        }

        val seed = trackChoreoSeed(track)
        val rockstarPick = when (seed % 4) {
            0 -> BounzyMood.HEADBANG_METAL
            1 -> BounzyMood.AIR_GUITAR_SOLO
            2 -> BounzyMood.ROCK_HYPE
            else -> BounzyMood.GUITAR_SHRED
        }
        val uniqueDancePick = hypeDancePool[seed % hypeDancePool.size]

        // 5. Track genre, narrative, and live audio character -> bespoke persona choreography
        return when {
            heartbreakKeywords.containsMatchIn(meta) ->
                if (energy < 0.48f) BounzyMood.HEARTBROKEN_RAIN else BounzyMood.EMOTIONAL_TEARS
            sadKeywords.containsMatchIn(meta) || (bpm in 45..80 && energy < 0.42f) ->
                if (energy < 0.28f) BounzyMood.HEARTBROKEN_RAIN else BounzyMood.SAD_CRYING
            songIsEmotional -> when {
                energy < 0.30f -> BounzyMood.EMOTIONAL_TEARS
                vocalToBassRatio >= 1.45f -> BounzyMood.VIOLIN_EMOTE
                else -> BounzyMood.ROMANTIC_SWAY
            }
            sleepFocusKeywords.containsMatchIn(meta) ->
                if (energy < 0.32f) BounzyMood.SLEEPY_CLOUD_DRIFT else BounzyMood.FLOATING_ZEN
            finaleKeywords.containsMatchIn(combined) ->
                if (energy >= 0.56f) BounzyMood.FIREWORKS_FINALE else BounzyMood.CROWN_CHAMPION
            metalKeywords.containsMatchIn(meta) ->
                if (energy >= 0.52f) BounzyMood.HEADBANG_METAL else BounzyMood.AIR_GUITAR_SOLO
            rockKeywords.containsMatchIn(meta) -> when {
                energy >= 0.66f -> BounzyMood.HEADBANG_METAL
                energy >= 0.48f -> rockstarPick
                else -> BounzyMood.GUITAR_SHRED
            }
            breakdanceKeywords.containsMatchIn(meta) -> BounzyMood.BREAKDANCE_SPIN
            hiphopKeywords.containsMatchIn(meta) -> when (seed % 3) {
                0 -> BounzyMood.DJ_SCRATCH
                1 -> BounzyMood.BREAKDANCE_SPIN
                else -> BounzyMood.SHADES_COOL
            }
            cyberKeywords.containsMatchIn(meta) ->
                if (treble >= 0.54f && energy >= 0.52f) BounzyMood.CYBER_GLITCH_PULSE else BounzyMood.GAMER_COMBO
            spaceKeywords.containsMatchIn(combined) -> BounzyMood.STAR_GAZER
            jazzKeywords.containsMatchIn(meta) -> BounzyMood.SAX_JAZZ_GROOVE
            violinKeywords.containsMatchIn(meta) -> BounzyMood.VIOLIN_EMOTE
            pianoKeywords.containsMatchIn(meta) -> BounzyMood.PIANO_VIRTUOSO
            beachKeywords.containsMatchIn(combined) -> BounzyMood.SUNSET_BEACH_SWAY
            skateKeywords.containsMatchIn(meta) -> BounzyMood.SKATEBOARD_CRUISE
            loveKeywords.containsMatchIn(meta) ->
                if (energy < 0.52f) BounzyMood.ROMANTIC_SWAY else BounzyMood.HEART_EYES_LOVE
            discoKeywords.containsMatchIn(meta) ->
                if (energy >= 0.56f) BounzyMood.SYNTH_KEYTAR else BounzyMood.DISCO_FEVER
            rainLofiKeywords.containsMatchIn(meta) -> BounzyMood.CHILL_LOFI_SIP
            chillKeywords.containsMatchIn(meta) -> BounzyMood.BUBBLE_CHILL
            danceKeywords.containsMatchIn(meta) -> when {
                bass >= 0.66f && energy >= 0.66f -> if (seed % 2 == 0) BounzyMood.RAVE_BASS_DROP else BounzyMood.UPBEAT_PARTY_JUMP
                else -> uniqueDancePick
            }
            (bass >= 0.56f && energy >= 0.58f && vocalToBassRatio < 1.15f) || (telemetry.beatPulse >= 0.55f && energy >= 0.55f) ->
                uniqueDancePick
            isRadioStream -> BounzyMood.RADIO_TUNER
            energy < 0.28f -> BounzyMood.CHILL_LOFI_SIP
            mid >= 0.44f && vocalToBassRatio >= 1.20f -> BounzyMood.SINGING_KARAOKE
            else -> BounzyMood.LISTENING_VIBE
        }
    }

    enum class SongNarrativeTheme {
        HEARTBREAK,
        ROMANTIC,
        EMPOWERING,
        FIERY_REBEL,
        DREAMY_NIGHT,
        CHILL_COZY,
        JOY_PARTY,
        NEUTRAL
    }

    data class SongNarrativeDNA(
        val primary: SongNarrativeTheme,
        val confidence: Int
    )

    data class BounzyMotionProfile(
        val breathAmp: Float,
        val breathPeriodMs: Int,
        val swayDeg: Float,
        val swayPeriodMs: Int,
        val maxLiftPx: Float,
        val energyWeight: Float,
        val springDamping: Float,
        val springStiffness: Float
    )

    private val deepLossLyricKeywords = Regex(
        "(\\b(without you|miss you|missing you|let you go|someone you loved|guard down|pulled the rug|all alone|empty|bleeds|hurt|hurting|broken|goodbye|far away|fade away|never coming back|still love you|wish you were|cry|crying|tears|lonely|regret|sorry|gone)\\b|보고 ?싶|그리워|이별|눈물|아파|혼자|떠나|さよなら|涙|寂しい|会いたい|paalam|luha|sakit|iniwan|mag-isa|miss na kita|sin ti|te extraño|adiós|lágrimas|dolor|corazón roto|sola|solo)",
        RegexOption.IGNORE_CASE
    )
    private val devotionLyricKeywords = Regex(
        "(\\b(fall in love|my heart|hold me|kiss me|forever|always yours|darling|sweetheart|belong together|you and me|in your arms|adore|soulmate|cherish|tender)\\b|사랑해|좋아해|내 마음|영원히|愛してる|好き|mahal kita|puso ko|ikaw lang|habambuhay|te amo|te quiero|mi amor|contigo|je t'aime)",
        RegexOption.IGNORE_CASE
    )
    private val empowerLyricKeywords = Regex(
        "(\\b(unstoppable|stronger|rise up|never give up|believe in|shine bright|take the crown|we are the|stand tall|fearless|conquer|born to|spotlight|fly high|break free|alive)\\b|빛나|이겨|멈추지|포기|輝け|強い|laban|tagumpay|kaya ko|liwanag|invencible|brillar|fuerte|sin miedo)",
        RegexOption.IGNORE_CASE
    )
    private val nostalgiaNightLyricKeywords = Regex(
        "(\\b(memories|yesterday|remember when|midnight|starlight|moonlight|constellation|nightfall|horizon|shadows|glowing|drifting|floating|whisper)\\b|추억|기억|밤하늘|별빛|달빛|思い出|夜空|星空|alaala|gabi|bituin|buwan|recuerdos|medianoche|estrellas|luna)",
        RegexOption.IGNORE_CASE
    )

    private fun countHits(rx: Regex, text: String, cap: Int = 8): Int {
        if (text.isBlank()) return 0
        var n = 0
        for (_m in rx.findAll(text)) {
            n++
            if (n >= cap) break
        }
        return n
    }

    fun analyzeSongMessage(
        meta: String,
        fullLyrics: String,
        bpm: Int,
        isFavorite: Boolean
    ): SongNarrativeDNA {
        val sample = fullLyrics.take(2600)
        val metaNorm = meta.take(400)

        var heartbreak = countHits(heartbreakKeywords, sample) * 2 +
            countHits(deepLossLyricKeywords, sample) * 2 +
            countHits(sadKeywords, sample) +
            countHits(heartbreakKeywords, metaNorm, 3) * 3 +
            countHits(sadKeywords, metaNorm, 3) * 2

        var romantic = countHits(loveKeywords, sample) * 2 +
            countHits(devotionLyricKeywords, sample) * 2 +
            countHits(loveKeywords, metaNorm, 3) * 2

        var empowering = countHits(empowerLyricKeywords, sample) * 2 +
            countHits(finaleKeywords, sample) * 2 +
            countHits(finaleKeywords, metaNorm, 3) * 3

        var fiery = countHits(fireRageLyricKeywords, sample) * 2 +
            countHits(metalKeywords, metaNorm, 3) * 3 +
            countHits(rockKeywords, metaNorm, 3) * 2

        var dreamy = countHits(nostalgiaNightLyricKeywords, sample) * 2 +
            countHits(spaceKeywords, sample) * 2 +
            countHits(sleepyNightLyricKeywords, sample) * 2 +
            countHits(spaceKeywords, metaNorm, 3) * 2

        var chill = countHits(rainLofiKeywords, sample) * 2 +
            countHits(coffeeMorningLyricKeywords, sample) * 2 +
            countHits(beachKeywords, sample) * 2 +
            countHits(rainLofiKeywords, metaNorm, 3) * 3

        var joy = countHits(danceKeywords, sample) * 2 +
            countHits(happySmileLyricKeywords, sample) * 2 +
            countHits(danceKeywords, metaNorm, 3) * 2

        if (bpm in 45..86) {
            heartbreak += 2
            romantic += 1
            dreamy += 1
            joy = (joy - 2).coerceAtLeast(0)
        } else if (bpm in 118..146 && heartbreak < 4) {
            joy += 1
            empowering += 1
        }
        if (isFavorite && romantic >= 2 && heartbreak < 3) {
            romantic += 1
        }

        val ranked = listOf(
            SongNarrativeTheme.HEARTBREAK to heartbreak,
            SongNarrativeTheme.ROMANTIC to romantic,
            SongNarrativeTheme.EMPOWERING to empowering,
            SongNarrativeTheme.FIERY_REBEL to fiery,
            SongNarrativeTheme.DREAMY_NIGHT to dreamy,
            SongNarrativeTheme.CHILL_COZY to chill,
            SongNarrativeTheme.JOY_PARTY to joy
        ).maxByOrNull { it.second }

        val bestTheme = ranked?.first ?: SongNarrativeTheme.NEUTRAL
        val bestScore = ranked?.second ?: 0
        return if (bestScore >= 2) {
            SongNarrativeDNA(bestTheme, bestScore)
        } else {
            SongNarrativeDNA(SongNarrativeTheme.NEUTRAL, 0)
        }
    }

    fun motionProfileFor(mood: BounzyMood): BounzyMotionProfile {
        val name = mood.name
        return when {
            name.contains("SAD") ||
                name.contains("HEARTBROKEN") ||
                name.contains("TEARS") ||
                name.contains("SLEEP") ||
                name.contains("SLOWED") ||
                name.contains("LOFI") ||
                name.contains("COFFEE") ||
                name.contains("PIANO") ||
                name.contains("VIOLIN") ||
                name.contains("IDLE") ||
                name.contains("PAUSE") -> BounzyMotionProfile(
                breathAmp = 0.024f,
                breathPeriodMs = 3600,
                swayDeg = 2.4f,
                swayPeriodMs = 4600,
                maxLiftPx = 0.0f,
                energyWeight = 0.04f,
                springDamping = 0.88f,
                springStiffness = 105f
            )

            name.contains("ROMANTIC") ||
                name.contains("LOVE") ||
                name.contains("STAR") ||
                name.contains("ASTRONAUT") ||
                name.contains("BEACH") ||
                name.contains("JAZZ") ||
                name.contains("SKATE") ||
                name.contains("RADIO") ||
                name.contains("LISTENING") -> BounzyMotionProfile(
                breathAmp = 0.028f,
                breathPeriodMs = 3000,
                swayDeg = 3.8f,
                swayPeriodMs = 3600,
                maxLiftPx = 1.4f,
                energyWeight = 0.10f,
                springDamping = 0.82f,
                springStiffness = 135f
            )

            name.contains("RAVE") ||
                name.contains("BREAKDANCE") ||
                name.contains("PARTY") ||
                name.contains("FIRE") ||
                name.contains("HEADBANG") ||
                name.contains("ANGRY") ||
                name.contains("SPEED") ||
                name.contains("GLITCH") -> BounzyMotionProfile(
                breathAmp = 0.038f,
                breathPeriodMs = 1750,
                swayDeg = 5.4f,
                swayPeriodMs = 2100,
                maxLiftPx = 5.5f,
                energyWeight = 0.30f,
                springDamping = 0.68f,
                springStiffness = 220f
            )

            else -> BounzyMotionProfile(
                breathAmp = 0.032f,
                breathPeriodMs = 2400,
                swayDeg = 4.4f,
                swayPeriodMs = 2800,
                maxLiftPx = 3.0f,
                energyWeight = 0.20f,
                springDamping = 0.76f,
                springStiffness = 175f
            )
        }
    }


    fun reactionCallout(mood: BounzyMood): String = when (mood) {
        BounzyMood.HEARTBROKEN_RAIN -> "SO SAD..."
        BounzyMood.EMOTIONAL_TEARS, BounzyMood.SAD_CRYING -> "CRYING RN"
        BounzyMood.RAVE_BASS_DROP -> "BASS DROP!"
        BounzyMood.UPBEAT_PARTY_JUMP -> "DANCING!"
        BounzyMood.DANCING_GROOVE, BounzyMood.MOONWALK_SLIDE -> "GROOVIN'!"
        BounzyMood.SLOWED_REVERB_FLOAT -> "FLOATING..."
        BounzyMood.ROMANTIC_SWAY, BounzyMood.HEART_EYES_LOVE -> "IN LOVE!"
        BounzyMood.CHILL_LOFI_SIP, BounzyMood.RAINY_LOFI -> "CHILL VIBE"
        BounzyMood.SPEED_DEMON_HYPER -> "TOO FAST!"
        BounzyMood.SINGING_KARAOKE, BounzyMood.KARAOKE_STAR -> "SINGING!"
        BounzyMood.GUITAR_SHRED, BounzyMood.FIRE_FLAME_HYPE, BounzyMood.ROCK_HYPE -> "ROCK ON!"
        BounzyMood.SLEEPY_ZZZ -> "PAUSED..."
        BounzyMood.EUROVISION_STAGE_DIVA -> "12 POINTS!"
        BounzyMood.KPOP_LIGHTSTICK_WAVE -> "ENCORE!"
        BounzyMood.LOFI_CAT_NAP -> "COZY..."
        BounzyMood.SYNTHWAVE_CRUISE -> "NIGHT DRIVE"
        BounzyMood.ORCHESTRA_GRAND_FINALE -> "BRAVO!"
        BounzyMood.VINYL_SCRATCH_DUEL -> "SPIN IT!"
        BounzyMood.NEON_SKATER_FLIP -> "CLEAN FLIP!"
        BounzyMood.KARAOKE_MIC_DROP -> "MIC DROP!"
        BounzyMood.CHAMPION_TROPHY_HOIST -> "NUMBER ONE!"
        BounzyMood.MIDNIGHT_CITY_POP -> "NEON NIGHT"
        BounzyMood.CHERRY_BLOSSOM_SWAY -> "PETAL DRIFT"
        BounzyMood.CYBER_HOLOGRAM_DANCE -> "HOLO PULSE"
        BounzyMood.ACOUSTIC_CAMPFIRE_STRUM -> "UNPLUGGED"
        BounzyMood.FESTIVAL_CONFETTI_CANNON -> "MAIN STAGE!"
        BounzyMood.BEATBOX_BOOMBOX -> "HEAVY BASS"
        BounzyMood.VINYL_RECORD_COLLECTOR -> "RARE PRESS!"
        BounzyMood.PARTY_JAM_HOST -> "ROOM OPEN!"
        BounzyMood.PARTY_SYNC_DANCE -> "IN SYNC!"
        BounzyMood.PARTY_CROWD_WAVE -> "HANDS UP!"
        BounzyMood.BEAM_THROW_SEND -> "SENDING!"
        BounzyMood.BEAM_CATCH_DROP -> "GOT IT!"
        BounzyMood.ROCKET_FILE_DELIVERY -> "DELIVERED!"
        BounzyMood.REPLAY_HYPE_REVEAL -> "LOOK AT THIS!"
        BounzyMood.REPLAY_CROWN_FLEX -> "BIG NUMBERS!"
        else -> mood.label
    }
}

/**
 * Expressive Neo-Brutal cartoon mascot ("BOUNZY") with real-time audio-reactive choreography,
 * beat squash-and-stretch, per-track dance routines, rockstar headbanging, and crying animations.
 */
@Composable
fun BounzeMascotCanvas(
    mood: BounzyMood = BounzyMood.HAPPY_BOUNCE,
    accentColor: Color = Color(0xFFCCFF00),
    secondaryColor: Color = Color(0xFFFF9DE2),
    forceLightRim: Boolean = false,
    stableBodyColor: Boolean = false,
    beatPulse: Float = 0f,
    vocalLevel: Float = 0f,
    energy: Float = 0.5f,
    choreoSeed: Int = 0,
    modifier: Modifier = Modifier.size(72.dp)
) {
    val inf = rememberInfiniteTransition(label = "bounzy_anim")
    val bouncePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    BounzyMood.EUROVISION_STAGE_DIVA, BounzyMood.FESTIVAL_CONFETTI_CANNON, BounzyMood.BEATBOX_BOOMBOX -> 360
                    BounzyMood.KPOP_LIGHTSTICK_WAVE, BounzyMood.VINYL_SCRATCH_DUEL, BounzyMood.NEON_SKATER_FLIP, BounzyMood.CYBER_HOLOGRAM_DANCE -> 430
                    BounzyMood.KARAOKE_MIC_DROP, BounzyMood.CHAMPION_TROPHY_HOIST -> 470
                    BounzyMood.SYNTHWAVE_CRUISE, BounzyMood.MIDNIGHT_CITY_POP, BounzyMood.VINYL_RECORD_COLLECTOR -> 580
                    BounzyMood.ORCHESTRA_GRAND_FINALE, BounzyMood.ACOUSTIC_CAMPFIRE_STRUM, BounzyMood.CHERRY_BLOSSOM_SWAY -> 780
                    BounzyMood.LOFI_CAT_NAP -> 1250
                    BounzyMood.PARTY_JAM_HOST, BounzyMood.PARTY_SYNC_DANCE, BounzyMood.REPLAY_HYPE_REVEAL -> 350
                    BounzyMood.PARTY_CROWD_WAVE, BounzyMood.REPLAY_CROWN_FLEX -> 410
                    BounzyMood.BEAM_THROW_SEND, BounzyMood.ROCKET_FILE_DELIVERY -> 330
                    BounzyMood.BEAM_CATCH_DROP -> 390
                    BounzyMood.HEADBANG_METAL -> 260
                    BounzyMood.RUNNING, BounzyMood.SPEED_DEMON_HYPER -> 310
                    BounzyMood.ANGRY_STOMP -> 320
                    BounzyMood.ROCK_HYPE, BounzyMood.FIRE_FLAME_HYPE, BounzyMood.DRUMMER_BEAT, BounzyMood.RAVE_BASS_DROP -> 300
                    BounzyMood.AIR_GUITAR_SOLO, BounzyMood.GUITAR_SHRED -> 340
                    BounzyMood.BREAKDANCE_SPIN -> 420
                    BounzyMood.EXCITED_JUMP, BounzyMood.SYNTH_KEYTAR, BounzyMood.UPBEAT_PARTY_JUMP, BounzyMood.FIREWORKS_FINALE -> 440
                    BounzyMood.DISCO_FEVER, BounzyMood.DJ_SCRATCH, BounzyMood.SINGING_KARAOKE, BounzyMood.KARAOKE_STAR -> 500
                    BounzyMood.DANCING_GROOVE, BounzyMood.MOONWALK_SLIDE, BounzyMood.CASSETTE_BOOGIE, BounzyMood.SKATEBOARD_CRUISE -> 540
                    BounzyMood.LOADING_SPIN, BounzyMood.RADIO_TUNER, BounzyMood.CAST_BEAM -> 720
                    BounzyMood.CELEBRATE -> 540
                    BounzyMood.SAX_JAZZ_GROOVE, BounzyMood.PIANO_VIRTUOSO, BounzyMood.VIOLIN_EMOTE -> 860
                    BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN, BounzyMood.STAR_GAZER -> 1750
                    BounzyMood.SLEEPY_ZZZ, BounzyMood.SLEEPY_CLOUD_DRIFT, BounzyMood.BUBBLE_CHILL, BounzyMood.SLOWED_REVERB_FLOAT, BounzyMood.ROMANTIC_SWAY, BounzyMood.CHILL_LOFI_SIP -> 2050
                    else -> 980
                },
                easing = LinearEasing
            )
        ),
        label = "bounzy_bounce"
    )
    val spinDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label = "bounzy_spin"
    )
    val blinkVal by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bounzy_blink"
    )

    val tokens = LocalOrngTokens.current
    val isDarkMode = tokens.palette.isDark || forceLightRim

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val unit = minOf(w, h)
        val ink = Color(0xFF111111)
        // High-contrast die-cut sticker outline in Dark Mode so Bounzy's body, arms, legs & headphones never disappear
        val limbStrokeColor = if (isDarkMode) Color(0xFFF8FAFC) else ink
        val strokeW = (unit * 0.046f).coerceIn(1.8.dp.toPx(), 4.2.dp.toPx())

        val rawWave = sin(bouncePhase)
        val rawCos = cos(bouncePhase)

        val bounceAmp = when (mood) {
            BounzyMood.EXCITED_JUMP, BounzyMood.UPBEAT_PARTY_JUMP, BounzyMood.RAVE_BASS_DROP, BounzyMood.FIREWORKS_FINALE -> unit * 0.15f
            BounzyMood.ROCK_HYPE, BounzyMood.SPEED_DEMON_HYPER, BounzyMood.HEADBANG_METAL, BounzyMood.AIR_GUITAR_SOLO -> unit * 0.135f
            BounzyMood.CELEBRATE, BounzyMood.BREAKDANCE_SPIN -> unit * 0.12f
            BounzyMood.SINGING_KARAOKE, BounzyMood.KARAOKE_STAR, BounzyMood.GAMER_COMBO -> unit * 0.10f
            BounzyMood.RUNNING, BounzyMood.SKATEBOARD_CRUISE -> unit * 0.09f
            BounzyMood.WAVE_GREETING, BounzyMood.CYBER_GLITCH_PULSE -> unit * 0.085f
            BounzyMood.FLOATING_ZEN, BounzyMood.SLOWED_REVERB_FLOAT, BounzyMood.ASTRONAUT_ZERO_G, BounzyMood.SLEEPY_CLOUD_DRIFT -> unit * 0.11f
            BounzyMood.ANGRY_STOMP -> unit * 0.05f
            BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN -> unit * 0.025f
            BounzyMood.SLEEPY_ZZZ, BounzyMood.CHILL_LOFI_SIP, BounzyMood.COFFEE_MORNING_VIBE -> unit * 0.03f
            BounzyMood.ROMANTIC_SWAY, BounzyMood.SUNSET_BEACH_SWAY, BounzyMood.VIOLIN_EMOTE -> unit * 0.045f
            BounzyMood.READING_BOOK, BounzyMood.PIANO_VIRTUOSO -> unit * 0.028f
            BounzyMood.DANCING_GROOVE, BounzyMood.SAX_JAZZ_GROOVE -> unit * 0.09f
            BounzyMood.LISTENING_VIBE -> unit * 0.075f
            else -> unit * 0.065f
        }
        val liveBeatKick = beatPulse.coerceIn(0f, 1f)
        val liveVocal = vocalLevel.coerceIn(0f, 1f)
        val liveEnergy = energy.coerceIn(0f, 1f)
        val danceRoutine = kotlin.math.abs(choreoSeed) % 5
        val isSadPersona = mood == BounzyMood.SAD_CRYING || mood == BounzyMood.EMOTIONAL_TEARS || mood == BounzyMood.HEARTBROKEN_RAIN
        val beatPunch = if (isSadPersona || mood == BounzyMood.SLEEPY_ZZZ || mood == BounzyMood.SLEEPY_CLOUD_DRIFT) 0f else liveBeatKick * unit * 0.045f
        val lift = -abs(rawWave) * bounceAmp - beatPunch
        val shakeX = when (mood) {
            BounzyMood.ANGRY_STOMP -> rawWave * unit * 0.045f
            BounzyMood.ROCK_HYPE, BounzyMood.FIRE_FLAME_HYPE, BounzyMood.RAVE_BASS_DROP, BounzyMood.SPEED_DEMON_HYPER,
            BounzyMood.HEADBANG_METAL, BounzyMood.CYBER_GLITCH_PULSE -> rawWave * unit * 0.068f
            BounzyMood.DANCING_GROOVE, BounzyMood.SYNTH_KEYTAR, BounzyMood.UPBEAT_PARTY_JUMP,
            BounzyMood.AIR_GUITAR_SOLO, BounzyMood.SAX_JAZZ_GROOVE -> rawCos * unit * 0.075f
            BounzyMood.ROMANTIC_SWAY, BounzyMood.SUNSET_BEACH_SWAY, BounzyMood.VIOLIN_EMOTE -> rawCos * unit * 0.055f
            BounzyMood.MOONWALK_SLIDE, BounzyMood.SKATEBOARD_CRUISE, BounzyMood.BREAKDANCE_SPIN -> rawCos * unit * 0.11f
            else -> 0f
        }
        val squashX = 1f + rawWave * when (mood) {
            BounzyMood.EXCITED_JUMP, BounzyMood.CELEBRATE, BounzyMood.ROCK_HYPE, BounzyMood.RAVE_BASS_DROP,
            BounzyMood.UPBEAT_PARTY_JUMP, BounzyMood.HEADBANG_METAL, BounzyMood.FIREWORKS_FINALE -> 0.11f
            BounzyMood.SLEEPY_ZZZ, BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS,
            BounzyMood.HEARTBROKEN_RAIN, BounzyMood.SLEEPY_CLOUD_DRIFT -> 0.025f
            else -> 0.05f
        }
        val squashY = 1f - rawWave * when (mood) {
            BounzyMood.EXCITED_JUMP, BounzyMood.CELEBRATE, BounzyMood.ROCK_HYPE, BounzyMood.RAVE_BASS_DROP,
            BounzyMood.UPBEAT_PARTY_JUMP, BounzyMood.HEADBANG_METAL, BounzyMood.FIREWORKS_FINALE -> 0.11f
            BounzyMood.SLEEPY_ZZZ, BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS,
            BounzyMood.HEARTBROKEN_RAIN, BounzyMood.SLEEPY_CLOUD_DRIFT -> 0.025f
            else -> 0.05f
        }
        val tiltDeg = when (mood) {
            BounzyMood.RUNNING, BounzyMood.SPEED_DEMON_HYPER, BounzyMood.SKATEBOARD_CRUISE -> 14f + rawWave * 6f
            BounzyMood.BREAKDANCE_SPIN -> spinDeg * 0.5f
            BounzyMood.ASTRONAUT_ZERO_G -> rawCos * 18f
            BounzyMood.HEADBANG_METAL, BounzyMood.AIR_GUITAR_SOLO -> rawWave * 22f
            BounzyMood.LISTENING_VIBE, BounzyMood.CHILL_LOFI_SIP, BounzyMood.COFFEE_MORNING_VIBE -> rawCos * 9f
            BounzyMood.DANCING_GROOVE, BounzyMood.UPBEAT_PARTY_JUMP, BounzyMood.SAX_JAZZ_GROOVE -> rawWave * 14f
            BounzyMood.ROCK_HYPE, BounzyMood.RAVE_BASS_DROP, BounzyMood.CYBER_GLITCH_PULSE -> rawWave * 18f
            BounzyMood.ROMANTIC_SWAY, BounzyMood.SUNSET_BEACH_SWAY, BounzyMood.VIOLIN_EMOTE -> rawCos * 12f
            BounzyMood.SLOWED_REVERB_FLOAT, BounzyMood.SLEEPY_CLOUD_DRIFT -> rawCos * 7f
            BounzyMood.ANGRY_STOMP -> rawCos * 4.5f
            BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN -> -10f + rawWave * 4f
            BounzyMood.SLEEPY_ZZZ -> -6f + rawWave * 3f
            BounzyMood.DJ_SCRATCH, BounzyMood.PIANO_VIRTUOSO -> -4f + rawWave * 6f
            BounzyMood.LOADING_SPIN -> rawWave * 10f
            BounzyMood.CELEBRATE, BounzyMood.EXCITED_JUMP, BounzyMood.FIREWORKS_FINALE, BounzyMood.GAMER_COMBO -> rawCos * 9f
            else -> rawCos * 3.5f
        }

        val cx = w * 0.5f + shakeX
        val cy = h * 0.54f + lift

        // Speed lines behind Bounzy when RUNNING
        if (mood == BounzyMood.RUNNING) {
            for (k in 0..2) {
                val ly = cy - unit * 0.16f + k * unit * 0.15f
                val len = unit * (0.14f + ((k + 1) % 2) * 0.08f)
                val xEnd = cx - unit * 0.36f
                drawLine(
                    color = accentColor,
                    start = Offset((xEnd - len).coerceAtLeast(2f), ly),
                    end = Offset(xEnd, ly),
                    strokeWidth = strokeW * 0.72f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Ground shadow oval (shrinks as mascot jumps higher)
        val shadowScale = (1f - abs(lift) / (unit * 0.24f)).coerceIn(0.45f, 1f)
        drawOval(
            color = ink.copy(alpha = 0.28f),
            topLeft = Offset(w * 0.5f - unit * 0.28f * shadowScale, h * 0.85f),
            size = Size(unit * 0.56f * shadowScale, unit * 0.09f)
        )

        // Articulated Cartoon Legs: calm & grounded on emotional/romantic/chill songs; dynamic only on real dance/run/stomp
        val legYTop = cy + unit * 0.20f
        val legYBot = (h * 0.86f).coerceAtLeast(legYTop + unit * 0.10f)
        val leftLegSwing = when (mood) {
            BounzyMood.RUNNING, BounzyMood.SPEED_DEMON_HYPER -> rawWave * unit * 0.16f
            BounzyMood.HEADBANG_METAL, BounzyMood.ROCK_HYPE, BounzyMood.RAVE_BASS_DROP, BounzyMood.BREAKDANCE_SPIN -> rawWave * unit * 0.11f
            BounzyMood.DANCING_GROOVE, BounzyMood.UPBEAT_PARTY_JUMP, BounzyMood.MOONWALK_SLIDE, BounzyMood.DISCO_FEVER, BounzyMood.FIREWORKS_FINALE ->
                (if (danceRoutine % 2 == 0) rawCos else rawWave) * unit * 0.095f
            BounzyMood.ANGRY_STOMP -> if (rawWave > 0f) -unit * 0.08f else 0f
            BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN,
            BounzyMood.ROMANTIC_SWAY, BounzyMood.HEART_EYES_LOVE, BounzyMood.STAR_GAZER,
            BounzyMood.SLEEPY_ZZZ, BounzyMood.SLEEPY_CLOUD_DRIFT, BounzyMood.SLOWED_REVERB_FLOAT,
            BounzyMood.CHILL_LOFI_SIP, BounzyMood.RAINY_LOFI, BounzyMood.PIANO_VIRTUOSO,
            BounzyMood.VIOLIN_EMOTE, BounzyMood.LISTENING_VIBE -> 0f
            else -> rawWave * unit * 0.03f
        }
        val rightLegSwing = when (mood) {
            BounzyMood.RUNNING, BounzyMood.SPEED_DEMON_HYPER -> -rawWave * unit * 0.16f
            BounzyMood.HEADBANG_METAL, BounzyMood.ROCK_HYPE, BounzyMood.RAVE_BASS_DROP, BounzyMood.BREAKDANCE_SPIN -> -rawWave * unit * 0.11f
            BounzyMood.DANCING_GROOVE, BounzyMood.UPBEAT_PARTY_JUMP, BounzyMood.MOONWALK_SLIDE, BounzyMood.DISCO_FEVER, BounzyMood.FIREWORKS_FINALE ->
                -(if (danceRoutine % 2 == 0) rawCos else rawWave) * unit * 0.095f
            BounzyMood.ANGRY_STOMP -> if (rawWave <= 0f) -unit * 0.08f else 0f
            BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN,
            BounzyMood.ROMANTIC_SWAY, BounzyMood.HEART_EYES_LOVE, BounzyMood.STAR_GAZER,
            BounzyMood.SLEEPY_ZZZ, BounzyMood.SLEEPY_CLOUD_DRIFT, BounzyMood.SLOWED_REVERB_FLOAT,
            BounzyMood.CHILL_LOFI_SIP, BounzyMood.RAINY_LOFI, BounzyMood.PIANO_VIRTUOSO,
            BounzyMood.VIOLIN_EMOTE, BounzyMood.LISTENING_VIBE -> 0f
            else -> -rawWave * unit * 0.03f
        }
        val leftFootY = if (mood == BounzyMood.RUNNING) legYBot - abs(rawCos) * unit * 0.08f else legYBot + leftLegSwing * 0.3f
        val rightFootY = if (mood == BounzyMood.RUNNING) legYBot - abs(rawWave) * unit * 0.08f else legYBot + rightLegSwing * 0.3f
        if (isDarkMode) {
            drawLine(limbStrokeColor, Offset(cx - unit * 0.13f, legYTop), Offset(cx - unit * 0.15f + leftLegSwing, leftFootY), strokeW * 1.65f, StrokeCap.Round)
            drawLine(limbStrokeColor, Offset(cx + unit * 0.13f, legYTop), Offset(cx + unit * 0.15f + rightLegSwing, rightFootY), strokeW * 1.65f, StrokeCap.Round)
        }
        drawLine(ink, Offset(cx - unit * 0.13f, legYTop), Offset(cx - unit * 0.15f + leftLegSwing, leftFootY), strokeW * 1.15f, StrokeCap.Round)
        drawLine(ink, Offset(cx + unit * 0.13f, legYTop), Offset(cx + unit * 0.15f + rightLegSwing, rightFootY), strokeW * 1.15f, StrokeCap.Round)

        val bodyW = unit * 0.58f * squashX
        val bodyH = unit * 0.48f * squashY
        val bodyLeft = cx - bodyW * 0.5f
        val bodyTop = cy - bodyH * 0.5f
        val bodyCorner = CornerRadius(unit * 0.17f, unit * 0.17f)
        // When `stableBodyColor` is enabled (Now Playing), lock Bounzy's body to ONE cohesive signature color (zero disco flickering!)
        val rawBodyColor = if (stableBodyColor) {
            accentColor
        } else {
            when (mood) {
                BounzyMood.ANGRY_STOMP -> Color(0xFFFF6B57)
                BounzyMood.ROCK_HYPE, BounzyMood.FIRE_FLAME_HYPE, BounzyMood.RAVE_BASS_DROP -> Color(0xFFFF8C42)
                BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN, BounzyMood.BUBBLE_CHILL -> Color(0xFF7CD4FF)
                BounzyMood.SLEEPY_ZZZ, BounzyMood.FLOATING_ZEN, BounzyMood.STAR_GAZER, BounzyMood.SLOWED_REVERB_FLOAT -> Color(0xFFC7B8FF)
                BounzyMood.ROMANTIC_SWAY, BounzyMood.HEART_EYES_LOVE -> Color(0xFFFF9DE2)
                BounzyMood.CHILL_LOFI_SIP -> Color(0xFFFFE5A0)
                BounzyMood.SPEED_DEMON_HYPER, BounzyMood.UPBEAT_PARTY_JUMP -> Color(0xFFCCFF00)
                BounzyMood.DJ_SCRATCH, BounzyMood.SEARCH_DETECTIVE, BounzyMood.CAST_BEAM -> Color(0xFF7CD4FF)
                BounzyMood.SINGING_KARAOKE, BounzyMood.SYNTH_KEYTAR -> Color(0xFFFF9DE2)
                BounzyMood.READING_BOOK, BounzyMood.CASSETTE_BOOGIE, BounzyMood.VINYL_CRATE -> Color(0xFFFFD84D)
                BounzyMood.PAINTING_STUDIO, BounzyMood.RADIO_TUNER -> Color(0xFF8CFF9B)
                BounzyMood.DRUMMER_BEAT -> Color(0xFFFF5C8A)
                BounzyMood.MOONWALK_SLIDE, BounzyMood.BREAKDANCE_SPIN -> Color(0xFFCCFF00)
                BounzyMood.AIR_GUITAR_SOLO, BounzyMood.HEADBANG_METAL -> Color(0xFFFF5C5C)
                BounzyMood.SAX_JAZZ_GROOVE, BounzyMood.SUNSET_BEACH_SWAY -> Color(0xFFFFB84D)
                BounzyMood.PIANO_VIRTUOSO, BounzyMood.VIOLIN_EMOTE -> Color(0xFFFFFBF0)
                BounzyMood.SKATEBOARD_CRUISE, BounzyMood.GAMER_COMBO -> Color(0xFF4BE3B0)
                BounzyMood.ASTRONAUT_ZERO_G, BounzyMood.CYBER_GLITCH_PULSE -> Color(0xFF7CD4FF)
                BounzyMood.COFFEE_MORNING_VIBE -> Color(0xFFFFD84D)
                BounzyMood.FIREWORKS_FINALE -> Color(0xFFFF4D9E)
                BounzyMood.SLEEPY_CLOUD_DRIFT -> Color(0xFFC7B8FF)
                else -> accentColor
            }
        }
        val effectiveBodyColor = if (isDarkMode && (rawBodyColor.red * 0.299f + rawBodyColor.green * 0.587f + rawBodyColor.blue * 0.114f) < 0.48f) {
            Color(0xFFCCFF00)
        } else {
            rawBodyColor
        }

        rotate(degrees = tiltDeg, pivot = Offset(cx, cy)) {
            // Cartoon Arms (pumping when RUNNING, waving when DANCING/ROCK, drooped when SAD, fists when ANGRY!)
            val armY = cy + unit * 0.04f
            fun drawCartoonArm(start: Offset, end: Offset, mult: Float = 1.05f) {
                if (isDarkMode) drawLine(limbStrokeColor, start, end, strokeW * (mult + 0.55f), StrokeCap.Round)
                drawLine(ink, start, end, strokeW * mult, StrokeCap.Round)
            }
            when (mood) {
                BounzyMood.RUNNING -> {
                    drawCartoonArm(Offset(bodyLeft, armY), Offset(bodyLeft - unit * 0.13f, armY + rawWave * unit * 0.12f))
                    drawCartoonArm(Offset(bodyLeft + bodyW, armY), Offset(bodyLeft + bodyW + unit * 0.13f, armY - rawWave * unit * 0.12f))
                }
                BounzyMood.HEADBANG_METAL, BounzyMood.ROCK_HYPE, BounzyMood.FIRE_FLAME_HYPE -> {
                    val rockPump = -unit * 0.21f + rawWave * unit * 0.11f - liveBeatKick * unit * 0.06f
                    val rockAlt = -unit * 0.19f - rawWave * unit * 0.11f - liveBeatKick * unit * 0.06f
                    drawCartoonArm(Offset(bodyLeft, armY), Offset(bodyLeft - unit * 0.16f, armY + rockPump), 1.18f)
                    drawCartoonArm(Offset(bodyLeft + bodyW, armY), Offset(bodyLeft + bodyW + unit * 0.16f, armY + rockAlt), 1.18f)
                }
                BounzyMood.AIR_GUITAR_SOLO, BounzyMood.GUITAR_SHRED -> {
                    drawCartoonArm(Offset(bodyLeft, armY), Offset(bodyLeft - unit * 0.19f, armY - unit * 0.08f + rawCos * unit * 0.05f), 1.12f)
                    drawCartoonArm(Offset(bodyLeft + bodyW, armY), Offset(bodyLeft + bodyW * 0.72f, armY + unit * 0.08f + rawWave * unit * 0.09f), 1.12f)
                }
                BounzyMood.DJ_SCRATCH -> {
                    drawCartoonArm(Offset(bodyLeft, armY), Offset(bodyLeft - unit * 0.09f, armY - unit * 0.14f), 1.10f)
                    drawCartoonArm(Offset(bodyLeft + bodyW, armY), Offset(bodyLeft + bodyW + unit * 0.14f + rawWave * unit * 0.06f, armY + unit * 0.08f), 1.10f)
                }
                BounzyMood.DANCING_GROOVE, BounzyMood.CELEBRATE, BounzyMood.EXCITED_JUMP, BounzyMood.DRUMMER_BEAT,
                BounzyMood.MOONWALK_SLIDE, BounzyMood.UPBEAT_PARTY_JUMP, BounzyMood.RAVE_BASS_DROP,
                BounzyMood.DISCO_FEVER, BounzyMood.BREAKDANCE_SPIN, BounzyMood.FIREWORKS_FINALE, BounzyMood.SPEED_DEMON_HYPER -> {
                    when (danceRoutine) {
                        0 -> {
                            val leftY = -unit * 0.21f + rawWave * unit * 0.12f
                            val rightY = unit * 0.06f - rawWave * unit * 0.12f
                            drawCartoonArm(Offset(bodyLeft, armY), Offset(bodyLeft - unit * 0.16f, armY + leftY))
                            drawCartoonArm(Offset(bodyLeft + bodyW, armY), Offset(bodyLeft + bodyW + unit * 0.15f, armY + rightY))
                        }
                        1 -> {
                            val pump = -unit * 0.18f - abs(rawWave) * unit * 0.09f - liveBeatKick * unit * 0.05f
                            drawCartoonArm(Offset(bodyLeft, armY), Offset(bodyLeft - unit * 0.14f, armY + pump), 1.12f)
                            drawCartoonArm(Offset(bodyLeft + bodyW, armY), Offset(bodyLeft + bodyW + unit * 0.14f, armY + pump), 1.12f)
                        }
                        2 -> {
                            val leftY = -unit * 0.08f + rawWave * unit * 0.14f
                            val rightY = -unit * 0.08f + rawCos * unit * 0.14f
                            drawCartoonArm(Offset(bodyLeft, armY), Offset(bodyLeft - unit * 0.17f, armY + leftY))
                            drawCartoonArm(Offset(bodyLeft + bodyW, armY), Offset(bodyLeft + bodyW + unit * 0.17f, armY + rightY))
                        }
                        3 -> {
                            val spread = unit * (0.14f + abs(rawCos) * 0.06f)
                            drawCartoonArm(Offset(bodyLeft, armY), Offset(bodyLeft - spread, armY - unit * 0.11f + rawCos * unit * 0.08f))
                            drawCartoonArm(Offset(bodyLeft + bodyW, armY), Offset(bodyLeft + bodyW + spread, armY - unit * 0.11f - rawCos * unit * 0.08f))
                        }
                        else -> {
                            val leftUp = -unit * 0.16f + rawWave * unit * 0.09f
                            val rightUp = -unit * 0.16f - rawWave * unit * 0.09f
                            drawCartoonArm(Offset(bodyLeft, armY), Offset(bodyLeft - unit * 0.15f, armY + leftUp))
                            drawCartoonArm(Offset(bodyLeft + bodyW, armY), Offset(bodyLeft + bodyW + unit * 0.15f, armY + rightUp))
                        }
                    }
                }
                BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN -> {
                    val sobJitter = rawWave * unit * 0.018f
                    drawCartoonArm(Offset(bodyLeft, armY + sobJitter), Offset(bodyLeft - unit * 0.05f, armY + unit * 0.14f))
                    drawCartoonArm(Offset(bodyLeft + bodyW, armY - sobJitter), Offset(bodyLeft + bodyW + unit * 0.05f, armY + unit * 0.14f))
                }
                BounzyMood.PIANO_VIRTUOSO, BounzyMood.SAX_JAZZ_GROOVE, BounzyMood.SYNTH_KEYTAR -> {
                    drawCartoonArm(Offset(bodyLeft, armY), Offset(bodyLeft - unit * 0.11f, armY + unit * 0.07f + rawWave * unit * 0.05f))
                    drawCartoonArm(Offset(bodyLeft + bodyW, armY), Offset(bodyLeft + bodyW + unit * 0.11f, armY + unit * 0.07f - rawWave * unit * 0.05f))
                }
                BounzyMood.ROMANTIC_SWAY, BounzyMood.HEART_EYES_LOVE, BounzyMood.STAR_GAZER, BounzyMood.VIOLIN_EMOTE -> {
                    // Soft dreamy sway arms matching the gentle melody
                    val swayArm = rawCos * unit * 0.05f
                    drawCartoonArm(Offset(bodyLeft, armY), Offset(bodyLeft - unit * 0.08f, armY + unit * 0.05f + swayArm))
                    drawCartoonArm(Offset(bodyLeft + bodyW, armY), Offset(bodyLeft + bodyW + unit * 0.08f, armY + unit * 0.05f - swayArm))
                }
                BounzyMood.ANGRY_STOMP -> {
                    drawCartoonArm(Offset(bodyLeft, armY), Offset(bodyLeft - unit * 0.12f, armY + unit * 0.08f), 1.15f)
                    drawCartoonArm(Offset(bodyLeft + bodyW, armY), Offset(bodyLeft + bodyW + unit * 0.12f, armY + unit * 0.08f), 1.15f)
                }
                BounzyMood.WAVE_GREETING -> {
                    // Enthusiastic high wave with right hand + hip pose on left
                    val waveY = -unit * 0.22f + rawWave * unit * 0.07f
                    drawCartoonArm(Offset(bodyLeft, armY), Offset(bodyLeft - unit * 0.09f, armY + unit * 0.07f))
                    drawCartoonArm(Offset(bodyLeft + bodyW, armY), Offset(bodyLeft + bodyW + unit * 0.16f, armY + waveY), 1.15f)
                }
                BounzyMood.SINGING_KARAOKE, BounzyMood.KARAOKE_STAR -> {
                    val beltRaise = -unit * (0.11f + liveVocal * 0.10f) + rawWave * unit * 0.05f
                    drawCartoonArm(Offset(bodyLeft, armY), Offset(bodyLeft - unit * 0.14f, armY + beltRaise))
                    drawCartoonArm(Offset(bodyLeft + bodyW, armY), Offset(bodyLeft + bodyW + unit * 0.12f, armY - unit * 0.05f))
                }
                BounzyMood.FLOATING_ZEN -> {
                    // Peaceful floating meditation pose
                    drawCartoonArm(Offset(bodyLeft, armY), Offset(bodyLeft - unit * 0.12f, armY + unit * 0.06f))
                    drawCartoonArm(Offset(bodyLeft + bodyW, armY), Offset(bodyLeft + bodyW + unit * 0.12f, armY + unit * 0.06f))
                }
                else -> {
                    drawCartoonArm(Offset(bodyLeft, armY), Offset(bodyLeft - unit * 0.09f, armY + unit * 0.04f))
                    drawCartoonArm(Offset(bodyLeft + bodyW, armY), Offset(bodyLeft + bodyW + unit * 0.09f, armY + unit * 0.04f))
                }
            }

            // Studio Headphone Arch (with dark-mode sticker rim!)
            val bandRect = Size(bodyW * 1.18f, bodyH * 1.15f)
            if (isDarkMode) {
                drawArc(
                    color = limbStrokeColor,
                    startAngle = 190f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(cx - bandRect.width * 0.5f, bodyTop - bodyH * 0.24f),
                    size = bandRect,
                    style = Stroke(width = strokeW * 1.95f, cap = StrokeCap.Round)
                )
            }
            drawArc(
                color = ink,
                startAngle = 190f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(cx - bandRect.width * 0.5f, bodyTop - bodyH * 0.24f),
                size = bandRect,
                style = Stroke(width = strokeW * 1.45f, cap = StrokeCap.Round)
            )
            drawArc(
                color = secondaryColor,
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - bandRect.width * 0.5f, bodyTop - bodyH * 0.24f),
                size = bandRect,
                style = Stroke(width = strokeW * 0.55f, cap = StrokeCap.Round)
            )

            // Left & Right Chunky Headphone Ear Cups
            val cupW = unit * 0.11f
            val cupH = unit * 0.21f
            val cupY = cy - cupH * 0.52f
            val cupPulse = if (mood == BounzyMood.LISTENING_VIBE || mood == BounzyMood.DJ_SCRATCH || mood == BounzyMood.ROCK_HYPE || mood == BounzyMood.HEADBANG_METAL || mood == BounzyMood.RAVE_BASS_DROP) {
                (abs(rawWave) * 0.024f + liveBeatKick * 0.032f) * unit
            } else {
                liveBeatKick * 0.022f * unit
            }
            listOf(bodyLeft - cupW * 0.65f - cupPulse, bodyLeft + bodyW - cupW * 0.35f + cupPulse).forEach { cupX ->
                drawRoundRect(
                    color = secondaryColor,
                    topLeft = Offset(cupX, cupY),
                    size = Size(cupW, cupH),
                    cornerRadius = CornerRadius(unit * 0.05f, unit * 0.05f)
                )
                drawRoundRect(
                    color = if (isDarkMode) limbStrokeColor else ink,
                    topLeft = Offset(cupX, cupY),
                    size = Size(cupW, cupH),
                    cornerRadius = CornerRadius(unit * 0.05f, unit * 0.05f),
                    style = Stroke(width = strokeW * 0.85f)
                )
            }

            // Offset hard Neo-Brutal drop shadow behind body (die-cut bright halo in Dark Mode!)
            drawRoundRect(
                color = if (isDarkMode) limbStrokeColor.copy(alpha = 0.85f) else ink,
                topLeft = Offset(bodyLeft + strokeW * 0.9f, bodyTop + strokeW * 0.9f),
                size = Size(bodyW, bodyH),
                cornerRadius = bodyCorner
            )
            // Body fill + crisp comic top highlight + bold outline
            drawRoundRect(
                color = effectiveBodyColor,
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = bodyCorner
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.36f),
                topLeft = Offset(bodyLeft + unit * 0.06f, bodyTop + unit * 0.045f),
                size = Size(bodyW - unit * 0.12f, unit * 0.055f),
                cornerRadius = CornerRadius(unit * 0.03f, unit * 0.03f)
            )
            if (isDarkMode) {
                drawRoundRect(
                    color = limbStrokeColor,
                    topLeft = Offset(bodyLeft - strokeW * 0.62f, bodyTop - strokeW * 0.62f),
                    size = Size(bodyW + strokeW * 1.24f, bodyH + strokeW * 1.24f),
                    cornerRadius = bodyCorner,
                    style = Stroke(width = strokeW * 1.15f)
                )
            }
            drawRoundRect(
                color = ink,
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = bodyCorner,
                style = Stroke(width = strokeW)
            )

            // Expressive Cartoon Face per Mood
            val eyeY = cy - bodyH * 0.07f
            val eyeSep = bodyW * 0.21f
            val eyeR = unit * 0.052f
            val isBlinking = blinkVal > 0.93f

            when (mood) {
                BounzyMood.SHADES_COOL, BounzyMood.DJ_SCRATCH -> {
                    // Chunky Neo-Brutal Rectangular Sunglasses + White Diagonal Glint
                    val lensW = bodyW * 0.33f
                    val lensH = bodyH * 0.24f
                    val lLeft = cx - eyeSep - lensW * 0.5f
                    val rLeft = cx + eyeSep - lensW * 0.5f
                    val lTop = eyeY - lensH * 0.5f
                    drawRoundRect(ink, Offset(lLeft, lTop), Size(lensW, lensH), CornerRadius(unit * 0.03f, unit * 0.03f))
                    drawRoundRect(ink, Offset(rLeft, lTop), Size(lensW, lensH), CornerRadius(unit * 0.03f, unit * 0.03f))
                    drawLine(ink, Offset(lLeft + lensW, eyeY - lensH * 0.1f), Offset(rLeft, eyeY - lensH * 0.1f), strokeW * 0.9f)
                    drawLine(Color.White, Offset(lLeft + lensW * 0.22f, lTop + lensH * 0.72f), Offset(lLeft + lensW * 0.58f, lTop + lensH * 0.22f), strokeW * 0.55f, StrokeCap.Round)
                    drawLine(Color.White, Offset(rLeft + lensW * 0.22f, lTop + lensH * 0.72f), Offset(rLeft + lensW * 0.58f, lTop + lensH * 0.22f), strokeW * 0.55f, StrokeCap.Round)
                }
                BounzyMood.SLEEPY_ZZZ, BounzyMood.SLEEPY_CLOUD_DRIFT, BounzyMood.FLOATING_ZEN,
                BounzyMood.SLOWED_REVERB_FLOAT, BounzyMood.CHILL_LOFI_SIP, BounzyMood.RAINY_LOFI -> {
                    // Relaxed closed curved eyelids
                    listOf(cx - eyeSep, cx + eyeSep).forEach { ex ->
                        val p = Path().apply {
                            moveTo(ex - eyeR, eyeY)
                            quadraticTo(ex, eyeY + eyeR * 0.85f, ex + eyeR, eyeY)
                        }
                        drawPath(p, color = ink, style = Stroke(width = strokeW * 0.88f, cap = StrokeCap.Round))
                    }
                }
                BounzyMood.ROMANTIC_SWAY, BounzyMood.HEART_EYES_LOVE -> {
                    // Blushing cartoon pink heart-shaped eyes
                    listOf(cx - eyeSep, cx + eyeSep).forEach { ex ->
                        drawCircle(Color(0xFFFF2E7E), radius = eyeR * 0.62f, center = Offset(ex - eyeR * 0.42f, eyeY - eyeR * 0.18f))
                        drawCircle(Color(0xFFFF2E7E), radius = eyeR * 0.62f, center = Offset(ex + eyeR * 0.42f, eyeY - eyeR * 0.18f))
                        val tip = Path().apply {
                            moveTo(ex - eyeR * 0.96f, eyeY + eyeR * 0.05f)
                            lineTo(ex, eyeY + eyeR * 1.15f)
                            lineTo(ex + eyeR * 0.96f, eyeY + eyeR * 0.05f)
                            close()
                        }
                        drawPath(tip, Color(0xFFFF2E7E))
                    }
                }
                BounzyMood.ANGRY_STOMP -> {
                    // Intense glaring eyes + slanted V-shaped angry eyebrows
                    listOf(cx - eyeSep, cx + eyeSep).forEach { ex ->
                        drawCircle(color = ink, radius = eyeR * 0.92f, center = Offset(ex, eyeY + unit * 0.015f))
                        drawCircle(color = Color.White, radius = eyeR * 0.28f, center = Offset(ex, eyeY))
                    }
                    drawLine(ink, Offset(cx - eyeSep - eyeR * 1.1f, eyeY - eyeR * 1.25f), Offset(cx - eyeSep + eyeR * 0.95f, eyeY - eyeR * 0.45f), strokeW * 0.95f, StrokeCap.Round)
                    drawLine(ink, Offset(cx + eyeSep + eyeR * 1.1f, eyeY - eyeR * 1.25f), Offset(cx + eyeSep - eyeR * 0.95f, eyeY - eyeR * 0.45f), strokeW * 0.95f, StrokeCap.Round)
                }
                BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN -> {
                    // Teary glassy puppy eyes + sad upturned brows + animated glistening falling cartoon tear streams
                    listOf(cx - eyeSep, cx + eyeSep).forEachIndexed { idx, ex ->
                        drawCircle(color = ink, radius = eyeR * 0.98f, center = Offset(ex, eyeY))
                        drawCircle(color = Color.White, radius = eyeR * 0.44f, center = Offset(ex - eyeR * 0.2f, eyeY - eyeR * 0.25f))
                        drawCircle(color = Color(0xFFE0F7FF), radius = eyeR * 0.24f, center = Offset(ex + eyeR * 0.25f, eyeY + eyeR * 0.25f))
                        if (mood == BounzyMood.EMOTIONAL_TEARS || mood == BounzyMood.HEARTBROKEN_RAIN) {
                            // Twin animated waterfall tear streams
                            drawLine(Color(0xFF38BDF8), Offset(ex, eyeY + eyeR * 0.9f), Offset(ex, eyeY + bodyH * 0.36f), strokeW * 0.72f, StrokeCap.Round)
                        }
                        val tearDropPhase = ((bouncePhase / (2f * PI.toFloat())) + idx * 0.45f) % 1f
                        val tearY = eyeY + eyeR * 1.1f + tearDropPhase * bodyH * 0.28f
                        drawCircle(
                            color = Color(0xFF38BDF8).copy(alpha = 1f - tearDropPhase * 0.65f),
                            radius = unit * 0.032f,
                            center = Offset(ex, tearY)
                        )
                    }
                    drawLine(ink, Offset(cx - eyeSep - eyeR, eyeY - eyeR * 0.75f), Offset(cx - eyeSep + eyeR * 0.85f, eyeY - eyeR * 1.3f), strokeW * 0.8f, StrokeCap.Round)
                    drawLine(ink, Offset(cx + eyeSep + eyeR, eyeY - eyeR * 0.75f), Offset(cx + eyeSep - eyeR * 0.85f, eyeY - eyeR * 1.3f), strokeW * 0.8f, StrokeCap.Round)
                }
                BounzyMood.EXCITED_JUMP, BounzyMood.ROCK_HYPE, BounzyMood.HEADBANG_METAL,
                BounzyMood.AIR_GUITAR_SOLO, BounzyMood.GUITAR_SHRED, BounzyMood.FIRE_FLAME_HYPE,
                BounzyMood.RAVE_BASS_DROP, BounzyMood.UPBEAT_PARTY_JUMP, BounzyMood.SPEED_DEMON_HYPER,
                BounzyMood.DISCO_FEVER, BounzyMood.BREAKDANCE_SPIN, BounzyMood.FIREWORKS_FINALE -> {
                    listOf(cx - eyeSep, cx + eyeSep).forEach { ex ->
                        drawLine(ink, Offset(ex - eyeR * 1.15f, eyeY), Offset(ex + eyeR * 1.15f, eyeY), strokeW * 0.88f, StrokeCap.Round)
                        drawLine(ink, Offset(ex, eyeY - eyeR * 1.15f), Offset(ex, eyeY + eyeR * 1.15f), strokeW * 0.88f, StrokeCap.Round)
                        drawCircle(Color(0xFFFFD84D), radius = eyeR * 0.45f, center = Offset(ex, eyeY))
                    }
                }
                else -> {
                    if (isBlinking) {
                        drawLine(ink, Offset(cx - eyeSep - eyeR, eyeY), Offset(cx - eyeSep + eyeR, eyeY), strokeW, StrokeCap.Round)
                    } else {
                        drawCircle(color = ink, radius = eyeR, center = Offset(cx - eyeSep, eyeY))
                        drawCircle(color = Color.White, radius = eyeR * 0.36f, center = Offset(cx - eyeSep - eyeR * 0.25f, eyeY - eyeR * 0.25f))
                    }
                    if (mood == BounzyMood.WINK_GUIDE || mood == BounzyMood.CELEBRATE || isBlinking) {
                        val winkPath = Path().apply {
                            moveTo(cx + eyeSep - eyeR, eyeY + eyeR * 0.15f)
                            quadraticTo(cx + eyeSep, eyeY - eyeR * 0.9f, cx + eyeSep + eyeR, eyeY + eyeR * 0.15f)
                        }
                        drawPath(winkPath, color = ink, style = Stroke(width = strokeW * 0.95f, cap = StrokeCap.Round))
                    } else {
                        drawCircle(color = ink, radius = eyeR, center = Offset(cx + eyeSep, eyeY))
                        drawCircle(color = Color.White, radius = eyeR * 0.36f, center = Offset(cx + eyeSep - eyeR * 0.25f, eyeY - eyeR * 0.25f))
                    }
                }
            }

            // Rosy cheeks
            drawCircle(color = secondaryColor.copy(alpha = 0.72f), radius = unit * 0.036f, center = Offset(cx - eyeSep * 1.48f, eyeY + unit * 0.07f))
            drawCircle(color = secondaryColor.copy(alpha = 0.72f), radius = unit * 0.036f, center = Offset(cx + eyeSep * 1.48f, eyeY + unit * 0.07f))

            // Mouth per mood
            val mouthY = cy + bodyH * 0.14f
            when (mood) {
                BounzyMood.ANGRY_STOMP, BounzyMood.SAD_CRYING, BounzyMood.EMOTIONAL_TEARS, BounzyMood.HEARTBROKEN_RAIN -> {
                    val quiver = if (isSadPersona) rawWave * unit * 0.012f else 0f
                    val scowl = Path().apply {
                        moveTo(cx - unit * 0.088f, mouthY + unit * 0.042f + quiver)
                        quadraticTo(cx, mouthY - unit * 0.058f - quiver, cx + unit * 0.088f, mouthY + unit * 0.042f + quiver)
                    }
                    drawPath(scowl, color = ink, style = Stroke(width = strokeW * 0.95f, cap = StrokeCap.Round))
                }
                BounzyMood.SINGING_KARAOKE, BounzyMood.KARAOKE_STAR -> {
                    val singRadius = unit * (0.036f + (abs(rawWave) * 0.016f) + liveVocal * 0.034f).coerceIn(0.030f, 0.078f)
                    drawCircle(color = ink, radius = singRadius, center = Offset(cx, mouthY))
                    drawCircle(color = secondaryColor, radius = singRadius * 0.52f, center = Offset(cx, mouthY + singRadius * 0.25f))
                }
                BounzyMood.HEADBANG_METAL, BounzyMood.ROCK_HYPE, BounzyMood.AIR_GUITAR_SOLO, BounzyMood.GUITAR_SHRED, BounzyMood.FIRE_FLAME_HYPE -> {
                    val rockR = unit * (0.056f + liveBeatKick * 0.018f)
                    drawOval(color = ink, topLeft = Offset(cx - rockR * 1.15f, mouthY - rockR * 0.72f), size = Size(rockR * 2.3f, rockR * 1.55f))
                    drawOval(color = Color(0xFFFF4D6D), topLeft = Offset(cx - rockR * 0.65f, mouthY + rockR * 0.05f), size = Size(rockR * 1.3f, rockR * 0.68f))
                }
                BounzyMood.SLEEPY_ZZZ, BounzyMood.SLEEPY_CLOUD_DRIFT, BounzyMood.SLOWED_REVERB_FLOAT -> {
                    drawCircle(color = ink, radius = unit * 0.032f, center = Offset(cx, mouthY + unit * 0.01f))
                }
                BounzyMood.LOADING_SPIN, BounzyMood.LISTENING_VIBE, BounzyMood.EXCITED_JUMP, BounzyMood.RAVE_BASS_DROP,
                BounzyMood.UPBEAT_PARTY_JUMP, BounzyMood.SPEED_DEMON_HYPER, BounzyMood.BREAKDANCE_SPIN,
                BounzyMood.DISCO_FEVER, BounzyMood.FIREWORKS_FINALE -> {
                    val hypeR = unit * (0.052f + liveBeatKick * 0.014f + liveEnergy * 0.008f)
                    drawCircle(color = ink, radius = hypeR, center = Offset(cx, mouthY))
                    drawCircle(color = secondaryColor, radius = hypeR * 0.52f, center = Offset(cx, mouthY + hypeR * 0.30f))
                }
                BounzyMood.SHADES_COOL -> {
                    // Confident asymmetrical smirk
                    val smirk = Path().apply {
                        moveTo(cx - unit * 0.06f, mouthY + unit * 0.01f)
                        quadraticTo(cx + unit * 0.03f, mouthY + unit * 0.05f, cx + unit * 0.095f, mouthY - unit * 0.035f)
                    }
                    drawPath(smirk, color = ink, style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round))
                }
                else -> {
                    val smilePath = Path().apply {
                        moveTo(cx - unit * 0.085f, mouthY - unit * 0.015f)
                        quadraticTo(cx, mouthY + unit * 0.09f, cx + unit * 0.085f, mouthY - unit * 0.015f)
                    }
                    drawPath(smilePath, color = ink, style = Stroke(width = strokeW * 0.92f, cap = StrokeCap.Round))
                }
            }
        }

        // Mood-specific Floating Cartoon Props (Steam puffs, Music notes, Zzzs, Spinning Vinyl!)
        when (mood) {
            BounzyMood.ANGRY_STOMP -> {
                // Angry cartoon steam clouds puffing out both sides
                val puffOffset = abs(rawWave) * unit * 0.08f
                drawCircle(Color.White, radius = unit * 0.06f, center = Offset(cx - unit * 0.38f - puffOffset, cy - unit * 0.26f - puffOffset))
                drawCircle(ink, radius = unit * 0.06f, center = Offset(cx - unit * 0.38f - puffOffset, cy - unit * 0.26f - puffOffset), style = Stroke(strokeW * 0.55f))
                drawCircle(Color.White, radius = unit * 0.055f, center = Offset(cx + unit * 0.38f + puffOffset, cy - unit * 0.26f - puffOffset))
                drawCircle(ink, radius = unit * 0.055f, center = Offset(cx + unit * 0.38f + puffOffset, cy - unit * 0.26f - puffOffset), style = Stroke(strokeW * 0.55f))
            }
            BounzyMood.SLEEPY_ZZZ -> {
                // Floating cartoon Z bubble
                val zRise = abs(rawWave) * unit * 0.12f
                val zx = cx + unit * 0.30f
                val zy = cy - unit * 0.28f - zRise
                val zs = unit * 0.07f
                drawLine(ink, Offset(zx - zs, zy - zs), Offset(zx + zs, zy - zs), strokeW * 0.65f, StrokeCap.Round)
                drawLine(ink, Offset(zx + zs, zy - zs), Offset(zx - zs, zy + zs), strokeW * 0.65f, StrokeCap.Round)
                drawLine(ink, Offset(zx - zs, zy + zs), Offset(zx + zs, zy + zs), strokeW * 0.65f, StrokeCap.Round)
            }
            BounzyMood.LISTENING_VIBE, BounzyMood.DANCING_GROOVE -> {
                // Floating bouncy eighth note
                val ny = cy - unit * 0.32f - abs(rawWave) * unit * 0.08f
                val nx = cx + unit * 0.32f
                drawCircle(secondaryColor, radius = unit * 0.045f, center = Offset(nx, ny + unit * 0.05f))
                drawLine(ink, Offset(nx + unit * 0.04f, ny + unit * 0.05f), Offset(nx + unit * 0.04f, ny - unit * 0.09f), strokeW * 0.6f, StrokeCap.Round)
                drawLine(ink, Offset(nx + unit * 0.04f, ny - unit * 0.09f), Offset(nx + unit * 0.12f, ny - unit * 0.06f), strokeW * 0.6f, StrokeCap.Round)
            }
            BounzyMood.LOADING_SPIN, BounzyMood.CELEBRATE, BounzyMood.DJ_SCRATCH -> {
                val rad = Math.toRadians(spinDeg.toDouble())
                val noteX = cx + (cos(rad) * unit * 0.42f).toFloat()
                val noteY = cy + (sin(rad) * unit * 0.36f).toFloat() - unit * 0.06f
                drawCircle(color = Color(0xFF7CD4FF), radius = unit * 0.065f, center = Offset(noteX, noteY))
                drawCircle(color = ink, radius = unit * 0.065f, center = Offset(noteX, noteY), style = Stroke(width = strokeW * 0.65f))
                drawCircle(color = ink, radius = unit * 0.02f, center = Offset(noteX, noteY))
            }
            BounzyMood.SINGING_KARAOKE -> {
                // Retro Studio Microphone + floating glowing music sparkles
                val micX = cx + unit * 0.36f
                val micY = cy - unit * 0.02f + rawWave * unit * 0.03f
                drawLine(if (isDarkMode) limbStrokeColor else ink, Offset(micX, micY + unit * 0.04f), Offset(micX - unit * 0.06f, micY + unit * 0.16f), strokeW * 0.85f, StrokeCap.Round)
                drawCircle(Color(0xFFCBD5E1), radius = unit * 0.07f, center = Offset(micX, micY))
                drawCircle(ink, radius = unit * 0.07f, center = Offset(micX, micY), style = Stroke(strokeW * 0.65f))
                val sparkY = cy - unit * 0.30f - abs(rawWave) * unit * 0.07f
                drawCircle(Color(0xFFCCFF00), radius = unit * 0.04f, center = Offset(cx - unit * 0.34f, sparkY))
            }
            BounzyMood.READING_BOOK -> {
                // Open Hardcover Book held right in front of Bounzy
                val bkW = unit * 0.34f
                val bkH = unit * 0.18f
                val bkLeft = cx - bkW * 0.5f
                val bkTop = cy + unit * 0.11f
                drawRoundRect(Color(0xFFFDF8EE), Offset(bkLeft, bkTop), Size(bkW, bkH), CornerRadius(unit * 0.03f, unit * 0.03f))
                drawRoundRect(ink, Offset(bkLeft, bkTop), Size(bkW, bkH), CornerRadius(unit * 0.03f, unit * 0.03f), style = Stroke(strokeW * 0.7f))
                drawLine(ink, Offset(cx, bkTop), Offset(cx, bkTop + bkH), strokeW * 0.65f)
            }
            BounzyMood.SEARCH_DETECTIVE -> {
                // Sweeping Magnifying Glass
                val gx = cx + unit * 0.34f + rawCos * unit * 0.06f
                val gy = cy - unit * 0.04f + rawWave * unit * 0.05f
                drawLine(if (isDarkMode) limbStrokeColor else ink, Offset(gx + unit * 0.06f, gy + unit * 0.06f), Offset(gx + unit * 0.15f, gy + unit * 0.16f), strokeW * 0.9f, StrokeCap.Round)
                drawCircle(Color(0x997CD4FF), radius = unit * 0.09f, center = Offset(gx, gy))
                drawCircle(if (isDarkMode) limbStrokeColor else ink, radius = unit * 0.09f, center = Offset(gx, gy), style = Stroke(strokeW * 0.75f))
            }
            BounzyMood.FLOATING_ZEN -> {
                // Levitating Zen Halo Ripples
                val rWave = unit * (0.38f + abs(rawWave) * 0.08f)
                drawCircle(Color(0xFFCCFF00).copy(alpha = 0.55f), radius = rWave, center = Offset(cx, cy), style = Stroke(strokeW * 0.55f))
            }
            BounzyMood.PAINTING_STUDIO -> {
                // Artist Paintbrush + neon color paint dots
                val px = cx + unit * 0.36f
                val py = cy - unit * 0.06f + rawWave * unit * 0.07f
                drawLine(Color(0xFFFFD84D), Offset(px - unit * 0.08f, py + unit * 0.12f), Offset(px + unit * 0.06f, py - unit * 0.08f), strokeW * 0.85f, StrokeCap.Round)
                drawCircle(Color(0xFFFF4D9E), radius = unit * 0.055f, center = Offset(px + unit * 0.08f, py - unit * 0.10f))
                drawCircle(Color(0xFF7CD4FF), radius = unit * 0.032f, center = Offset(cx - unit * 0.36f, cy - unit * 0.22f))
            }
            BounzyMood.WAVE_GREETING -> {
                // Joyful sparkling burst by waving hand
                val sx = cx + unit * 0.40f
                val sy = cy - unit * 0.22f + rawWave * unit * 0.05f
                val sr = unit * 0.065f
                drawLine(Color(0xFFFFD84D), Offset(sx - sr, sy), Offset(sx + sr, sy), strokeW * 0.7f, StrokeCap.Round)
                drawLine(Color(0xFFFFD84D), Offset(sx, sy - sr), Offset(sx, sy + sr), strokeW * 0.7f, StrokeCap.Round)
            }
            BounzyMood.GUITAR_SHRED -> {
                // Electric lightning bolts + rock energy
                val gx = cx - unit * 0.36f
                val gy = cy - unit * 0.24f + rawWave * unit * 0.05f
                drawLine(Color(0xFFFFD84D), Offset(gx, gy - unit * 0.08f), Offset(gx - unit * 0.05f, gy), strokeW * 0.75f, StrokeCap.Round)
                drawLine(Color(0xFFFFD84D), Offset(gx - unit * 0.05f, gy), Offset(gx + unit * 0.05f, gy + unit * 0.02f), strokeW * 0.75f, StrokeCap.Round)
                drawLine(Color(0xFFFFD84D), Offset(gx + unit * 0.05f, gy + unit * 0.02f), Offset(gx, gy + unit * 0.10f), strokeW * 0.75f, StrokeCap.Round)
            }
            BounzyMood.HEART_EYES_LOVE -> {
                // Floating pink cartoon hearts
                val hx = cx + unit * 0.35f
                val hy = cy - unit * 0.28f - abs(rawWave) * unit * 0.09f
                drawCircle(Color(0xFFFF4D9E), radius = unit * 0.048f, center = Offset(hx - unit * 0.028f, hy))
                drawCircle(Color(0xFFFF4D9E), radius = unit * 0.048f, center = Offset(hx + unit * 0.028f, hy))
            }
            BounzyMood.DISCO_FEVER -> {
                // Spinning mini disco ball overhead
                val dy = cy - unit * 0.42f
                drawCircle(Color(0xFFE2E8F0), radius = unit * 0.075f, center = Offset(cx, dy))
                drawCircle(ink, radius = unit * 0.075f, center = Offset(cx, dy), style = Stroke(strokeW * 0.5f))
                drawCircle(Color(0xFFCCFF00), radius = unit * 0.022f, center = Offset(cx + rawCos * unit * 0.03f, dy))
            }
            BounzyMood.CROWN_CHAMPION -> {
                // Golden Neo-Brutal Champion Crown
                val crownY = bodyTop - unit * 0.16f
                val crownPath = Path().apply {
                    moveTo(cx - unit * 0.16f, crownY + unit * 0.10f)
                    lineTo(cx - unit * 0.18f, crownY - unit * 0.04f)
                    lineTo(cx - unit * 0.06f, crownY + unit * 0.03f)
                    lineTo(cx, crownY - unit * 0.08f)
                    lineTo(cx + unit * 0.06f, crownY + unit * 0.03f)
                    lineTo(cx + unit * 0.18f, crownY - unit * 0.04f)
                    lineTo(cx + unit * 0.16f, crownY + unit * 0.10f)
                    close()
                }
                drawPath(crownPath, Color(0xFFFFD84D))
                drawPath(crownPath, ink, style = Stroke(strokeW * 0.65f, join = StrokeJoin.Round))
            }
            BounzyMood.RAINY_LOFI -> {
                // Gentle falling pastel rain streaks
                for (r in 0..2) {
                    val rx = cx - unit * 0.34f + r * unit * 0.34f
                    val ry = cy - unit * 0.36f + ((bouncePhase / (2f * PI.toFloat()) + r * 0.33f) % 1f) * unit * 0.24f
                    drawLine(Color(0xFF7CD4FF), Offset(rx, ry), Offset(rx - unit * 0.03f, ry + unit * 0.07f), strokeW * 0.55f, StrokeCap.Round)
                }
            }
            BounzyMood.CONDUCTOR_MAESTRO, BounzyMood.VINYL_SPIN_HUG, BounzyMood.KARAOKE_STAR -> {
                val starX = cx + unit * 0.36f * rawCos
                val starY = cy - unit * 0.32f - abs(rawWave) * unit * 0.06f
                drawCircle(Color(0xFFCCFF00), radius = unit * 0.048f, center = Offset(starX, starY))
                drawCircle(ink, radius = unit * 0.048f, center = Offset(starX, starY), style = Stroke(strokeW * 0.5f))
            }
            BounzyMood.SYNTH_KEYTAR -> {
                // Diagonal neon synth keytar across Bounzy's torso with piano keys
                val kx = cx - unit * 0.24f
                val ky = cy + unit * 0.12f
                drawRoundRect(Color(0xFFFF4D9E), Offset(kx, ky), Size(unit * 0.48f, unit * 0.13f), CornerRadius(4f, 4f))
                drawRoundRect(ink, Offset(kx, ky), Size(unit * 0.48f, unit * 0.13f), CornerRadius(4f, 4f), style = Stroke(strokeW * 0.65f))
                for (k in 0..4) {
                    val xk = kx + unit * 0.05f + k * unit * 0.08f
                    drawRect(Color.White, Offset(xk, ky + unit * 0.03f), Size(unit * 0.055f, unit * 0.08f))
                    drawRect(ink, Offset(xk, ky + unit * 0.03f), Size(unit * 0.055f, unit * 0.08f), style = Stroke(1.4f))
                }
            }
            BounzyMood.CASSETTE_BOOGIE -> {
                // Mini bouncing retro cassette tape floating next to Bounzy
                val tx = cx + unit * 0.28f
                val ty = cy - unit * 0.24f + rawWave * unit * 0.04f
                drawRoundRect(Color(0xFFCCFF00), Offset(tx, ty), Size(unit * 0.20f, unit * 0.13f), CornerRadius(4f, 4f))
                drawRoundRect(ink, Offset(tx, ty), Size(unit * 0.20f, unit * 0.13f), CornerRadius(4f, 4f), style = Stroke(strokeW * 0.55f))
                drawCircle(ink, unit * 0.025f, Offset(tx + unit * 0.06f, ty + unit * 0.065f))
                drawCircle(ink, unit * 0.025f, Offset(tx + unit * 0.14f, ty + unit * 0.065f))
            }
            BounzyMood.MOONWALK_SLIDE -> {
                // Sparkling moonwalk slide stars at feet
                for (s in 0..2) {
                    val sx = cx - unit * 0.26f + s * unit * 0.12f - rawCos * unit * 0.05f
                    val sy = h * 0.84f - (s % 2) * unit * 0.04f
                    drawCircle(Color(0xFFFFD84D), unit * 0.032f, Offset(sx, sy))
                    drawCircle(ink, unit * 0.032f, Offset(sx, sy), style = Stroke(1.4f))
                }
            }
            BounzyMood.DRUMMER_BEAT -> {
                // Twin bouncing drumsticks with comic snare sparks
                val stickL = Offset(cx - unit * 0.36f, cy - unit * 0.16f + rawWave * unit * 0.09f)
                val stickR = Offset(cx + unit * 0.36f, cy - unit * 0.16f - rawWave * unit * 0.09f)
                drawLine(Color(0xFFFFD84D), Offset(cx - unit * 0.20f, cy + unit * 0.04f), stickL, strokeW * 0.72f, StrokeCap.Round)
                drawLine(Color(0xFFFFD84D), Offset(cx + unit * 0.20f, cy + unit * 0.04f), stickR, strokeW * 0.72f, StrokeCap.Round)
                drawCircle(Color(0xFFCCFF00), unit * 0.04f, stickL)
                drawCircle(Color(0xFFFF4D9E), unit * 0.04f, stickR)
            }
            BounzyMood.RADIO_TUNER -> {
                // Pulsing FM broadcast arcs above headphones
                for (arcIdx in 1..2) {
                    val r = unit * (0.20f + arcIdx * 0.10f + abs(rawWave) * 0.04f)
                    drawArc(
                        color = if (arcIdx == 1) Color(0xFFCCFF00) else Color(0xFF7CD4FF),
                        startAngle = 220f,
                        sweepAngle = 100f,
                        useCenter = false,
                        topLeft = Offset(cx - r, bodyTop - r * 0.9f),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = strokeW * 0.65f, cap = StrokeCap.Round)
                    )
                }
            }
            BounzyMood.STAR_GAZER -> {
                // Orbiting golden dreamy stars overhead
                for (i in 0..2) {
                    val ang = (spinDeg * PI.toFloat() / 180f) + i * 2.09f
                    val sx = cx + cos(ang) * unit * 0.36f
                    val sy = bodyTop - unit * 0.08f + sin(ang) * unit * 0.09f
                    drawCircle(Color(0xFFFFD84D), unit * 0.042f, Offset(sx, sy))
                    drawCircle(ink, unit * 0.042f, Offset(sx, sy), style = Stroke(1.5f))
                }
            }
            BounzyMood.FIRE_FLAME_HYPE -> {
                // Blazing cartoon hype sparks shooting upward
                for (f in 0..2) {
                    val fx = cx - unit * 0.26f + f * unit * 0.26f
                    val fy = bodyTop - unit * 0.10f - abs(sin(bouncePhase + f)) * unit * 0.12f
                    drawCircle(Color(0xFFFF3B5C), unit * 0.055f, Offset(fx, fy))
                    drawCircle(Color(0xFFFFD84D), unit * 0.030f, Offset(fx, fy + unit * 0.01f))
                }
            }
            BounzyMood.BUBBLE_CHILL -> {
                // Rising cartoon iridescent soap bubbles
                for (b in 0..2) {
                    val bx = cx + (b - 1) * unit * 0.24f + sin(bouncePhase + b) * unit * 0.04f
                    val by = cy - unit * 0.22f - ((bouncePhase / (2f * PI.toFloat()) + b * 0.33f) % 1f) * unit * 0.24f
                    val br = unit * (0.045f + (b % 2) * 0.02f)
                    drawCircle(Color(0x887CD4FF), br, Offset(bx, by))
                    drawCircle(ink, br, Offset(bx, by), style = Stroke(1.6f))
                    drawCircle(Color.White, br * 0.3f, Offset(bx - br * 0.3f, by - br * 0.3f))
                }
            }
            BounzyMood.CAST_BEAM -> {
                // Wireless TV cast signal rings radiating to top-right
                val ox = cx + unit * 0.24f
                val oy = bodyTop - unit * 0.04f
                for (k in 1..3) {
                    val rr = unit * (0.06f * k + abs(rawWave) * 0.03f)
                    drawArc(
                        color = Color(0xFFCCFF00),
                        startAngle = 270f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = Offset(ox - rr, oy - rr),
                        size = Size(rr * 2f, rr * 2f),
                        style = Stroke(strokeW * 0.6f, cap = StrokeCap.Round)
                    )
                }
            }
            BounzyMood.VINYL_CRATE -> {
                // Mini crate of colorful vinyl sleeves held below
                val cw = unit * 0.36f
                val ch = unit * 0.16f
                drawRoundRect(Color(0xFFFF9DE2), Offset(cx - cw * 0.42f, cy + unit * 0.09f), Size(cw * 0.84f, ch * 0.7f), CornerRadius(3f, 3f))
                drawRoundRect(Color(0xFFFFD84D), Offset(cx - cw * 0.5f, cy + unit * 0.14f), Size(cw, ch), CornerRadius(4f, 4f))
                drawRoundRect(ink, Offset(cx - cw * 0.5f, cy + unit * 0.14f), Size(cw, ch), CornerRadius(4f, 4f), style = Stroke(strokeW * 0.65f))
            }
            BounzyMood.HEARTBROKEN_RAIN -> {
                // Personal comic raincloud floating right above Bounzy with animated falling rain streaks
                val clY = bodyTop - unit * 0.14f
                drawCircle(Color(0xFF94A3B8), unit * 0.085f, Offset(cx - unit * 0.09f, clY))
                drawCircle(Color(0xFF94A3B8), unit * 0.10f, Offset(cx, clY - unit * 0.03f))
                drawCircle(Color(0xFF94A3B8), unit * 0.08f, Offset(cx + unit * 0.09f, clY))
                for (r in 0..2) {
                    val rx = cx - unit * 0.12f + r * unit * 0.12f
                    val ry = clY + unit * 0.06f + ((bouncePhase / (2f * PI.toFloat()) + r * 0.33f) % 1f) * unit * 0.16f
                    drawLine(Color(0xFF38BDF8), Offset(rx, ry), Offset(rx - unit * 0.02f, ry + unit * 0.06f), strokeW * 0.6f, StrokeCap.Round)
                }
            }
            BounzyMood.EMOTIONAL_TEARS -> {
                // Floating blue sad teardrops & gentle sighs on both sides
                val p = abs(rawWave) * unit * 0.08f
                drawCircle(Color(0xFF38BDF8), unit * 0.042f, Offset(cx - unit * 0.36f, cy - unit * 0.18f + p))
                drawCircle(Color(0xFF7CD4FF), unit * 0.036f, Offset(cx + unit * 0.36f, cy - unit * 0.22f + p))
            }
            BounzyMood.RAVE_BASS_DROP -> {
                // Pulsing Acid-Lime & Hot-Pink bass shockwaves blasting out from Bounzy
                val r1 = unit * (0.36f + abs(rawWave) * 0.10f)
                val r2 = unit * (0.44f + abs(rawCos) * 0.08f)
                drawCircle(Color(0xFFCCFF00), r1, Offset(cx, cy), style = Stroke(strokeW * 0.72f))
                drawCircle(Color(0xFFFF4D9E), r2, Offset(cx, cy), style = Stroke(strokeW * 0.58f))
            }
            BounzyMood.SLOWED_REVERB_FLOAT -> {
                // Dreamy levitating violet & cyan halo rings
                drawCircle(Color(0xFFC7B8FF).copy(alpha = 0.75f), unit * (0.39f + abs(rawWave) * 0.06f), Offset(cx, cy), style = Stroke(strokeW * 0.6f))
                drawCircle(Color(0xFF7CD4FF).copy(alpha = 0.65f), unit * (0.45f + abs(rawCos) * 0.05f), Offset(cx, cy), style = Stroke(strokeW * 0.45f))
            }
            BounzyMood.ROMANTIC_SWAY -> {
                // Rising twin floating pink hearts
                for (hIdx in 0..1) {
                    val hx = cx + (if (hIdx == 0) -unit * 0.34f else unit * 0.34f)
                    val hy = cy - unit * 0.24f - ((bouncePhase / (2f * PI.toFloat()) + hIdx * 0.5f) % 1f) * unit * 0.16f
                    drawCircle(Color(0xFFFF4D9E), unit * 0.042f, Offset(hx - unit * 0.022f, hy))
                    drawCircle(Color(0xFFFF4D9E), unit * 0.042f, Offset(hx + unit * 0.022f, hy))
                }
            }
            BounzyMood.CHILL_LOFI_SIP -> {
                // Cozy steaming coffee mug held on the right
                val mx = cx + unit * 0.28f
                val my = cy + unit * 0.06f
                drawRoundRect(Color(0xFFFFFBF0), Offset(mx, my), Size(unit * 0.15f, unit * 0.14f), CornerRadius(3f, 3f))
                drawRoundRect(ink, Offset(mx, my), Size(unit * 0.15f, unit * 0.14f), CornerRadius(3f, 3f), style = Stroke(strokeW * 0.55f))
                val stY = my - unit * 0.04f - abs(rawWave) * unit * 0.05f
                drawLine(Color(0xFFCBD5E1), Offset(mx + unit * 0.05f, my - unit * 0.02f), Offset(mx + unit * 0.07f, stY), strokeW * 0.5f, StrokeCap.Round)
            }
            BounzyMood.SPEED_DEMON_HYPER -> {
                // Triple turbo speed-lines + electric bolt
                for (k in 0..2) {
                    val ly = cy - unit * 0.18f + k * unit * 0.16f
                    drawLine(Color(0xFFCCFF00), Offset(cx - unit * 0.48f, ly), Offset(cx - unit * 0.30f, ly), strokeW * 0.8f, StrokeCap.Round)
                }
                drawCircle(Color(0xFFFFD84D), unit * 0.048f, Offset(cx + unit * 0.38f, cy - unit * 0.24f))
            }
            BounzyMood.UPBEAT_PARTY_JUMP -> {
                // Confetti party sparkles & bouncing musical notes on BOTH sides
                val off = abs(rawWave) * unit * 0.09f
                drawCircle(Color(0xFFFF4D9E), unit * 0.046f, Offset(cx - unit * 0.36f, cy - unit * 0.26f - off))
                drawCircle(Color(0xFF7CD4FF), unit * 0.046f, Offset(cx + unit * 0.36f, cy - unit * 0.24f - off))
                drawCircle(Color(0xFFFFD84D), unit * 0.036f, Offset(cx, bodyTop - unit * 0.14f - off * 0.5f))
            }
            BounzyMood.AIR_GUITAR_SOLO -> {
                // Electric lightning guitar fretboard + neon bolts
                drawLine(Color(0xFFFF3B5C), Offset(cx - unit * 0.28f, cy + unit * 0.20f), Offset(cx + unit * 0.34f, cy - unit * 0.12f), strokeW * 1.35f, StrokeCap.Round)
                drawLine(ink, Offset(cx - unit * 0.28f, cy + unit * 0.20f), Offset(cx + unit * 0.34f, cy - unit * 0.12f), strokeW * 0.55f, StrokeCap.Round)
                drawCircle(Color(0xFFCCFF00), unit * 0.075f, Offset(cx - unit * 0.22f, cy + unit * 0.17f))
                drawCircle(ink, unit * 0.075f, Offset(cx - unit * 0.22f, cy + unit * 0.17f), style = Stroke(strokeW * 0.55f))
                drawCircle(Color(0xFFFFD84D), unit * 0.04f, Offset(cx + unit * 0.38f, cy - unit * 0.22f - abs(rawWave) * unit * 0.06f))
            }
            BounzyMood.BREAKDANCE_SPIN -> {
                // Kinetic breakdance floor spin swoosh rings
                drawOval(
                    color = Color(0xFFCCFF00),
                    topLeft = Offset(cx - unit * 0.38f, h * 0.78f),
                    size = Size(unit * 0.76f, unit * 0.12f),
                    style = Stroke(strokeW * 0.7f)
                )
                drawCircle(Color(0xFFFF4D9E), unit * 0.045f, Offset(cx + rawCos * unit * 0.38f, h * 0.84f))
            }
            BounzyMood.HEADBANG_METAL -> {
                // Heavy-metal comic impact bursts & twin horns sparks
                for (i in 0..2) {
                    val ang = (-140f + i * 50f) * (PI / 180.0).toFloat()
                    val r0 = unit * 0.30f
                    val r1 = unit * (0.40f + abs(rawWave) * 0.06f)
                    drawLine(
                        Color(0xFFFF3B5C),
                        Offset(cx + cos(ang) * r0, bodyTop + sin(ang) * r0 * 0.45f),
                        Offset(cx + cos(ang) * r1, bodyTop + sin(ang) * r1 * 0.45f),
                        strokeW * 0.78f,
                        StrokeCap.Round
                    )
                }
            }
            BounzyMood.PIANO_VIRTUOSO -> {
                // Crisp black-and-white grand piano keys floating below
                val px = cx - unit * 0.28f
                val py = cy + unit * 0.14f
                val pw = unit * 0.56f
                val ph = unit * 0.13f
                drawRoundRect(Color.White, Offset(px, py), Size(pw, ph), CornerRadius(3f, 3f))
                drawRoundRect(ink, Offset(px, py), Size(pw, ph), CornerRadius(3f, 3f), style = Stroke(strokeW * 0.6f))
                for (k in 0..4) {
                    val bx = px + unit * 0.07f + k * unit * 0.10f
                    drawRect(ink, Offset(bx, py), Size(unit * 0.045f, ph * 0.58f))
                }
            }
            BounzyMood.SAX_JAZZ_GROOVE -> {
                // Golden brass jazz saxophone curved bell on the right
                val sx = cx + unit * 0.24f
                val sy = cy + unit * 0.02f
                drawLine(Color(0xFFFFD84D), Offset(sx, sy - unit * 0.06f), Offset(sx + unit * 0.08f, sy + unit * 0.14f), strokeW * 1.1f, StrokeCap.Round)
                drawCircle(Color(0xFFFFD84D), unit * 0.065f, Offset(sx + unit * 0.13f, sy + unit * 0.11f))
                drawCircle(ink, unit * 0.065f, Offset(sx + unit * 0.13f, sy + unit * 0.11f), style = Stroke(strokeW * 0.55f))
                drawCircle(Color(0xFFFF9DE2), unit * 0.036f, Offset(sx + unit * 0.18f, sy - unit * 0.16f - abs(rawWave) * unit * 0.06f))
            }
            BounzyMood.VIOLIN_EMOTE -> {
                // Warm wooden violin bow sweeping gracefully with shimmer
                val bowShift = rawCos * unit * 0.08f
                drawLine(Color(0xFFD97706), Offset(cx - unit * 0.34f + bowShift, cy + unit * 0.10f), Offset(cx + unit * 0.34f + bowShift, cy - unit * 0.04f), strokeW * 0.72f, StrokeCap.Round)
                drawCircle(Color(0xFFFFD84D), unit * 0.038f, Offset(cx - unit * 0.30f, cy - unit * 0.26f - abs(rawWave) * unit * 0.05f))
                drawCircle(Color(0xFFC7B8FF), unit * 0.032f, Offset(cx + unit * 0.30f, cy - unit * 0.22f + abs(rawWave) * unit * 0.04f))
            }
            BounzyMood.SKATEBOARD_CRUISE -> {
                // Neo-Brutalist skateboard deck & spinning wheels under Bounzy's feet
                val deckY = h * 0.84f
                drawRoundRect(Color(0xFFFF4D9E), Offset(cx - unit * 0.30f, deckY), Size(unit * 0.60f, unit * 0.065f), CornerRadius(6f, 6f))
                drawRoundRect(ink, Offset(cx - unit * 0.30f, deckY), Size(unit * 0.60f, unit * 0.065f), CornerRadius(6f, 6f), style = Stroke(strokeW * 0.5f))
                drawCircle(Color(0xFFCCFF00), unit * 0.042f, Offset(cx - unit * 0.18f, deckY + unit * 0.085f))
                drawCircle(Color(0xFFCCFF00), unit * 0.042f, Offset(cx + unit * 0.18f, deckY + unit * 0.085f))
                drawCircle(ink, unit * 0.042f, Offset(cx - unit * 0.18f, deckY + unit * 0.085f), style = Stroke(1.5f))
                drawCircle(ink, unit * 0.042f, Offset(cx + unit * 0.18f, deckY + unit * 0.085f), style = Stroke(1.5f))
            }
            BounzyMood.GAMER_COMBO -> {
                // Retro gamepad controller + neon pixel button sparks
                val gx = cx - unit * 0.20f
                val gy = cy + unit * 0.13f
                drawRoundRect(Color(0xFF1E293B), Offset(gx, gy), Size(unit * 0.40f, unit * 0.14f), CornerRadius(8f, 8f))
                drawRoundRect(ink, Offset(gx, gy), Size(unit * 0.40f, unit * 0.14f), CornerRadius(8f, 8f), style = Stroke(strokeW * 0.55f))
                drawCircle(Color(0xFFCCFF00), unit * 0.028f, Offset(gx + unit * 0.10f, gy + unit * 0.07f))
                drawCircle(Color(0xFFFF4D9E), unit * 0.025f, Offset(gx + unit * 0.28f, gy + unit * 0.055f))
                drawCircle(Color(0xFF7CD4FF), unit * 0.025f, Offset(gx + unit * 0.33f, gy + unit * 0.085f))
            }
            BounzyMood.ASTRONAUT_ZERO_G -> {
                // Glass zero-gravity space bubble helmet + orbiting mini ringed planet
                drawCircle(Color(0x337CD4FF), unit * 0.38f, Offset(cx, cy))
                drawCircle(Color(0xFF7CD4FF), unit * 0.38f, Offset(cx, cy), style = Stroke(strokeW * 0.6f))
                val pAng = spinDeg * PI.toFloat() / 180f
                drawCircle(Color(0xFFFFD84D), unit * 0.05f, Offset(cx + cos(pAng) * unit * 0.42f, cy + sin(pAng) * unit * 0.16f))
            }
            BounzyMood.COFFEE_MORNING_VIBE -> {
                // Warm morning latte cup + golden sunrise halo rays
                val mx = cx + unit * 0.24f
                val my = cy + unit * 0.08f
                drawRoundRect(Color(0xFFFFFBF0), Offset(mx, my), Size(unit * 0.17f, unit * 0.14f), CornerRadius(4f, 4f))
                drawRoundRect(ink, Offset(mx, my), Size(unit * 0.17f, unit * 0.14f), CornerRadius(4f, 4f), style = Stroke(strokeW * 0.55f))
                drawCircle(Color(0xFFFFD84D), unit * 0.055f, Offset(cx - unit * 0.32f, bodyTop - unit * 0.08f))
            }
            BounzyMood.SUNSET_BEACH_SWAY -> {
                // Glowing sunset sun disc + cyan ocean ripple beneath
                drawCircle(Color(0xFFFF6B57), unit * 0.095f, Offset(cx + unit * 0.32f, bodyTop - unit * 0.06f))
                drawArc(
                    color = Color(0xFF7CD4FF),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - unit * 0.34f, h * 0.80f),
                    size = Size(unit * 0.68f, unit * 0.10f),
                    style = Stroke(strokeW * 0.65f, cap = StrokeCap.Round)
                )
            }
            BounzyMood.CYBER_GLITCH_PULSE -> {
                // Chromatic Neo-Brutal cyan & magenta glitch scan bars
                val shift = rawWave * unit * 0.06f
                drawRect(Color(0xCC00F0FF), Offset(cx - unit * 0.42f + shift, cy - unit * 0.22f), Size(unit * 0.18f, unit * 0.04f))
                drawRect(Color(0xCCFF2A85), Offset(cx + unit * 0.24f - shift, cy + unit * 0.10f), Size(unit * 0.20f, unit * 0.04f))
                drawRect(Color(0xCCFFEB3B), Offset(cx - unit * 0.36f - shift, cy + unit * 0.18f), Size(unit * 0.14f, unit * 0.035f))
            }
            BounzyMood.FIREWORKS_FINALE -> {
                // Twin bursting starburst fireworks exploding overhead
                val burst = 0.06f + abs(rawWave) * 0.07f
                val fx1 = cx - unit * 0.28f
                val fy1 = bodyTop - unit * 0.10f
                val fx2 = cx + unit * 0.28f
                val fy2 = bodyTop - unit * 0.14f
                for (ray in 0..5) {
                    val a = ray * (PI / 3.0).toFloat()
                    drawLine(Color(0xFFFFD84D), Offset(fx1, fy1), Offset(fx1 + cos(a) * unit * burst, fy1 + sin(a) * unit * burst), strokeW * 0.55f, StrokeCap.Round)
                    drawLine(Color(0xFFCCFF00), Offset(fx2, fy2), Offset(fx2 + cos(a) * unit * burst, fy2 + sin(a) * unit * burst), strokeW * 0.55f, StrokeCap.Round)
                }
            }
            BounzyMood.SLEEPY_CLOUD_DRIFT -> {
                // Fluffy dreamy pastel cloud underneath Bounzy + tiny crescent star
                val cY = h * 0.82f
                drawCircle(Color(0xFFFFFBF0), unit * 0.085f, Offset(cx - unit * 0.14f, cY))
                drawCircle(Color(0xFFFFFBF0), unit * 0.105f, Offset(cx, cY - unit * 0.02f))
                drawCircle(Color(0xFFFFFBF0), unit * 0.085f, Offset(cx + unit * 0.14f, cY))
                drawCircle(Color(0xFFFFD84D), unit * 0.042f, Offset(cx + unit * 0.34f, bodyTop - unit * 0.06f))
            }
            BounzyMood.EUROVISION_STAGE_DIVA -> {
                val beamA = (rawWave * 0.14f)
                drawLine(Color(0x99FFD84D), Offset(cx - unit * 0.44f, bodyTop - unit * 0.20f), Offset(cx - unit * 0.05f + unit * beamA, cy + unit * 0.34f), strokeW * 1.4f, StrokeCap.Round)
                drawLine(Color(0x99FF4F9A), Offset(cx + unit * 0.44f, bodyTop - unit * 0.20f), Offset(cx + unit * 0.05f - unit * beamA, cy + unit * 0.34f), strokeW * 1.4f, StrokeCap.Round)
                drawCircle(Color(0xFFCCFF00), unit * 0.055f, Offset(cx - unit * 0.34f, bodyTop - unit * 0.04f))
                drawCircle(Color(0xFF7CD4FF), unit * 0.048f, Offset(cx + unit * 0.35f, bodyTop - unit * 0.08f))
            }
            BounzyMood.KPOP_LIGHTSTICK_WAVE -> {
                val swayX = rawWave * unit * 0.14f
                val stickBase = Offset(cx + unit * 0.30f, cy + unit * 0.12f)
                val stickTop = Offset(cx + unit * 0.34f + swayX, bodyTop - unit * 0.08f)
                drawLine(ink, stickBase, stickTop, strokeW * 0.9f, StrokeCap.Round)
                drawCircle(Color(0x66FF9DE2), unit * 0.13f, stickTop)
                drawCircle(Color(0xFFFF4F9A), unit * 0.08f, stickTop)
                drawCircle(ink, unit * 0.08f, stickTop, style = Stroke(strokeW * 0.55f))
                drawCircle(Color.White, unit * 0.025f, stickTop + Offset(-unit * 0.02f, -unit * 0.02f))
            }
            BounzyMood.LOFI_CAT_NAP -> {
                val catC = Offset(cx + unit * 0.28f, h * 0.78f)
                drawOval(Color(0xFFFFB86C), Offset(catC.x - unit * 0.12f, catC.y - unit * 0.07f), Size(unit * 0.24f, unit * 0.14f))
                drawOval(ink, Offset(catC.x - unit * 0.12f, catC.y - unit * 0.07f), Size(unit * 0.24f, unit * 0.14f), style = Stroke(strokeW * 0.55f))
                val earL = Path().apply {
                    moveTo(catC.x - unit * 0.09f, catC.y - unit * 0.05f)
                    lineTo(catC.x - unit * 0.06f, catC.y - unit * 0.12f)
                    lineTo(catC.x - unit * 0.01f, catC.y - unit * 0.06f)
                    close()
                }
                val earR = Path().apply {
                    moveTo(catC.x + unit * 0.01f, catC.y - unit * 0.06f)
                    lineTo(catC.x + unit * 0.06f, catC.y - unit * 0.12f)
                    lineTo(catC.x + unit * 0.09f, catC.y - unit * 0.05f)
                    close()
                }
                drawPath(earL, Color(0xFFFFB86C))
                drawPath(earR, Color(0xFFFFB86C))
                drawPath(earL, ink, style = Stroke(strokeW * 0.45f))
                drawPath(earR, ink, style = Stroke(strokeW * 0.45f))
            }
            BounzyMood.SYNTHWAVE_CRUISE -> {
                val sunCenter = Offset(cx, bodyTop - unit * 0.04f)
                drawCircle(Color(0xFFFF4F9A), unit * 0.11f, sunCenter)
                drawLine(Color(0xFFFFD84D), Offset(sunCenter.x - unit * 0.10f, sunCenter.y + unit * 0.02f), Offset(sunCenter.x + unit * 0.10f, sunCenter.y + unit * 0.02f), strokeW * 0.5f)
                drawLine(Color(0xFFFFD84D), Offset(sunCenter.x - unit * 0.08f, sunCenter.y + unit * 0.06f), Offset(sunCenter.x + unit * 0.08f, sunCenter.y + unit * 0.06f), strokeW * 0.5f)
                for (g in -2..2) {
                    drawLine(Color(0xAA00E5FF), Offset(cx + g * unit * 0.16f, h * 0.85f), Offset(cx + g * unit * 0.08f, h * 0.74f), strokeW * 0.45f)
                }
            }
            BounzyMood.ORCHESTRA_GRAND_FINALE -> {
                val batonTip = Offset(cx + unit * 0.40f, bodyTop - unit * 0.06f + rawWave * unit * 0.14f)
                val batonGrip = Offset(cx + unit * 0.22f, cy + unit * 0.04f)
                drawLine(Color(0xFFFFFBF0), batonGrip, batonTip, strokeW * 0.7f, StrokeCap.Round)
                drawCircle(Color(0xFFFFD84D), unit * 0.036f, batonTip)
                drawArc(Color(0x88FFD84D), 210f, 120f, false, Offset(cx - unit * 0.40f, bodyTop - unit * 0.14f), Size(unit * 0.80f, unit * 0.28f), style = Stroke(strokeW * 0.5f))
            }
            BounzyMood.VINYL_SCRATCH_DUEL -> {
                val d1 = Offset(cx - unit * 0.28f, h * 0.80f)
                val d2 = Offset(cx + unit * 0.28f, h * 0.80f)
                drawCircle(ink, unit * 0.11f, d1)
                drawCircle(Color(0xFFCCFF00), unit * 0.045f, d1)
                drawCircle(ink, unit * 0.11f, d2)
                drawCircle(Color(0xFFFF4F9A), unit * 0.045f, d2)
            }
            BounzyMood.NEON_SKATER_FLIP -> {
                val deckY = h * 0.83f - abs(rawWave) * unit * 0.05f
                drawRoundRect(Color(0xFF00E5FF), Offset(cx - unit * 0.30f, deckY), Size(unit * 0.60f, unit * 0.065f), CornerRadius(unit * 0.03f))
                drawRoundRect(ink, Offset(cx - unit * 0.30f, deckY), Size(unit * 0.60f, unit * 0.065f), CornerRadius(unit * 0.03f), style = Stroke(strokeW * 0.55f))
                drawCircle(Color(0xFFFF4F9A), unit * 0.045f, Offset(cx - unit * 0.18f, deckY + unit * 0.08f))
                drawCircle(Color(0xFFFFD84D), unit * 0.045f, Offset(cx + unit * 0.18f, deckY + unit * 0.08f))
            }
            BounzyMood.KARAOKE_MIC_DROP -> {
                val dropY = cy + unit * 0.10f + abs(rawWave) * unit * 0.16f
                val micPos = Offset(cx + unit * 0.30f, dropY)
                drawLine(ink, micPos, micPos + Offset(unit * 0.05f, unit * 0.14f), strokeW * 1.1f, StrokeCap.Round)
                drawCircle(Color(0xFFCBD5E1), unit * 0.065f, micPos)
                drawCircle(ink, unit * 0.065f, micPos, style = Stroke(strokeW * 0.55f))
                drawArc(Color(0xFFFFD84D), 0f, 180f, false, Offset(micPos.x - unit * 0.10f, h * 0.80f), Size(unit * 0.20f, unit * 0.06f), style = Stroke(strokeW * 0.55f))
            }
            BounzyMood.CHAMPION_TROPHY_HOIST -> {
                val tTop = Offset(cx + unit * 0.30f, bodyTop - unit * 0.02f - abs(rawWave) * unit * 0.05f)
                drawRoundRect(Color(0xFFFFD23F), Offset(tTop.x - unit * 0.085f, tTop.y), Size(unit * 0.17f, unit * 0.14f), CornerRadius(unit * 0.04f))
                drawRoundRect(ink, Offset(tTop.x - unit * 0.085f, tTop.y), Size(unit * 0.17f, unit * 0.14f), CornerRadius(unit * 0.04f), style = Stroke(strokeW * 0.55f))
                drawRect(Color(0xFFFFD23F), Offset(tTop.x - unit * 0.025f, tTop.y + unit * 0.14f), Size(unit * 0.05f, unit * 0.06f))
                drawRect(ink, Offset(tTop.x - unit * 0.07f, tTop.y + unit * 0.19f), Size(unit * 0.14f, unit * 0.04f))
            }
            BounzyMood.MIDNIGHT_CITY_POP -> {
                val bY = h * 0.83f
                drawRect(Color(0xFF1E293B), Offset(cx - unit * 0.42f, bY - unit * 0.18f), Size(unit * 0.11f, unit * 0.18f))
                drawRect(Color(0xFF334155), Offset(cx + unit * 0.30f, bY - unit * 0.24f), Size(unit * 0.12f, unit * 0.24f))
                drawRect(Color(0xFFFFD84D), Offset(cx + unit * 0.33f, bY - unit * 0.19f), Size(unit * 0.025f, unit * 0.025f))
                drawRect(Color(0xFF00E5FF), Offset(cx + unit * 0.37f, bY - unit * 0.13f), Size(unit * 0.025f, unit * 0.025f))
                drawCircle(Color(0xFFFFF1A8), unit * 0.07f, Offset(cx - unit * 0.32f, bodyTop - unit * 0.08f))
            }
            BounzyMood.CHERRY_BLOSSOM_SWAY -> {
                val drift = rawWave * unit * 0.08f
                drawOval(Color(0xFFFFB7D5), Offset(cx - unit * 0.38f + drift, bodyTop + unit * 0.02f), Size(unit * 0.08f, unit * 0.045f))
                drawOval(Color(0xFFFF9DE2), Offset(cx + unit * 0.30f - drift, bodyTop - unit * 0.04f), Size(unit * 0.075f, unit * 0.042f))
                drawOval(Color(0xFFFFD1E6), Offset(cx + unit * 0.26f + drift, cy + unit * 0.16f), Size(unit * 0.07f, unit * 0.04f))
            }
            BounzyMood.CYBER_HOLOGRAM_DANCE -> {
                val pulseRing = unit * (0.34f + abs(rawWave) * 0.06f)
                drawCircle(Color(0x6600E5FF), pulseRing, Offset(cx, cy), style = Stroke(strokeW * 0.65f))
                drawLine(Color(0x99CCFF00), Offset(cx - unit * 0.36f, cy + rawWave * unit * 0.18f), Offset(cx + unit * 0.36f, cy + rawWave * unit * 0.18f), strokeW * 0.55f)
            }
            BounzyMood.ACOUSTIC_CAMPFIRE_STRUM -> {
                val fireBase = Offset(cx + unit * 0.30f, h * 0.80f)
                drawCircle(Color(0xFFFF6B35), unit * (0.075f + abs(rawWave) * 0.02f), fireBase)
                drawCircle(Color(0xFFFFD84D), unit * 0.042f, fireBase + Offset(0f, unit * 0.01f))
                drawLine(Color(0xFF78350F), fireBase + Offset(-unit * 0.08f, unit * 0.06f), fireBase + Offset(unit * 0.08f, unit * 0.04f), strokeW * 0.7f, StrokeCap.Round)
            }
            BounzyMood.FESTIVAL_CONFETTI_CANNON -> {
                val cols = listOf(Color(0xFFCCFF00), Color(0xFFFF4F9A), Color(0xFF7CD4FF), Color(0xFFFFD84D))
                for (k in 0..7) {
                    val ang = k * (PI / 4.0).toFloat() + rawWave * 0.25f
                    val dist = unit * (0.32f + (k % 2) * 0.07f + abs(rawWave) * 0.05f)
                    val px = cx + cos(ang) * dist
                    val py = cy - unit * 0.08f + sin(ang) * dist * 0.72f
                    drawRect(cols[k % cols.size], Offset(px, py), Size(unit * 0.055f, unit * 0.032f))
                }
            }
            BounzyMood.BEATBOX_BOOMBOX -> {
                val boxTL = Offset(cx + unit * 0.16f, h * 0.66f)
                drawRoundRect(Color(0xFF1F2937), boxTL, Size(unit * 0.28f, unit * 0.17f), CornerRadius(unit * 0.03f))
                drawRoundRect(ink, boxTL, Size(unit * 0.28f, unit * 0.17f), CornerRadius(unit * 0.03f), style = Stroke(strokeW * 0.55f))
                val spR = unit * (0.042f + abs(rawWave) * 0.012f)
                drawCircle(Color(0xFFCCFF00), spR, boxTL + Offset(unit * 0.07f, unit * 0.09f))
                drawCircle(Color(0xFFFF4F9A), spR, boxTL + Offset(unit * 0.21f, unit * 0.09f))
            }
            BounzyMood.VINYL_RECORD_COLLECTOR -> {
                val sleeve = Offset(cx - unit * 0.42f, cy + unit * 0.04f)
                drawCircle(ink, unit * 0.095f, sleeve + Offset(unit * 0.13f, unit * 0.09f))
                drawCircle(Color(0xFFFF4F9A), unit * 0.032f, sleeve + Offset(unit * 0.13f, unit * 0.09f))
                drawRoundRect(Color(0xFFFFD84D), sleeve, Size(unit * 0.16f, unit * 0.16f), CornerRadius(unit * 0.02f))
                drawRoundRect(ink, sleeve, Size(unit * 0.16f, unit * 0.16f), CornerRadius(unit * 0.02f), style = Stroke(strokeW * 0.55f))
            }
            BounzyMood.PARTY_JAM_HOST -> {
                val deckL = Offset(cx - unit * 0.32f, h * 0.77f)
                val deckR = Offset(cx + unit * 0.32f, h * 0.77f)
                drawCircle(ink, unit * 0.11f, deckL)
                drawCircle(Color(0xFFCCFF00), unit * 0.045f, deckL)
                drawCircle(ink, unit * 0.11f, deckR)
                drawCircle(Color(0xFFFF4D9E), unit * 0.045f, deckR)
                val waveR = unit * (0.14f + abs(rawWave) * 0.08f)
                drawArc(Color(0xFF7CD4FF), 205f, 130f, false, Offset(cx - waveR, bodyTop - unit * 0.22f), Size(waveR * 2f, waveR * 1.1f), style = Stroke(strokeW * 0.75f, cap = StrokeCap.Round))
            }
            BounzyMood.PARTY_SYNC_DANCE -> {
                val pulseA = unit * (0.06f + abs(rawWave) * 0.03f)
                drawCircle(Color(0xFFCCFF00), pulseA, Offset(cx - unit * 0.38f, cy - unit * 0.14f))
                drawCircle(Color(0xFFFF4D9E), pulseA, Offset(cx + unit * 0.38f, cy - unit * 0.14f))
                drawLine(Color(0xFF7CD4FF), Offset(cx - unit * 0.32f, cy - unit * 0.14f), Offset(cx + unit * 0.32f, cy - unit * 0.14f), strokeW * 0.55f, StrokeCap.Round)
            }
            BounzyMood.PARTY_CROWD_WAVE -> {
                val lift = abs(rawWave) * unit * 0.10f
                drawCircle(Color(0xFFFFD84D), unit * 0.055f, Offset(cx - unit * 0.34f, bodyTop - unit * 0.04f - lift))
                drawCircle(Color(0xFFCCFF00), unit * 0.055f, Offset(cx, bodyTop - unit * 0.12f - lift))
                drawCircle(Color(0xFFFF4D9E), unit * 0.055f, Offset(cx + unit * 0.34f, bodyTop - unit * 0.04f - lift))
            }
            BounzyMood.BEAM_THROW_SEND -> {
                val fly = ((rawWave + 1f) * 0.5f) * unit * 0.18f
                val pStart = Offset(cx + unit * 0.16f, bodyTop + unit * 0.04f)
                val pTip = Offset(cx + unit * 0.36f + fly, bodyTop - unit * 0.14f - fly * 0.6f)
                drawLine(Color(0xFF7CD4FF), pStart, pTip, strokeW * 0.9f, StrokeCap.Round)
                val arrow = Path().apply {
                    moveTo(pTip.x, pTip.y)
                    lineTo(pTip.x - unit * 0.11f, pTip.y + unit * 0.02f)
                    lineTo(pTip.x - unit * 0.03f, pTip.y + unit * 0.11f)
                    close()
                }
                drawPath(arrow, Color(0xFFCCFF00))
                drawPath(arrow, ink, style = Stroke(strokeW * 0.5f, join = StrokeJoin.Round))
            }
            BounzyMood.BEAM_CATCH_DROP -> {
                val r1 = unit * (0.28f + abs(rawWave) * 0.09f)
                drawCircle(Color(0x99CCFF00), r1, Offset(cx, cy), style = Stroke(strokeW * 0.7f))
                drawCircle(Color(0xFFFFD84D), unit * 0.065f, Offset(cx, bodyTop - unit * 0.09f + abs(rawWave) * unit * 0.05f))
            }
            BounzyMood.ROCKET_FILE_DELIVERY -> {
                val lift = abs(rawWave) * unit * 0.12f
                val rx = cx + unit * 0.34f
                val ry = cy - unit * 0.04f - lift
                val rocket = Path().apply {
                    moveTo(rx, ry - unit * 0.14f)
                    lineTo(rx + unit * 0.07f, ry + unit * 0.05f)
                    lineTo(rx - unit * 0.07f, ry + unit * 0.05f)
                    close()
                }
                drawPath(rocket, Color(0xFFFF4D9E))
                drawPath(rocket, ink, style = Stroke(strokeW * 0.5f, join = StrokeJoin.Round))
                drawCircle(Color(0xFFFFD84D), unit * 0.045f, Offset(rx, ry + unit * 0.09f))
            }
            BounzyMood.REPLAY_HYPE_REVEAL -> {
                val burst = 0.08f + abs(rawWave) * 0.08f
                for (ray in 0..7) {
                    val a = ray * (PI / 4.0).toFloat()
                    drawLine(
                        color = if (ray % 2 == 0) Color(0xFFFF4D9E) else Color(0xFF7CD4FF),
                        start = Offset(cx + cos(a) * unit * 0.30f, cy + sin(a) * unit * 0.28f),
                        end = Offset(cx + cos(a) * unit * (0.34f + burst), cy + sin(a) * unit * (0.32f + burst)),
                        strokeWidth = strokeW * 0.7f,
                        cap = StrokeCap.Round
                    )
                }
            }
            BounzyMood.REPLAY_CROWN_FLEX -> {
                val crTop = bodyTop - unit * 0.13f - abs(rawWave) * unit * 0.03f
                val crown = Path().apply {
                    moveTo(cx - unit * 0.16f, bodyTop + unit * 0.01f)
                    lineTo(cx - unit * 0.19f, crTop)
                    lineTo(cx - unit * 0.06f, crTop + unit * 0.07f)
                    lineTo(cx, crTop - unit * 0.03f)
                    lineTo(cx + unit * 0.06f, crTop + unit * 0.07f)
                    lineTo(cx + unit * 0.19f, crTop)
                    lineTo(cx + unit * 0.16f, bodyTop + unit * 0.01f)
                    close()
                }
                drawPath(crown, Color(0xFFFFD84D))
                drawPath(crown, ink, style = Stroke(strokeW * 0.6f, join = StrokeJoin.Round))
            }
            else -> Unit
        }
    }
}

/**
 * Interactive Playful Bounzy Mascot Sticker:
 * Tap once to cycle fun cartoon moods (Running, Listening, Dancing, DJ, Cool Shades, Sleepy, Excited).
 * Poke 4 times fast -> Bounzy stomps in ANGRY_STOMP mode with comic steam clouds & speech callout
 */
@Composable
fun InteractiveBounzyBuddy(
    defaultMood: BounzyMood = BounzyMood.HAPPY_BOUNCE,
    size: Dp = 54.dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val cycleOrder = remember {
        listOf(
            BounzyMood.HAPPY_BOUNCE,
            BounzyMood.WAVE_GREETING,
            BounzyMood.RUNNING,
            BounzyMood.LISTENING_VIBE,
            BounzyMood.DANCING_GROOVE,
            BounzyMood.SINGING_KARAOKE,
            BounzyMood.KARAOKE_STAR,
            BounzyMood.DJ_SCRATCH,
            BounzyMood.GUITAR_SHRED,
            BounzyMood.ROCK_HYPE,
            BounzyMood.DISCO_FEVER,
            BounzyMood.HEART_EYES_LOVE,
            BounzyMood.CROWN_CHAMPION,
            BounzyMood.SHADES_COOL,
            BounzyMood.READING_BOOK,
            BounzyMood.SEARCH_DETECTIVE,
            BounzyMood.PAINTING_STUDIO,
            BounzyMood.FLOATING_ZEN,
            BounzyMood.RAINY_LOFI,
            BounzyMood.CONDUCTOR_MAESTRO,
            BounzyMood.VINYL_SPIN_HUG,
            BounzyMood.SYNTH_KEYTAR,
            BounzyMood.CASSETTE_BOOGIE,
            BounzyMood.MOONWALK_SLIDE,
            BounzyMood.DRUMMER_BEAT,
            BounzyMood.RADIO_TUNER,
            BounzyMood.STAR_GAZER,
            BounzyMood.FIRE_FLAME_HYPE,
            BounzyMood.BUBBLE_CHILL,
            BounzyMood.CAST_BEAM,
            BounzyMood.VINYL_CRATE,
            BounzyMood.EXCITED_JUMP,
            BounzyMood.AIR_GUITAR_SOLO,
            BounzyMood.BREAKDANCE_SPIN,
            BounzyMood.HEADBANG_METAL,
            BounzyMood.PIANO_VIRTUOSO,
            BounzyMood.SAX_JAZZ_GROOVE,
            BounzyMood.VIOLIN_EMOTE,
            BounzyMood.SKATEBOARD_CRUISE,
            BounzyMood.GAMER_COMBO,
            BounzyMood.ASTRONAUT_ZERO_G,
            BounzyMood.COFFEE_MORNING_VIBE,
            BounzyMood.SUNSET_BEACH_SWAY,
            BounzyMood.CYBER_GLITCH_PULSE,
            BounzyMood.FIREWORKS_FINALE,
            BounzyMood.SLEEPY_CLOUD_DRIFT,
            BounzyMood.SAD_CRYING,
            BounzyMood.SLEEPY_ZZZ
        )
    }
    var mood by remember(defaultMood) { mutableStateOf(defaultMood) }
    var rapidPokes by remember { mutableIntStateOf(0) }
    var lastPokeMs by remember { mutableLongStateOf(0L) }
    var quip by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(quip) {
        if (quip != null) {
            delay(1800L)
            quip = null
            if (mood == BounzyMood.ANGRY_STOMP) mood = defaultMood
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        AnimatedVisibility(
            visible = quip != null,
            enter = scaleIn(spring(dampingRatio = 0.5f)) + fadeIn(),
            exit = scaleOut() + fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (mood == BounzyMood.ANGRY_STOMP) Color(0xFFFF6B57) else Color(0xFFCCFF00))
                    .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = quip.orEmpty(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 8.sp
                    ),
                    color = Color(0xFF111111)
                )
            }
        }
        BounzeMascotCanvas(
            mood = mood,
            accentColor = Color(0xFFCCFF00),
            secondaryColor = Color(0xFFFF9DE2),
            modifier = Modifier
                .size(size)
                .bouncyClick {
                    val now = System.currentTimeMillis()
                    if (now - lastPokeMs < 650L) rapidPokes++ else rapidPokes = 1
                    lastPokeMs = now
                    if (rapidPokes >= 4) {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        mood = BounzyMood.ANGRY_STOMP
                        quip = "HEY! STOP POKING!"
                        rapidPokes = 0
                    } else {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        val nextIdx = (cycleOrder.indexOf(mood) + 1) % cycleOrder.size
                        mood = cycleOrder[nextIdx]
                        quip = mood.label
                    }
                }
        )
    }
}

/**
 * Playful Neo-Brutalist Mascot Loading & Buffering View | replaces plain CircularProgressIndicator
 * across streaming, search, artist catalog, lyrics, and buffering states
 */
@Composable
fun BounzeMascotLoader(
    label: String = "BOUNZING AUDIO…",
    subLabel: String? = null,
    mascotSize: Dp = 68.dp,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val inf = rememberInfiniteTransition(label = "loader_eq")
    val barPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "loader_bar_phase"
    )

    if (compact) {
        Row(
            modifier = modifier
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.palette.surface)
                .border(2.2.dp, tokens.palette.ink, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BounzeMascotCanvas(
                mood = BounzyMood.RUNNING,
                accentColor = tokens.palette.accent,
                secondaryColor = tokens.palette.accent2,
                modifier = Modifier.size(38.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = tokens.palette.ink
                )
                if (!subLabel.isNullOrBlank()) {
                    Text(
                        text = subLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.palette.inkMuted
                    )
                }
            }
        }
        return
    }

    Box(modifier = modifier.padding(end = 5.dp, bottom = 5.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 5.dp, y = 5.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(tokens.palette.surface)
                .border(2.4.dp, tokens.palette.ink, RoundedCornerShape(20.dp))
                .padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BounzeMascotCanvas(
                mood = BounzyMood.LOADING_SPIN,
                accentColor = Color(0xFFCCFF00),
                secondaryColor = Color(0xFFFF9DE2),
                modifier = Modifier.size(mascotSize)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.height(18.dp)
            ) {
                for (i in 0 until 7) {
                    val hFrac = (0.32f + 0.68f * ((sin(barPhase + i * 0.85f) + 1f) * 0.5f)).coerceIn(0.25f, 1f)
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height((16f * hFrac).dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (i % 2 == 0) Color(0xFFCCFF00) else Color(0xFFFF9DE2))
                            .border(1.dp, Color(0xFF111111), RoundedCornerShape(3.dp))
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                ),
                color = tokens.palette.ink,
                textAlign = TextAlign.Center
            )
            if (!subLabel.isNullOrBlank()) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.palette.inkMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Playful Neo-Brutalist Running Mascot Transition Pill whenever moving between app sections
 */
@Composable
fun BounzeMascotNavPeek(
    destinationLabel: String,
    triggerNonce: Long,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(triggerNonce) {
        if (triggerNonce > 0L) {
            visible = true
            delay(1050L)
            visible = false
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(
            initialOffsetX = { -it / 2 },
            animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium)
        ) + fadeIn(tween(140)) + scaleIn(initialScale = 0.84f),
        exit = slideOutHorizontally(targetOffsetX = { it / 2 }) + fadeOut(tween(200)),
        modifier = modifier
    ) {
        Box(modifier = Modifier.padding(end = 3.dp, bottom = 3.dp)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 3.dp, y = 3.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF111111))
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.palette.accent)
                    .border(2.4.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BounzeMascotCanvas(
                    mood = BounzyMood.RUNNING,
                    accentColor = Color(0xFFFFD84D),
                    secondaryColor = Color(0xFFFF9DE2),
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = destinationLabel.uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    ),
                    color = Color(0xFF111111)
                )
            }
        }
    }
}

// Real target-anchored poweramp-style coach marks with exact curved arrows

data class CoachAnchorBounds(
    val rect: Rect,
    val unclippedW: Float,
    val unclippedH: Float
)

object BounzeCoachAnchorRegistry {
    private val anchors = mutableStateMapOf<String, CoachAnchorBounds>()

    fun register(id: String, rect: Rect, unclippedW: Float, unclippedH: Float) {
        if (rect.width > 2f && rect.height > 2f && unclippedW > 2f && unclippedH > 2f) {
            anchors[id] = CoachAnchorBounds(rect, unclippedW, unclippedH)
        } else {
            anchors.remove(id)
        }
    }

    fun unregister(id: String) {
        anchors.remove(id)
    }

    fun get(id: String?): Rect? = if (id.isNullOrBlank()) null else anchors[id]?.rect

    fun getBounds(id: String?): CoachAnchorBounds? = if (id.isNullOrBlank()) null else anchors[id]
}

fun Modifier.coachAnchor(id: String): Modifier = composed {
    DisposableEffect(id) {
        onDispose { BounzeCoachAnchorRegistry.unregister(id) }
    }
    this.onGloballyPositioned { coords ->
        if (coords.isAttached) {
            val r = coords.boundsInWindow()
            val uw = coords.size.width.toFloat()
            val uh = coords.size.height.toFloat()
            if (r.width > 2f && r.height > 2f) {
                BounzeCoachAnchorRegistry.register(id, r, uw, uh)
            } else {
                BounzeCoachAnchorRegistry.unregister(id)
            }
        } else {
            BounzeCoachAnchorRegistry.unregister(id)
        }
    }
}

enum class CoachArrowDirection {
    UP_LEFT,
    UP_RIGHT,
    DOWN_LEFT,
    DOWN_RIGHT,
    DOWN_CENTER,
    UP_CENTER
}

data class BounzeCoachStep(
    val title: String,
    val description: String,
    val arrowDirection: CoachArrowDirection = CoachArrowDirection.DOWN_CENTER,
    val badge: String = "TIP",
    val anchorId: String? = null,
    val mascotMood: BounzyMood = BounzyMood.WINK_GUIDE
)

object BounzeCoachMarkStore {
    private const val PREF_NAME = "bounze_coach_marks_v4"
    val globalResetCounter = mutableIntStateOf(0)
    private val inMemorySeen = java.util.Collections.synchronizedSet(HashSet<String>())

    fun hasSeen(context: Context, screenId: String): Boolean {
        val key = "seen_$screenId"
        if (inMemorySeen.contains(key)) return true
        val persisted = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(key, false)
        if (persisted) inMemorySeen.add(key)
        return persisted
    }

    fun markSeen(context: Context, screenId: String) {
        val key = "seen_$screenId"
        inMemorySeen.add(key)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(key, true)
            .commit()
    }

    fun markScreenCompleted(context: Context, screenId: String, steps: List<BounzeCoachStep>) {
        val editor = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
        val screenKey = "seen_$screenId"
        inMemorySeen.add(screenKey)
        editor.putBoolean(screenKey, true)
        steps.forEach { s ->
            val stepKey = "seen_${screenId}__${s.anchorId ?: s.title}"
            inMemorySeen.add(stepKey)
            editor.putBoolean(stepKey, true)
        }
        editor.commit()
    }

    fun resetAll(context: Context) {
        inMemorySeen.clear()
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        globalResetCounter.intValue++
    }

    val librarySteps = listOf(
        BounzeCoachStep(
            title = "Albums, Folders & Artist Photos",
            description = "Browse Songs, Albums, Artists, 3D Bookshelf & Folders! Tap Bounzy anytime for 38 cartoon animations!",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "LIBRARY",
            anchorId = "coach_library_top",
            mascotMood = BounzyMood.HAPPY_BOUNCE
        ),
        BounzeCoachStep(
            title = "Quick Mix & Creative Export Studio",
            description = "Tap the sparkle icon to jump straight into Instant Mixes, Receipts, Photocards & Print Posters!",
            arrowDirection = CoachArrowDirection.UP_RIGHT,
            badge = "STUDIO",
            anchorId = "coach_library_studio_btn",
            mascotMood = BounzyMood.PAINTING_STUDIO
        ),
        BounzeCoachStep(
            title = "Instant Light / Dark Theme Flip",
            description = "Toggle between high-contrast Neo-Brutal Light and Dark palettes in 1 tap!",
            arrowDirection = CoachArrowDirection.UP_RIGHT,
            badge = "THEME",
            anchorId = "coach_library_dark_btn",
            mascotMood = BounzyMood.STAR_GAZER
        ),
        BounzeCoachStep(
            title = "Library Layout, Sort & Scan Options",
            description = "Open Library Options to change Grid/List/Shelf density, sort order, or trigger a full device audio scan!",
            arrowDirection = CoachArrowDirection.UP_RIGHT,
            badge = "OPTIONS",
            anchorId = "coach_library_options_btn",
            mascotMood = BounzyMood.VINYL_CRATE
        ),
        BounzeCoachStep(
            title = "Tap Mini Player to Open Stage",
            description = "Tap the Now Playing bar below for Spinning Vinyl, Dual DJ Decks, Live Syllable-Synced Lyrics & Visualizers!",
            arrowDirection = CoachArrowDirection.DOWN_CENTER,
            badge = "NOW PLAYING",
            anchorId = "coach_mini_player",
            mascotMood = BounzyMood.LISTENING_VIBE
        ),
        BounzeCoachStep(
            title = "Bouncy Dock + Dice Drop!",
            description = "Jump between Library, Equalizer, Search & Studio Hub, or tap the Dice to spin a surprise track anytime.",
            arrowDirection = CoachArrowDirection.DOWN_CENTER,
            badge = "NAVIGATION",
            anchorId = "coach_bottom_dock",
            mascotMood = BounzyMood.RUNNING
        )
    )

    val libraryEmptySteps = listOf(
        BounzeCoachStep(
            title = "Scan Your Device Music",
            description = "Tap Scan to index all local audio tracks, folders, HD covers, and synced LRC files automatically.",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "SCAN",
            anchorId = "coach_library_scan",
            mascotMood = BounzyMood.EXCITED_JUMP
        ),
        BounzeCoachStep(
            title = "Or Import Individual Files",
            description = "Pick any FLAC, MP3, WAV, or M4A audio file directly from device storage.",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "IMPORT",
            anchorId = "coach_library_import",
            mascotMood = BounzyMood.WINK_GUIDE
        )
    )

    val dspSteps = listOf(
        BounzeCoachStep(
            title = "EQ, Effects & Study Focus Tabs",
            description = "Switch between 10-Band EQ, Speed/Karaoke/Spatial FX, and the Studio Focus Timer up top with zero audio clicks.",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "RACK TABS",
            anchorId = "coach_dsp_tabs",
            mascotMood = BounzyMood.SYNTH_KEYTAR
        ),
        BounzeCoachStep(
            title = "Pro EQ Preset Manager",
            description = "Tap this card to browse 30+ headphone-tuned EQ curves or save your own custom presets!",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "PRESETS",
            anchorId = "coach_dsp_presets",
            mascotMood = BounzyMood.DRUMMER_BEAT
        ),
        BounzeCoachStep(
            title = "True 360° Rotary Bass & Treble Knobs",
            description = "Spin your finger circularly anywhere on the knob for razor-accurate Bass & Treble shaping! Double-tap any knob to reset.",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "TONE KNOBS",
            anchorId = "coach_dsp_knobs",
            mascotMood = BounzyMood.DJ_SCRATCH
        ),
        BounzeCoachStep(
            title = "Per-Song EQ Memory Lock",
            description = "Lock your current EQ + Tone curve to this exact song so BOUNZE! recalls it automatically next play!",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "AUTO LOCK",
            anchorId = "coach_dsp_lock_eq",
            mascotMood = BounzyMood.CASSETTE_BOOGIE
        ),
        BounzeCoachStep(
            title = "Hi-Res Audio Signal Chain",
            description = "Inspect live sample rate, bit depth, output route & jump straight into Audio Engine tuning!",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "SIGNAL PATH",
            anchorId = "coach_dsp_signal_chain",
            mascotMood = BounzyMood.RADIO_TUNER
        ),
        BounzeCoachStep(
            title = "Speed, Nightcore & Slowed+Reverb",
            description = "Apply 1-tap Vibe presets or dial custom playback speed, pitch lock, gapless & crossfade transitions!",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "SPEED FX",
            anchorId = "coach_dsp_speed",
            mascotMood = BounzyMood.MOONWALK_SLIDE
        ),
        BounzeCoachStep(
            title = "Studio Karaoke, 8D Pan & Reverb",
            description = "Dial the 3-band pan-steered Karaoke Vocal Remover, Stereo Widener, 8D Auto-Panner & Concert Reverb!",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "KARAOKE + 8D",
            anchorId = "coach_dsp_karaoke",
            mascotMood = BounzyMood.SINGING_KARAOKE
        ),
        BounzeCoachStep(
            title = "Studio Focus Desk Timer",
            description = "Run Pomodoro deep-focus sessions paired with your music & ambient rain/cafe soundscapes!",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "FOCUS TIMER",
            anchorId = "coach_dsp_focus_timer",
            mascotMood = BounzyMood.STAR_GAZER
        ),
        BounzeCoachStep(
            title = "Quick Focus Sprint Presets",
            description = "Pick 15m Sprint, 25m Classic, 50m Deep, or 90m Flow | Bounzy tracks your daily streak!",
            arrowDirection = CoachArrowDirection.DOWN_CENTER,
            badge = "DURATIONS",
            anchorId = "coach_dsp_focus_presets",
            mascotMood = BounzyMood.BUBBLE_CHILL
        )
    )

    val searchSteps = listOf(
        BounzeCoachStep(
            title = "Universal Instant Search",
            description = "Search local files, Official Audio, Official Music Videos, Complete Artist Discographies & Offline Vault from one bar!",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "SEARCH",
            anchorId = "coach_search_bar",
            mascotMood = BounzyMood.SEARCH_DETECTIVE
        ),
        BounzeCoachStep(
            title = "Filter Tabs Stay Locked Cleanly",
            description = "Switch between All, Online Audio, Video, Artists, Albums & Lyrics without jumping layouts.",
            arrowDirection = CoachArrowDirection.UP_LEFT,
            badge = "FILTERS",
            anchorId = "coach_search_filters",
            mascotMood = BounzyMood.WINK_GUIDE
        )
    )

    val exploreSteps = listOf(
        BounzeCoachStep(
            title = "BOUNZE! Replay, Radio & Live TV",
            description = "Explore your real BOUNZE! Replay collector pack, World Radio, Live TV, YouTube Music Hub, Song Detector & Arcade!",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "STUDIO HUB",
            anchorId = "coach_explore_header",
            mascotMood = BounzyMood.CELEBRATE
        ),
        BounzeCoachStep(
            title = "Quick Jump & Instant Search",
            description = "Jump directly to any song, album, artist, lyric, or setting from anywhere in Studio Hub!",
            arrowDirection = CoachArrowDirection.UP_RIGHT,
            badge = "QUICK JUMP",
            anchorId = "coach_explore_quickjump",
            mascotMood = BounzyMood.SEARCH_DETECTIVE
        ),
        BounzeCoachStep(
            title = "All 14 Studio Settings Categories",
            description = "Customize audio engines, gestures, headset buttons, full-face mascot app icons, and app-wide visualizers!",
            arrowDirection = CoachArrowDirection.UP_RIGHT,
            badge = "SETTINGS",
            anchorId = "coach_explore_settings",
            mascotMood = BounzyMood.WINK_GUIDE
        ),
        BounzeCoachStep(
            title = "Cloud Sync & Listening Library Status",
            description = "Tap here to sign in and sync your playlists, liked tracks & lyrics stats seamlessly!",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "ACCOUNT",
            anchorId = "coach_explore_account",
            mascotMood = BounzyMood.STAR_GAZER
        ),
        BounzeCoachStep(
            title = "Creative Export Print Studio",
            description = "Turn your listening into ultra-HD Receipts, Photocards, Obi Strips, Zine Posters & real scannable Barcodes!",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "PRINT LAB",
            anchorId = "coach_explore_creative_banner",
            mascotMood = BounzyMood.PAINTING_STUDIO
        ),
        BounzeCoachStep(
            title = "1-Tap Shortcuts to Every Tool",
            description = "Jump straight into Live TV, World Radio, Video & Stream, Audio Info, Queue, Gestures & Lyrics Sources!",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "SHORTCUTS",
            anchorId = "coach_explore_quickpills",
            mascotMood = BounzyMood.MOONWALK_SLIDE
        )
    )

    val playerSteps = listOf(
        BounzeCoachStep(
            title = "Minimize Player or Go Back",
            description = "Tap or swipe down anywhere on the top bar to collapse smoothly back to the Mini Player!",
            arrowDirection = CoachArrowDirection.UP_LEFT,
            badge = "BACK",
            anchorId = "coach_player_collapse",
            mascotMood = BounzyMood.WAVE_GREETING
        ),
        BounzeCoachStep(
            title = "Quick Tools: Detector, Visualizer, TV Cast & Output",
            description = "Tap this menu for Song Detector Radar, 60fps Neo-Brutal Visualizer, Smart TV Cast, Output Switcher & A-B Loop!",
            arrowDirection = CoachArrowDirection.UP_RIGHT,
            badge = "TOOLS",
            anchorId = "coach_player_tools",
            mascotMood = BounzyMood.CAST_BEAM
        ),
        BounzeCoachStep(
            title = "Switch Official Audio <-> Official Music Video",
            description = "Tap the Video icon to switch smoothly to the Official Music Video with persistent lyrics & PiP support!",
            arrowDirection = CoachArrowDirection.UP_RIGHT,
            badge = "VIDEO",
            anchorId = "coach_player_video_btn",
            mascotMood = BounzyMood.FIRE_FLAME_HYPE
        ),
        BounzeCoachStep(
            title = "20+ Interactive Stage Styles & Visualizers",
            description = "Tap this Stage pill to swap between Spinning Vinyl, Dual DJ Deck, Boombox, Cassette, Retro D3 & Neo-Brutal Visualizers!",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "STAGE",
            anchorId = "coach_player_stage_pill",
            mascotMood = BounzyMood.DJ_SCRATCH
        ),
        BounzeCoachStep(
            title = "Quick Light / Dark Stage Toggle",
            description = "Flip the Now Playing stage between crisp Light and obsidian Dark themes instantaneously!",
            arrowDirection = CoachArrowDirection.UP_RIGHT,
            badge = "THEME",
            anchorId = "coach_player_dark_toggle",
            mascotMood = BounzyMood.STAR_GAZER
        ),
        BounzeCoachStep(
            title = "Audio-Structure Waveform Seekbar",
            description = "Drag along the live audio-structure waveform to scrub right to any drop, chorus, or vocal bridge!",
            arrowDirection = CoachArrowDirection.DOWN_CENTER,
            badge = "SEEKBAR",
            anchorId = "coach_player_seekbar",
            mascotMood = BounzyMood.DANCING_GROOVE
        ),
        BounzeCoachStep(
            title = "Smart Shuffle & Autoplay",
            description = "Shuffle your queue | and when Repeat One is off, BOUNZE! keeps streaming fresh related Official Audio nonstop!",
            arrowDirection = CoachArrowDirection.DOWN_LEFT,
            badge = "SHUFFLE",
            anchorId = "coach_player_shuffle",
            mascotMood = BounzyMood.MOONWALK_SLIDE
        ),
        BounzeCoachStep(
            title = "Mechanical Play / Pause Deck",
            description = "Crisp tactile Neo-Brutal transport synced to your live vinyl spin, waveform, and syllable lyrics!",
            arrowDirection = CoachArrowDirection.DOWN_CENTER,
            badge = "TRANSPORT",
            anchorId = "coach_player_play",
            mascotMood = BounzyMood.DRUMMER_BEAT
        ),
        BounzeCoachStep(
            title = "Repeat Off / Queue / Repeat One",
            description = "Cycle between Endless Autoplay, Loop Queue, or Repeat One for your favorite tracks!",
            arrowDirection = CoachArrowDirection.DOWN_RIGHT,
            badge = "REPEAT",
            anchorId = "coach_player_repeat",
            mascotMood = BounzyMood.CASSETTE_BOOGIE
        ),
        BounzeCoachStep(
            title = "3-Line Live Syllable-Synced Lyrics",
            description = "Tap Lyrics for real-time vocal-synced lines with original script, romanization/Baybayin & English translation!",
            arrowDirection = CoachArrowDirection.DOWN_CENTER,
            badge = "LYRICS",
            anchorId = "coach_player_dock_lyrics",
            mascotMood = BounzyMood.SINGING_KARAOKE
        ),
        BounzeCoachStep(
            title = "Up Next Queue, Live FX & Track Info",
            description = "Use the bottom dock to jump directly into Up Next Queue, quick DSP Effects, or full Track Credits & Metadata!",
            arrowDirection = CoachArrowDirection.DOWN_RIGHT,
            badge = "DOCK",
            anchorId = "coach_player_dock_queue",
            mascotMood = BounzyMood.VINYL_CRATE
        )
    )

    val playerVideoSteps = listOf(
        BounzeCoachStep(
            title = "Floating Picture-in-Picture Video",
            description = "Tap PiP to keep watching Official Music Videos in a floating window while browsing other apps!",
            arrowDirection = CoachArrowDirection.UP_RIGHT,
            badge = "VIDEO PIP",
            anchorId = "coach_video_pip",
            mascotMood = BounzyMood.SHADES_COOL
        )
    )

    val queueSteps = listOf(
        BounzeCoachStep(
            title = "Live Queue & Instant Playlist Export",
            description = "Reorder tracks, filter your Up Next list, shuffle on the fly, or save the entire queue as a custom playlist!",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "UP NEXT",
            anchorId = "coach_queue_header",
            mascotMood = BounzyMood.CASSETTE_BOOGIE
        ),
        BounzeCoachStep(
            title = "Shuffle, Dedupe & Save Queue",
            description = "1-tap Shuffle, remove duplicate songs automatically, or export your queue straight into a saved playlist!",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "QUEUE TOOLS",
            anchorId = "coach_queue_actions",
            mascotMood = BounzyMood.VINYL_CRATE
        )
    )

    val songDetectorSteps = listOf(
        BounzeCoachStep(
            title = "Acoustic Song Detector Radar",
            description = "Tap the radar to identify songs from your mic, live Radio, or Live TV | matched songs save straight into your Replay!",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "SONG RADAR",
            anchorId = "coach_radar_header",
            mascotMood = BounzyMood.RADIO_TUNER
        ),
        BounzeCoachStep(
            title = "Live Bounzy Signal Buddy",
            description = "Tap Bounzy anytime to cycle 38 cartoon animations while listening for tracks!",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "BOUNZY",
            anchorId = "coach_radar_mascot",
            mascotMood = BounzyMood.FIRE_FLAME_HYPE
        )
    )

    fun exploreSubSteps(destId: String, destTitle: String): List<BounzeCoachStep> {
        val desc = when (destId.uppercase(java.util.Locale.US)) {
            "RADIO" -> "Stream global FM & indie stations with live 3-line lyrics, Song Detector, and country filter!"
            "LIVE_TV" -> "Watch live worldwide music & broadcast channels with full-screen and PiP support."
            "YOUTUBE_MUSIC" -> "Browse official music videos, high-res audio streams, trending charts & complete artist catalogs."
            "ANALYTICS" -> "Inspect your real listening stats and launch your Spotify-Wrapped-grade BOUNZE! Replay story."
            "THEMES", "WIDGETS" -> "Customize Neo-Brutal themes, dark palettes, fonts, full-face mascot icons, and all 36 approved home-screen widgets."
            "ARCADE" -> "Play beat-reactive mini games synced to your own music library and level up Bounzy!"
            else -> "Tap MENU anytime on the left to jump back to Studio Hub, or explore live tools right here."
        }
        val extraSteps = when (destId.uppercase(java.util.Locale.US)) {
            "YOUTUBE_MUSIC" -> listOf(
                BounzeCoachStep(
                    title = "Home, Albums, Artists & Playlists",
                    description = "Browse Featured Albums, Artist Discographies, Curated Playlists, Charts, Official Videos & Your Synced YT Library!",
                    arrowDirection = CoachArrowDirection.UP_CENTER,
                    badge = "YT MUSIC HUB",
                    anchorId = "coach_yt_vault_actions",
                    mascotMood = BounzyMood.UPBEAT_PARTY_JUMP
                ),
                BounzeCoachStep(
                    title = "Offline Vault & Stream Controls",
                    description = "Tap the pin icon to open your Offline Vault for saved tracks and videos anytime without internet!",
                    arrowDirection = CoachArrowDirection.UP_RIGHT,
                    badge = "OFFLINE VAULT",
                    anchorId = "coach_yt_vault",
                    mascotMood = BounzyMood.CASSETTE_BOOGIE
                )
            )
            "RADIO" -> listOf(
                BounzeCoachStep(
                    title = "Worldwide Stations + Live Synced Lyrics",
                    description = "Filter by country or genre, tap Load More Stations anytime, identify songs with Song Radar, and view synced Radio lyrics right in Now Playing!",
                    arrowDirection = CoachArrowDirection.UP_CENTER,
                    badge = "WORLD RADIO",
                    anchorId = "coach_explore_sub_badge",
                    mascotMood = BounzyMood.RADIO_TUNER
                )
            )
            "ANALYTICS" -> listOf(
                BounzeCoachStep(
                    title = "Auto-Scheduled BOUNZE! Replay",
                    description = "Weekly, Monthly, Quarterly & Yearly Replays pop up automatically on their release dates | each with its own Neo-Brutal theme!",
                    arrowDirection = CoachArrowDirection.UP_CENTER,
                    badge = "REPLAY",
                    anchorId = "coach_explore_sub_badge",
                    mascotMood = BounzyMood.CROWN_CHAMPION
                )
            )
            "THEMES", "WIDGETS" -> listOf(
                BounzeCoachStep(
                    title = "Theme, Icon & 36-Widget Studio",
                    description = "Switch between Built-in Themes, Custom Palette Builder, Fonts, Full-Face Mascot App Icons & 36 Approved Interactive Widgets!",
                    arrowDirection = CoachArrowDirection.UP_CENTER,
                    badge = "STUDIO TABS",
                    anchorId = "coach_theme_sections",
                    mascotMood = BounzyMood.STAR_GAZER
                )
            )
            else -> emptyList()
        }
        return listOf(
            BounzeCoachStep(
                title = destTitle,
                description = desc,
                arrowDirection = CoachArrowDirection.UP_RIGHT,
                badge = destTitle.uppercase(java.util.Locale.US),
                anchorId = "coach_explore_sub_badge",
                mascotMood = BounzyMood.CELEBRATE
            )
        ) + extraSteps
    }

    val creativeStudioSteps = listOf(
        BounzeCoachStep(
            title = "Track, Artist & Album Picker",
            description = "Choose any Track, Artist, or Album up top to scope all 8 print templates cleanly.",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "CREATIVE LAB",
            anchorId = "coach_creative_header",
            mascotMood = BounzyMood.PAINTING_STUDIO
        ),
        BounzeCoachStep(
            title = "8 Brutalist Print Templates",
            description = "Switch between Receipt, Vinyl Obi, Poster, Polaroid, Stickers, Riso Lab, Side A/B & CD Case.",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "TEMPLATES",
            anchorId = "coach_creative_templates",
            mascotMood = BounzyMood.SYNTH_KEYTAR
        )
    )

    val settingsSteps = listOf(
        BounzeCoachStep(
            title = "Live Studio Controls & App Visualizers",
            description = "Every toggle here runs live | try App-Wide Visualizers, Full-Face Mascot Icons, DSP Headroom, Shake-to-Shuffle & Gesture Controls!",
            arrowDirection = CoachArrowDirection.UP_CENTER,
            badge = "SETTINGS",
            anchorId = "coach_settings_header",
            mascotMood = BounzyMood.WINK_GUIDE
        )
    )
}

/**
 * Poweramp-style Real Target-Anchored Coach Mark Overlay
 * Automatically locates the real button/control on screen via [BounzeCoachAnchorRegistry],
 * draws a glowing Neo-Brutalist spotlight frame around the real button, places the tooltip card
 * where it never covers the button, and draws an exact curved hand-drawn arrow straight to it
 */
@Composable
fun BounzeCoachMarkOverlay(
    screenId: String,
    steps: List<BounzeCoachStep>,
    enabled: Boolean = true,
    replayNonce: Int = 0,
    modifier: Modifier = Modifier
) {
    if (!enabled || steps.isEmpty()) return
    val context = LocalContext.current
    val view = LocalView.current
    val tokens = LocalOrngTokens.current
    val density = LocalDensity.current

    val effectiveNonce = replayNonce + BounzeCoachMarkStore.globalResetCounter.intValue
    // Strictly show guide arrows only on first visit | never re-show on subsequent app startups
    if (effectiveNonce == 0 && BounzeCoachMarkStore.hasSeen(context, screenId)) return

    var dismissedKeys by remember(screenId, effectiveNonce) { mutableStateOf(emptySet<String>()) }
    var screenDoneLocally by remember(screenId, effectiveNonce) { mutableStateOf(false) }
    var settled by remember(screenId, effectiveNonce) { mutableStateOf(false) }
    var overlayWindowOrigin by remember { mutableStateOf(Offset.Zero) }
    var measuredCardH by remember { mutableFloatStateOf(with(density) { 196.dp.toPx() }) }

    if (screenDoneLocally) return

    LaunchedEffect(screenId, effectiveNonce) {
        settled = false
        delay(280L) // Let screen/modal slide-in transitions finish so coordinates are pixel-locked!
        settled = true
    }

    if (!settled) return

    // Measure actual visible viewport FIRST so un-scrolled off-screen controls (like Bass/Treble knobs
    // below the fold!) never trigger early | they appear automatically only once scrolled cleanly into view
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    overlayWindowOrigin = coords.positionInWindow()
                }
            }
    ) {
        val rootW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val rootH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val safeTopPx = with(density) { 46.dp.toPx() }
        val safeBottomPx = with(density) { 36.dp.toPx() }
        // Account for floating capsule dock + mini-player occlusion so hidden bottom targets never fire early
        val safeViewportBottomPx = rootH - with(density) { 156.dp.toPx() }
        val gapPx = with(density) { 64.dp.toPx() }

        val visibleUnseenSteps = steps.filter { s ->
            val stepKey = "${screenId}__${s.anchorId ?: s.title}"
            val alreadySeen = stepKey in dismissedKeys ||
                (effectiveNonce == 0 && (BounzeCoachMarkStore.hasSeen(context, stepKey) || BounzeCoachMarkStore.hasSeen(context, screenId)))
            if (alreadySeen) return@filter false
            val aid = s.anchorId ?: return@filter true
            val bounds = BounzeCoachAnchorRegistry.getBounds(aid) ?: return@filter false
            val r = bounds.rect
            if (r.width <= 4f || r.height <= 4f) return@filter false
            val localTop = r.top - overlayWindowOrigin.y
            val localBottom = r.bottom - overlayWindowOrigin.y
            val localLeft = r.left - overlayWindowOrigin.x
            val localRight = r.right - overlayWindowOrigin.x
            // Compare visible region against UNCLIPPED target dimensions so a 6px scrolled-out peek NEVER passes!
            val visTop = maxOf(localTop, safeTopPx * 0.5f)
            val visBottom = minOf(localBottom, safeViewportBottomPx)
            val visLeft = maxOf(localLeft, 8f)
            val visRight = minOf(localRight, rootW - 8f)
            val visibleHFrac = ((visBottom - visTop).coerceAtLeast(0f) / bounds.unclippedH.coerceAtLeast(1f)).coerceIn(0f, 1f)
            val visibleWFrac = ((visRight - visLeft).coerceAtLeast(0f) / bounds.unclippedW.coerceAtLeast(1f)).coerceIn(0f, 1f)
            visibleHFrac >= 0.85f && visibleWFrac >= 0.80f
        }
        if (visibleUnseenSteps.isEmpty()) return@BoxWithConstraints

        val step = visibleUnseenSteps.first()
        val isLast = visibleUnseenSteps.size <= 1
        val stepIndex = 0
        val activeSteps = visibleUnseenSteps
        val rawWindowAnchor = BounzeCoachAnchorRegistry.get(step.anchorId)

        fun advanceCurrentStep() {
            val stepKey = "${screenId}__${step.anchorId ?: step.title}"
            BounzeCoachMarkStore.markSeen(context, stepKey)
            val nextDismissed = dismissedKeys + stepKey
            dismissedKeys = nextDismissed
            // Only mark the whole screen complete once ALL steps (including below-the-fold scrolled controls!) are seen
            val allScreenStepsSeen = steps.all { st ->
                val k = "${screenId}__${st.anchorId ?: st.title}"
                k in nextDismissed || BounzeCoachMarkStore.hasSeen(context, k)
            }
            if (allScreenStepsSeen) {
                BounzeCoachMarkStore.markScreenCompleted(context, screenId, steps)
                screenDoneLocally = true
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xBC090B12))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    advanceCurrentStep()
                }
        ) {
        // Convert window-space anchor rect into this overlay's exact local canvas space
        val anchorRect = rawWindowAnchor?.let { r ->
            val local = Rect(
                left = r.left - overlayWindowOrigin.x,
                top = r.top - overlayWindowOrigin.y,
                right = r.right - overlayWindowOrigin.x,
                bottom = r.bottom - overlayWindowOrigin.y
            )
            if (local.bottom > 8f && local.top < rootH - 8f && local.right > 8f && local.left < rootW - 8f) {
                local
            } else null
        }

        val spaceBelow = if (anchorRect != null) rootH - anchorRect.bottom - safeBottomPx else rootH * 0.5f
        val spaceAbove = if (anchorRect != null) anchorRect.top - safeTopPx else rootH * 0.5f
        val placeCardBelow = if (anchorRect != null) {
            spaceBelow >= spaceAbove
        } else {
            step.arrowDirection in setOf(CoachArrowDirection.UP_LEFT, CoachArrowDirection.UP_RIGHT, CoachArrowDirection.UP_CENTER)
        }

        val cardH = measuredCardH.coerceIn(with(density) { 130.dp.toPx() }, rootH * 0.55f)
        val cardTopPx = if (anchorRect != null) {
            if (placeCardBelow) {
                (anchorRect.bottom + gapPx).coerceIn(
                    (anchorRect.bottom + with(density) { 28.dp.toPx() }).coerceAtMost(rootH - cardH - safeBottomPx),
                    (rootH - cardH - safeBottomPx).coerceAtLeast(safeTopPx)
                )
            } else {
                (anchorRect.top - gapPx - cardH).coerceIn(
                    safeTopPx,
                    (anchorRect.top - cardH - with(density) { 28.dp.toPx() }).coerceAtLeast(safeTopPx)
                )
            }
        } else {
            ((rootH - cardH) * 0.5f).coerceIn(safeTopPx, (rootH - cardH - safeBottomPx).coerceAtLeast(safeTopPx))
        }

        // Draw Spotlight Ring around the exact real UI target + Exact Hand-Drawn Curved Bezier Arrow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val lime = Color(0xFFCCFF00)
            val pink = Color(0xFFFF9DE2)
            val stroke = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

            if (anchorRect != null) {
                val pad = 6.dp.toPx()
                val spotTopLeft = Offset(
                    (anchorRect.left - pad).coerceIn(3f, size.width - 12f),
                    (anchorRect.top - pad).coerceIn(3f, size.height - 12f)
                )
                val spotSize = Size(
                    (anchorRect.width + pad * 2f).coerceIn(12f, size.width - spotTopLeft.x - 3f),
                    (anchorRect.height + pad * 2f).coerceIn(12f, size.height - spotTopLeft.y - 3f)
                )
                drawRoundRect(
                    color = lime.copy(alpha = 0.18f),
                    topLeft = spotTopLeft,
                    size = spotSize,
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                )
                drawRoundRect(
                    color = lime,
                    topLeft = spotTopLeft,
                    size = spotSize,
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    style = Stroke(width = 3.dp.toPx())
                )

                val cardBottomPx = cardTopPx + cardH
                val cardIsActuallyBelow = cardTopPx >= spotTopLeft.y + spotSize.height - 4f
                val cardIsActuallyAbove = cardBottomPx <= spotTopLeft.y + 4f

                if (cardIsActuallyBelow || cardIsActuallyAbove) {
                    val startPt = Offset(
                        x = (size.width * 0.5f + (anchorRect.center.x - size.width * 0.5f) * 0.45f)
                            .coerceIn(size.width * 0.18f, size.width * 0.82f),
                        y = if (cardIsActuallyBelow) (cardTopPx - 6.dp.toPx()) else (cardBottomPx + 6.dp.toPx())
                    )
                    val endPt = Offset(
                        x = (spotTopLeft.x + spotSize.width * 0.5f).coerceIn(18.dp.toPx(), size.width - 18.dp.toPx()),
                        y = if (cardIsActuallyBelow) (spotTopLeft.y + spotSize.height + 6.dp.toPx()) else (spotTopLeft.y - 6.dp.toPx())
                    )
                    val ctrlX = (startPt.x + endPt.x) * 0.5f + if (endPt.x >= startPt.x) -30.dp.toPx() else 30.dp.toPx()
                    val ctrlY = (startPt.y + endPt.y) * 0.5f
                    val arrowPath = Path().apply {
                        moveTo(startPt.x, startPt.y)
                        quadraticTo(ctrlX, ctrlY, endPt.x, endPt.y)
                    }
                    drawPath(arrowPath, color = lime, style = stroke)

                    val angle = atan2((endPt.y - ctrlY).toDouble(), (endPt.x - ctrlX).toDouble())
                    val headLen = 14.dp.toPx()
                    val spread = Math.toRadians(30.0)
                    val w1 = Offset(
                        endPt.x - (cos(angle - spread) * headLen).toFloat(),
                        endPt.y - (sin(angle - spread) * headLen).toFloat()
                    )
                    val w2 = Offset(
                        endPt.x - (cos(angle + spread) * headLen).toFloat(),
                        endPt.y - (sin(angle + spread) * headLen).toFloat()
                    )
                    drawLine(lime, endPt, w1, strokeWidth = stroke.width, cap = StrokeCap.Round)
                    drawLine(lime, endPt, w2, strokeWidth = stroke.width, cap = StrokeCap.Round)
                    drawCircle(pink, radius = 4.8.dp.toPx(), center = startPt)
                }
            }
        }

        // Tooltip Card Positioned Cleanly Above or Below the Real Target (with live measured height!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, cardTopPx.roundToInt()) }
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .onSizeChanged { sz ->
                        if (sz.height > 40) measuredCardH = sz.height.toFloat()
                    }
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 5.dp, y = 5.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFCCFF00))
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF151824))
                        .border(2.6.dp, Color(0xFFCCFF00), RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Direct Bounzy mascot with white sticker outline (no white box background)
                        Box(
                            modifier = Modifier.size(62.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BounzeMascotCanvas(
                                mood = step.mascotMood,
                                accentColor = Color(0xFFCCFF00),
                                secondaryColor = Color(0xFFFF9DE2),
                                forceLightRim = true,
                                modifier = Modifier.size(58.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFFF9DE2))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${step.badge} · ${stepIndex.coerceIn(0, activeSteps.lastIndex) + 1}/${activeSteps.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.5.sp
                                    ),
                                    color = Color(0xFF111111)
                                )
                            }
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = tokens.displayFont,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color.White
                            )
                        }
                    }

                    Text(
                        text = step.description,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                        color = Color(0xFFE2E8F0)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SKIP",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFF94A3B8),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    // Permanently mark this entire screen tour as completed so it never reappears on future startups
                                    BounzeCoachMarkStore.markScreenCompleted(context, screenId, steps)
                                    val allKeys = steps.map { "${screenId}__${it.anchorId ?: it.title}" }.toSet()
                                    dismissedKeys = dismissedKeys + allKeys
                                    screenDoneLocally = true
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            activeSteps.indices.forEach { idx ->
                                Box(
                                    modifier = Modifier
                                        .size(if (idx == stepIndex.coerceIn(0, activeSteps.lastIndex)) 9.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(if (idx == stepIndex.coerceIn(0, activeSteps.lastIndex)) Color(0xFFCCFF00) else Color(0xFF475569))
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                .bouncyClick {
                                    advanceCurrentStep()
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (isLast) "GOT IT!" else "NEXT",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = Color(0xFF111111)
                                )
                                if (!isLast) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = Color(0xFF111111),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}
