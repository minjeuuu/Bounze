package com.example.orng.ui

import com.example.orng.lyrics.JapaneseKanjiGuard

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioAnalysisBus
import com.example.orng.lyrics.LiveVocalSyncSnapshot
import com.example.orng.lyrics.LrcParser
import com.example.orng.lyrics.LyricDisplayRule
import com.example.orng.lyrics.LyricsMultilingualBrain
import com.example.orng.lyrics.LyricsTranslator
import com.example.orng.lyrics.TrackLanguageContext
import com.example.orng.lyrics.ParsedLyrics
import com.example.orng.lyrics.RadioPositionLockResult
import com.example.orng.lyrics.RadioSongPositionDetector
import com.example.orng.lyrics.TimedLyricLinePlan
import com.example.orng.lyrics.VoiceSyncGranularity
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

enum class AudioLatencyPreset(val id: String, val label: String, val leadMs: Long) {
    RAW("raw", "RAW 0ms", 0L),
    WIRED("wired", "WIRED 0ms", 0L),
    SPEAKER("speaker", "SPEAKER 0ms", 0L),
    BLUETOOTH("bluetooth", "BT -220ms", -220L);

    fun next(): AudioLatencyPreset {
        val all = entries
        return all[(all.indexOf(this) + 1) % all.size]
    }
}

enum class LyricFontScalePreset(val label: String, val multiplier: Float) {
    COMPACT("S", 0.88f),
    NORMAL("M", 1.00f),
    LARGE("L", 1.16f);

    fun next(): LyricFontScalePreset {
        val all = entries
        return all[(all.indexOf(this) + 1) % all.size]
    }
}

data class TriLineLyricItem(
    val index: Int,
    val timestampMs: Long,
    val endTimestampMs: Long,
    val line1Original: String,
    val line2Secondary: String,
    val line3Translation: String,
    val line2Tag: String,
    val line3Tag: String,
    val rule: LyricDisplayRule
) {
    val hasLine2: Boolean get() = line2Secondary.isNotBlank()
    val hasLine3: Boolean get() = line3Translation.isNotBlank()

    fun formatForCopy(): String = buildString {
        append(line1Original)
        if (line2Secondary.isNotBlank()) {
            append('\n')
            append(line2Secondary)
        }
        if (line3Translation.isNotBlank()) {
            append('\n')
            append(line3Translation)
        }
    }
}

data class TriLineParsedBundle(
    val parsed: ParsedLyrics,
    val rule: LyricDisplayRule,
    val detectedSourceCode: String,
    val items: List<TriLineLyricItem>
)

/**
 * Guaranteed 3-Line Lyric Assembler:
 * Decodes atomic `Line2 ||| Line3` strings produced by `LyricsTranslator`, cross-checks against
 * `pronunciationLrc`, generates instant 0 ms offline fallback pronunciation/Baybayin if missing,
 * and computes exact end timestamps for smooth line-by-line & syllable-by-syllable vocal sweeps.
 */
object TriLineLyricsResolver {

    fun buildBundle(
        lrcText: String,
        translationLrc: String = "",
        pronunciationLrc: String = "",
        targetLangCode: String = "en",
        trackDurationMs: Long = 0L,
        trackContext: TrackLanguageContext = TrackLanguageContext()
    ): TriLineParsedBundle {
        val safeDuration = trackDurationMs.coerceAtLeast(0L)
        val parsed = LrcParser.parse(lrcText, translationLrc)
        val pronParsed = if (pronunciationLrc.isNotBlank()) LrcParser.parse(pronunciationLrc) else null
        val songRule = LyricsTranslator.classifyDisplayRule(lrcText, targetLangCode, trackContext)
        val detectedCode = LyricsTranslator.detectSourceLanguageHint(lrcText, trackContext)
        val targetTag = targetLangCode.uppercase(Locale.US)
        val targetIsEnglish = targetLangCode.startsWith("en", ignoreCase = true)

        val items = parsed.lines.mapIndexed { idx, line ->
            val orig = line.text.trim()
            val (rawAtomicL2, rawAtomicL3) = LyricsTranslator.splitDualTranslation(line.translation)
            val atomicL2 = if (rawAtomicL2 == LrcParser.KEEP_ENGLISH_SENTINEL) "" else rawAtomicL2
            val atomicL3 = if (rawAtomicL3 == LrcParser.KEEP_ENGLISH_SENTINEL) "" else rawAtomicL3
            val pronFromCache = resolveMatchingPronunciationLine(pronParsed, idx, line.timestampMs)

            // PER-LINE exact 5-RULE ENGINE:
            // 1. English-only line (when target is English) -> Pure English (never translated, never Baybayin, never steals neighbor lines!)
            // 2. Non-Latin script line -> Original -> Romanized -> Translation
            // 3. Romanized Non-Latin line -> Romanized -> Original Script -> Translation
            // 4. Latin foreign line -> Original -> Translation
            // 5. Filipino/Tagalog line -> Filipino -> Baybayin -> Translation
            val lineHasNonLatin = LyricsTranslator.hasNonLatinScript(orig)
            val lineIsPureEnglish = !lineHasNonLatin &&
                (LyricsMultilingualBrain.isDefinitelyEnglishLine(orig) || LyricsTranslator.isPureEnglishLine(orig))
            // Only apply Baybayin when song is Filipino OR line is clearly non-English & strongly Filipino
            // (prevents short Spanish "Para ti" or Indonesian "Saya cinta kamu" from being misclassified as Tagalog)
            val lineHasFilipinoWords = !lineHasNonLatin && !lineIsPureEnglish && (
                songRule == LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE ||
                    (orig.split(Regex("\\s+")).size >= 4 &&
                        com.example.orng.lyrics.LyricsTranslatorProEngine.isLikelyFilipino(orig))
                )

            val effectiveLineRule: LyricDisplayRule = when {
                lineIsPureEnglish && targetIsEnglish -> LyricDisplayRule.ENGLISH_ONLY
                lineHasFilipinoWords -> LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE
                lineHasNonLatin -> LyricDisplayRule.NON_LATIN_TRILINE
                songRule == LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE -> LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE
                songRule == LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE -> LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE
                else -> {
                    // Check if a multilingual song switches languages mid-song (e.g. Tagalog or Romanized Korean verse inside an English/Spanish track)
                    val lineLang = LyricsTranslator.detectSourceLanguageHint(orig, trackContext)
                    when {
                        lineLang in setOf("tl", "fil", "ceb", "ilo", "hil", "war", "bik", "pam") ->
                            LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE
                        lineLang in setOf("ko", "ja", "zh", "zh-CN", "th", "ru", "uk", "el", "ar", "hi") ->
                            LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE
                        lineLang == "en" && targetIsEnglish -> LyricDisplayRule.ENGLISH_ONLY
                        else -> songRule
                    }
                }
            }

            val line2Label = when (effectiveLineRule) {
                LyricDisplayRule.NON_LATIN_TRILINE -> "PRON"
                LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE -> detectedCode.uppercase(Locale.US).ifBlank { "SCRIPT" }
                LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE -> "BAYBAYIN"
                else -> ""
            }

            val resolvedL2: String
            val resolvedL3: String

            fun cleanCachedLine3(src: String, candidate: String): String {
                val raw = candidate.trim()
                if (raw.isBlank()) return ""
                val polished = if (targetIsEnglish) {
                    com.example.orng.lyrics.LyricsTranslatorProEngine.postProcessTranslation(src, raw)
                } else {
                    raw
                }
                if (targetIsEnglish &&
                    com.example.orng.lyrics.LyricsTranslatorProEngine.looksLikeWeakTranslation(src, polished, targetLangCode)
                ) {
                    return ""
                }
                return polished
            }

            when (effectiveLineRule) {
                LyricDisplayRule.ENGLISH_ONLY -> {
                    resolvedL2 = ""
                    resolvedL3 = if (!targetIsEnglish) {
                        atomicL3.ifBlank { atomicL2 }
                    } else ""
                }

                LyricDisplayRule.LATIN_BILINGUAL -> {
                    resolvedL2 = ""
                    val rawL3 = atomicL3.ifBlank { atomicL2 }
                    resolvedL3 = cleanCachedLine3(orig, rawL3)
                        .takeIf { !it.equals(orig, ignoreCase = true) }.orEmpty()
                }

                LyricDisplayRule.NON_LATIN_TRILINE -> {
                    val pronCandidate = atomicL2
                        .ifBlank { pronFromCache }
                        .ifBlank { LyricsTranslator.offlinePhoneticTransliterate(orig) }
                    resolvedL2 = pronCandidate.takeIf { !it.equals(orig, ignoreCase = true) }.orEmpty()
                    resolvedL3 = cleanCachedLine3(orig, atomicL3)
                }

                LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE -> {
                    val nativeCandidate = atomicL2.ifBlank { pronFromCache }
                    resolvedL2 = nativeCandidate.takeIf { !it.equals(orig, ignoreCase = true) }.orEmpty()
                    resolvedL3 = cleanCachedLine3(orig, atomicL3)
                }

                LyricDisplayRule.FILIPINO_BAYBAYIN_TRILINE -> {
                    val cachedBay = atomicL2.ifBlank { pronFromCache }
                    // Guarantee zero unconverted Latin words (like "at", "dahil", etc.) ever slip through stale caches
                    val hasUnconvertedLatin = cachedBay.any { it in 'a'..'z' || it in 'A'..'Z' }
                    resolvedL2 = if (cachedBay.isBlank() || hasUnconvertedLatin) {
                        LyricsTranslator.toBaybayin(orig)
                    } else {
                        cachedBay
                    }
                    resolvedL3 = cleanCachedLine3(orig, atomicL3)
                }
            }

            val safeStart = line.timestampMs.coerceAtLeast(0L)
            val nextTs = parsed.lines.getOrNull(idx + 1)?.timestampMs?.takeIf { it > safeStart }
                ?: safeDuration.takeIf { it > safeStart }
                ?: (safeStart + 4_500L)

            TriLineLyricItem(
                index = idx,
                timestampMs = safeStart,
                endTimestampMs = nextTs.coerceAtLeast(safeStart + 600L),
                line1Original = orig,
                line2Secondary = resolvedL2,
                line3Translation = resolvedL3,
                line2Tag = line2Label,
                line3Tag = targetTag,
                rule = effectiveLineRule
            )
        }

        return TriLineParsedBundle(
            parsed = parsed,
            rule = songRule,
            detectedSourceCode = detectedCode,
            items = items
        )
    }

    private fun resolveMatchingPronunciationLine(
        pronParsed: ParsedLyrics?,
        idx: Int,
        timestampMs: Long
    ): String {
        if (pronParsed == null || pronParsed.lines.isEmpty()) return ""
        val candidate = if (pronParsed.isSynced && timestampMs > 0L) {
            val exactByIdx = pronParsed.lines.getOrNull(idx)?.takeIf { abs(it.timestampMs - timestampMs) <= 85L }
            val closest = exactByIdx ?: pronParsed.lines.minByOrNull { abs(it.timestampMs - timestampMs) }
            if (closest != null && abs(closest.timestampMs - timestampMs) <= 85L) {
                closest.text.trim()
            } else ""
        } else {
            pronParsed.lines.getOrNull(idx)?.text?.trim().orEmpty()
        }
        return if (candidate == LrcParser.KEEP_ENGLISH_SENTINEL) "" else candidate
    }

    fun resolveActiveIndex(
        bundle: TriLineParsedBundle,
        positionMs: Long,
        offsetMs: Long,
        latencyLeadMs: Long
    ): Int {
        if (!bundle.parsed.isSynced || bundle.items.isEmpty()) return -1
        return LrcParser.activeLineIndex(
            parsed = bundle.parsed,
            positionMs = (positionMs + latencyLeadMs).coerceAtLeast(0L),
            userOffsetMs = offsetMs
        )
    }

    fun computeLineProgress(
        item: TriLineLyricItem,
        effectivePositionMs: Long
    ): Float {
        val span = (item.endTimestampMs - item.timestampMs).coerceAtLeast(500L)
        return ((effectivePositionMs - item.timestampMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }
}

@Composable
private fun TriLineModalTopBar(
    title: String,
    subtitle: String,
    headerBg: Color,
    onClose: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    val safeTop = rememberSafeEdgeTopPadding()
    val isDarkBg = headerBg.luminance() < 0.35f
    val fg = if (isDarkBg) Color.White else Color(0xFF111111)
    val subFg = if (isDarkBg) Color(0xFFCCFF00) else Color(0xFF282433)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBg)
    ) {
        Spacer(modifier = Modifier.fillMaxWidth().height(safeTop))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeoBrutalCircleButton(
                onClick = onClose,
                bgColor = if (isDarkBg) Color(0xFFCCFF00) else Color(0xFF111111),
                size = 42.dp
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = if (isDarkBg) Color(0xFF111111) else Color(0xFFCCFF00),
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = subFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            trailing?.invoke()
        }
        Box(modifier = Modifier.fillMaxWidth().height(2.6.dp).background(Color(0xFF111111)))
    }
}

// 1. voice-synced 3-line karaoke lyrics stage (now playing / player tab)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TriLineKaraokeLyricsStage(
    trackId: String,
    trackTitle: String,
    trackArtist: String,
    lrcText: String,
    translationLrc: String,
    pronunciationLrc: String,
    offsetMs: Long,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    targetLangCode: String = "en",
    showPronunciation: Boolean = true,
    showTranslation: Boolean = true,
    isLoadingLyrics: Boolean = false,
    statusMessage: String = "",
    onSeekMs: (Long) -> Unit,
    onNudgeOffsetMs: (Long) -> Unit,
    onResetOffsetMs: () -> Unit,
    onRequestRetranslate: () -> Unit,
    onRequestRefreshLyrics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    var latencyPreset by remember { mutableStateOf(AudioLatencyPreset.SPEAKER) }
    var fontScalePreset by remember { mutableStateOf(LyricFontScalePreset.NORMAL) }
    var voiceSyncEnabled by remember { mutableStateOf(true) }
    var syncGranularity by remember { mutableStateOf(VoiceSyncGranularity.SYLLABLE) }
    var showSyncDrawer by remember { mutableStateOf(false) }
    var autoScrollLocked by remember { mutableStateOf(true) }
    var userTouchedScrollAtMs by remember { mutableLongStateOf(0L) }
    var copiedFeedbackLine by remember { mutableIntStateOf(-1) }
    var autoDriftCarryMs by remember(trackId, lrcText) { mutableLongStateOf(0L) }

    LaunchedEffect(copiedFeedbackLine) {
        if (copiedFeedbackLine >= 0) {
            delay(1_200L)
            copiedFeedbackLine = -1
        }
    }

    val bundle = remember(lrcText, translationLrc, pronunciationLrc, targetLangCode, durationMs) {
        TriLineLyricsResolver.buildBundle(
            lrcText = lrcText,
            translationLrc = translationLrc,
            pronunciationLrc = pronunciationLrc,
            targetLangCode = targetLangCode,
            trackDurationMs = durationMs
        )
    }

    val healedTranslations = remember(trackId, lrcText, targetLangCode) { mutableStateMapOf<Int, String>() }
    var isHealingMissing by remember(trackId, lrcText, targetLangCode) { mutableStateOf(false) }

    LaunchedEffect(trackId, lrcText, translationLrc, targetLangCode) {
        if (bundle.rule == LyricDisplayRule.ENGLISH_ONLY && targetLangCode.equals("en", ignoreCase = true)) {
            isHealingMissing = false
            return@LaunchedEffect
        }
        val missing = bundle.items.filter { item ->
            item.line1Original.isNotBlank() &&
                item.line3Translation.isBlank() &&
                healedTranslations[item.index].isNullOrBlank() &&
                !(targetLangCode.startsWith("en", ignoreCase = true) &&
                    com.example.orng.lyrics.LyricsMultilingualBrain.isDefinitelyEnglishLine(item.line1Original))
        }
        if (missing.isEmpty()) {
            isHealingMissing = false
            return@LaunchedEffect
        }
        isHealingMissing = true
        val sem = Semaphore(5)
        val srcHint = bundle.detectedSourceCode.takeIf { !it.equals(targetLangCode, ignoreCase = true) } ?: "auto"
        coroutineScope {
            missing.map { item ->
                async(Dispatchers.IO) {
                    sem.withPermit {
                        val query = if (item.rule == LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE && item.line2Secondary.isNotBlank()) {
                            item.line2Secondary
                        } else {
                            item.line1Original
                        }
                        var translated = LyricsTranslator.translateSingleLine(query, srcHint, targetLangCode)
                        if (translated.isBlank() ||
                            (targetLangCode.equals("en", ignoreCase = true) && LyricsTranslator.hasNonLatinScript(translated))
                        ) {
                            translated = LyricsTranslator.translateSingleLine(item.line1Original, "auto", targetLangCode)
                        }
                        if (translated.isNotBlank()) {
                            withContext(Dispatchers.Main.immediate) {
                                healedTranslations[item.index] = translated
                            }
                        }
                    }
                }
            }.awaitAll()
        }
        isHealingMissing = false
    }

    val autoAllowed = false
    val appliedAutoDrift = 0L
    val effectivePosMs = (positionMs + latencyPreset.leadMs + bundle.parsed.embeddedOffsetMs + offsetMs).coerceAtLeast(0L)
    val activeIdx = remember(bundle, positionMs, offsetMs, latencyPreset) {
        TriLineLyricsResolver.resolveActiveIndex(
            bundle = bundle,
            positionMs = positionMs,
            offsetMs = offsetMs,
            latencyLeadMs = latencyPreset.leadMs
        )
    }

    val activeLineEntity = bundle.parsed.lines.getOrNull(activeIdx)
    val activeNextStartMs = bundle.items.getOrNull(activeIdx)?.endTimestampMs ?: (effectivePosMs + 4_000L)
    val baseTrackPosMs = (positionMs + latencyPreset.leadMs + offsetMs + bundle.parsed.embeddedOffsetMs).coerceAtLeast(0L)
    val (activePlan, vocalSnap) = rememberLiveVocalSyncState(
        activeLineIndex = activeIdx,
        activeLine = activeLineEntity,
        nextLineStartMs = activeNextStartMs,
        positionMs = baseTrackPosMs,
        isPlaying = isPlaying,
        voiceSyncEnabled = voiceSyncEnabled,
        parsedLyrics = bundle.parsed,
        allowAutoGlobalOffset = false
    )

    LaunchedEffect(vocalSnap.recommendedGlobalOffsetMs, autoAllowed) {
        autoDriftCarryMs = 0L
    }

    LaunchedEffect(activeIdx, isPlaying, autoScrollLocked) {
        if (autoScrollLocked && activeIdx >= 0 && bundle.items.isNotEmpty()) {
            val now = System.currentTimeMillis()
            if (now - userTouchedScrollAtMs > 2_400L) {
                val targetIndex = (activeIdx - 1).coerceAtLeast(0)
                runCatching { listState.animateScrollToItem(targetIndex) }
            }
        }
    }

    Box(modifier = modifier.padding(end = 4.dp, bottom = 4.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.palette.surface)
                .border(2.4.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
        ) {
            // Top Neo-Brutalist Quick Controls Header (clean icon-only, no redundant 3-line status label)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF14151E))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isLoadingLyrics || isHealingMissing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFFCCFF00)
                        )
                    } else {
                        Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(15.dp))
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFF232635))
                            .border(1.4.dp, Color(0xFF7CD4FF).copy(alpha = 0.55f), RoundedCornerShape(7.dp))
                            .bouncyClick {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                fontScalePreset = fontScalePreset.next()
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(Icons.Rounded.FormatSize, contentDescription = "Font size", tint = Color(0xFF7CD4FF), modifier = Modifier.size(12.dp))
                            Text(
                                text = fontScalePreset.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 8.5.sp
                                ),
                                color = Color.White
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (showSyncDrawer || offsetMs != 0L) Color(0xFF7CD4FF) else Color(0xFF232635))
                            .border(1.4.dp, Color(0xFFCCFF00).copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                            .bouncyClick {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                showSyncDrawer = !showSyncDrawer
                            }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        val sign = if (offsetMs > 0) "+" else ""
                        Text(
                            text = if (offsetMs == 0L) "SYNC" else "${sign}${offsetMs}ms",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.sp
                            ),
                            color = if (showSyncDrawer || offsetMs != 0L) Color(0xFF111111) else Color.White
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFFFFD84D))
                            .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                            .bouncyClick {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onRequestRetranslate()
                            }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Translate, contentDescription = "Retranslate", tint = Color(0xFF111111), modifier = Modifier.size(13.dp))
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFFCCFF00))
                            .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                            .bouncyClick {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onRequestRefreshLyrics()
                            }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reload Lyrics", tint = Color(0xFF111111), modifier = Modifier.size(13.dp))
                    }
                }
            }

            // Live Voice-Sync Formant Meter & SYLLABLE / WORD / LINE Switcher
            if (bundle.items.isNotEmpty() && bundle.parsed.isSynced) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.palette.surface2)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    VocalSyncStatusStrip(
                        voiceSyncEnabled = voiceSyncEnabled,
                        granularity = syncGranularity,
                        snapshot = vocalSnap,
                        onToggleVoiceSync = { voiceSyncEnabled = !voiceSyncEnabled },
                        onCycleGranularity = { syncGranularity = syncGranularity.next() }
                    )
                }
            }

            // Collapsible low-latency Timing & Audio Latency Calibration Drawer
            AnimatedVisibility(
                visible = showSyncDrawer,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.palette.surface2)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TIMING OFFSET: ${if (offsetMs > 0) "+" else ""}${offsetMs}ms",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = tokens.palette.ink
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (autoScrollLocked) Color(0xFFCCFF00) else Color(0xFFFF9DE2))
                                    .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                    .bouncyClick {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        autoScrollLocked = !autoScrollLocked
                                    }
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (autoScrollLocked) "FOLLOW" else "FREE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 8.5.sp
                                    ),
                                    color = Color(0xFF111111)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(Color(0xFFC7B8FF))
                                    .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                    .bouncyClick {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        latencyPreset = latencyPreset.next()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = latencyPreset.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 8.5.sp
                                    ),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        listOf(
                            "-0.5s" to -500L,
                            "-0.1s" to -100L,
                            "RESET" to 0L,
                            "+0.1s" to 100L,
                            "+0.5s" to 500L
                        ).forEach { (lbl, delta) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (delta == 0L) Color(0xFFFFD84D) else Color(0xFFCCFF00))
                                    .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                    .bouncyClick {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        if (delta == 0L) onResetOffsetMs() else onNudgeOffsetMs(delta)
                                    }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.sp
                                    ),
                                    color = Color(0xFF111111),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(tokens.palette.borderColor))

            if (bundle.items.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    NeoBrutalStickerCluster(
                        leftKind = BrutalStickerKind.DANCING_NOTE,
                        centerKind = BrutalStickerKind.CASSETTE,
                        rightKind = BrutalStickerKind.STARBURST
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (isLoadingLyrics) "FETCHING SYNCED LYRICS..." else "NO LYRICS LOADED YET",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = tokens.palette.ink,
                        textAlign = TextAlign.Center
                    )
                    if (statusMessage.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                            color = tokens.palette.inkMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    BrutalMechanicalButton(
                        onClick = onRequestRefreshLyrics,
                        containerColor = Color(0xFFCCFF00),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "SEARCH ONLINE LYRICS",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black
                            ),
                            color = Color(0xFF111111)
                        )
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .brutalElasticOverscroll(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(bundle.items, key = { idx, item -> "tri_${idx}_${item.timestampMs}" }) { idx, item ->
                            val isActive = idx == activeIdx
                            val isPast = activeIdx >= 0 && idx < activeIdx
                            val line3Final = item.line3Translation.ifBlank { healedTranslations[idx].orEmpty() }
                            val resolvedItem = item.copy(line3Translation = line3Final)
                            val lineProgress = if (isActive && bundle.parsed.isSynced) {
                                if (voiceSyncEnabled) vocalSnap.voiceAdjustedProgress
                                else TriLineLyricsResolver.computeLineProgress(resolvedItem, effectivePosMs)
                            } else if (isPast) 1f else 0f

                            TriLineLyricRowCard(
                                item = resolvedItem,
                                isActive = isActive,
                                isPast = isPast,
                                isSynced = bundle.parsed.isSynced,
                                lineProgress = lineProgress,
                                showLine2 = showPronunciation,
                                showLine3 = showTranslation,
                                fontScale = fontScalePreset.multiplier,
                                showCopiedBadge = copiedFeedbackLine == idx,
                                activePlan = if (isActive) activePlan else null,
                                vocalSnapshot = if (isActive) vocalSnap else null,
                                voiceSyncEnabled = voiceSyncEnabled,
                                syncGranularity = syncGranularity,
                                onCopyStanza = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    clipboard.setText(AnnotatedString(resolvedItem.formatForCopy()))
                                    copiedFeedbackLine = idx
                                },
                                onClick = {
                                    userTouchedScrollAtMs = System.currentTimeMillis()
                                    if (bundle.parsed.isSynced) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onSeekMs(item.timestampMs)
                                    }
                                }
                            )
                        }
                    }

                    if (activeIdx >= 0 && !autoScrollLocked) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                                .bouncyClick {
                                    autoScrollLocked = true
                                    userTouchedScrollAtMs = 0L
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.MyLocation, contentDescription = "Follow lyrics", tint = Color(0xFF111111), modifier = Modifier.size(14.dp))
                                Text(
                                    "LIVE LINE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TriLineLyricRowCard(
    item: TriLineLyricItem,
    isActive: Boolean,
    isPast: Boolean,
    isSynced: Boolean,
    lineProgress: Float,
    showLine2: Boolean,
    showLine3: Boolean,
    fontScale: Float = 1.0f,
    showCopiedBadge: Boolean = false,
    activePlan: TimedLyricLinePlan? = null,
    vocalSnapshot: LiveVocalSyncSnapshot? = null,
    voiceSyncEnabled: Boolean = false,
    syncGranularity: VoiceSyncGranularity = VoiceSyncGranularity.SYLLABLE,
    onCopyStanza: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val activeScale by animateFloatAsState(
        targetValue = if (isActive) 1.015f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "triline_scale"
    )
    val cardBg by animateColorAsState(
        targetValue = when {
            isActive -> Color(0xFFCCFF00)
            tokens.palette.isDark -> Color(0xFF191B26)
            else -> Color(0xFFFFFDF6)
        },
        animationSpec = tween(160, easing = FastOutSlowInEasing),
        label = "triline_bg"
    )

    val line1Color = when {
        isActive -> Color(0xFF111111)
        isPast -> tokens.palette.ink.copy(alpha = 0.54f)
        else -> tokens.palette.ink
    }
    val line2Color = when {
        isActive -> Color(0xFF28194A)
        tokens.palette.isDark -> Color(0xFFC7B8FF)
        else -> Color(0xFF5B35C9)
    }
    val line3Color = when {
        isActive -> Color(0xFF1C2333)
        tokens.palette.isDark -> Color(0xFF7CD4FF)
        else -> Color(0xFF1C4E80)
    }
    val shape = RoundedCornerShape(14.dp)
    val scale = fontScale.coerceIn(0.82f, 1.25f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = activeScale; scaleY = activeScale }
            .padding(end = if (isActive) 4.dp else 0.dp, bottom = if (isActive) 4.dp else 0.dp)
            .clickable(onClick = onClick)
    ) {
        if (isActive) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 4.dp, y = 4.dp)
                    .clip(shape)
                    .background(Color(0xFF111111))
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(cardBg)
                .border(
                    width = if (isActive) 2.4.dp else 1.4.dp,
                    color = if (isActive) Color(0xFF111111) else tokens.palette.borderColor.copy(alpha = 0.35f),
                    shape = shape
                )
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isSynced || onCopyStanza != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isSynced) LrcParser.formatTimestamp(item.timestampMs) else String.format(Locale.US, "#%02d", item.index + 1),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.sp
                        ),
                        color = if (isActive) Color(0xFF111111) else tokens.palette.inkMuted.copy(alpha = 0.72f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isActive && isSynced) {
                            Box(
                                modifier = Modifier
                                    .width(64.dp)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x33111111))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(lineProgress.coerceIn(0.05f, 1f))
                                        .fillMaxHeight()
                                        .background(Color(0xFF111111))
                                )
                            }
                        }
                        if (onCopyStanza != null && (isActive || showCopiedBadge)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0xFF111111))
                                    .clickable { onCopyStanza() }
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy line", tint = Color(0xFFCCFF00), modifier = Modifier.size(10.dp))
                                    Text(
                                        text = if (showCopiedBadge) "COPIED" else "COPY",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.monoFont,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 7.5.sp
                                        ),
                                        color = Color(0xFFCCFF00)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // LINE 1 — Voice-Synced Syllable/Word Karaoke (when active) or Crisp Display Text
            if (isActive && voiceSyncEnabled && activePlan != null && vocalSnapshot != null && syncGranularity != VoiceSyncGranularity.LINE) {
                VoiceSyncedSyllableLine(
                    plan = activePlan,
                    fallbackText = item.line1Original.ifBlank { "♪" },
                    snapshot = vocalSnapshot,
                    granularity = syncGranularity,
                    isActiveLine = true,
                    isPassedLine = false,
                    fontSize = (18f * scale).sp,
                    activeColor = Color(0xFF111111),
                    sungColor = Color(0xFF111111),
                    upcomingColor = Color(0xFF111111).copy(alpha = 0.48f),
                    activePillBg = Color(0xFF111111),
                    activePillInk = Color(0xFFCCFF00)
                )
            } else {
                Text(
                    text = item.line1Original.ifBlank { "♪" },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = ((if (isActive) 18f else 15.5f) * scale).sp,
                        lineHeight = ((if (isActive) 23f else 20f) * scale).sp
                    ),
                    color = line1Color
                )
            }

            // LINE 2 — Pronunciation / Restored Native Script / Baybayin
            if (showLine2 && item.hasLine2) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (item.line2Tag.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isActive) Color(0xFF111111) else Color(0xFFC7B8FF).copy(alpha = 0.25f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = item.line2Tag,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 7.5.sp
                                ),
                                color = if (isActive) Color(0xFFCCFF00) else line2Color
                            )
                        }
                    }
                    Text(
                        text = item.line2Secondary,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontStyle = if (item.rule == LyricDisplayRule.NON_LATIN_TRILINE) FontStyle.Italic else FontStyle.Normal,
                            fontSize = ((if (isActive) 14.5f else 13f) * scale).sp,
                            lineHeight = (18f * scale).sp
                        ),
                        color = line2Color,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // LINE 3 — Complete English / Target Translation
            if (showLine3 && item.hasLine3) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isActive) Color(0xFF111111) else Color(0xFF7CD4FF).copy(alpha = 0.22f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = item.line3Tag,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 7.5.sp
                            ),
                            color = if (isActive) Color(0xFF7CD4FF) else line3Color
                        )
                    }
                    Text(
                        text = item.line3Translation,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                            fontSize = ((if (isActive) 14f else 12.5f) * scale).sp,
                            lineHeight = (17f * scale).sp
                        ),
                        color = line3Color,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun RadioAutoPositionStrip(
    lock: RadioPositionLockResult,
    userManuallyAnchored: Boolean,
    onRescanPosition: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val isLocked = lock.isLocked || userManuallyAnchored
    val bg = when {
        userManuallyAnchored -> Color(0xFF7CD4FF)
        lock.isLocked -> Color(0xFFCCFF00)
        else -> Color(0xFF232635)
    }
    val fg = if (isLocked) Color(0xFF111111) else Color(0xFFCCFF00)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!isLocked) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 2.dp,
                    color = Color(0xFFCCFF00)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = if (userManuallyAnchored) "MANUAL SYNC LOCKED · VOICE TRACKING ACTIVE" else lock.statusLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 8.5.sp
                ),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF111111))
                .clickable { onRescanPosition() }
                .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            Text(
                text = "RESCAN",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 8.sp
                ),
                color = Color(0xFFCCFF00)
            )
        }
    }
}

// 2. complete every-line 3-line radio lyrics reader + real-time mid-song detector

@Composable
fun RadioTriLineLyricsCard(
    stationName: String,
    songTitle: String,
    songArtist: String,
    lrcText: String,
    translationLrc: String,
    pronunciationLrc: String = "",
    targetLangCode: String = "en",
    isLoading: Boolean = false,
    onRefreshLyrics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val clipboard = LocalClipboardManager.current
    var showFullModal by remember { mutableStateOf(false) }
    var fontScalePreset by remember { mutableStateOf(LyricFontScalePreset.NORMAL) }
    var voiceSyncEnabled by remember { mutableStateOf(true) }
    var syncGranularity by remember { mutableStateOf(VoiceSyncGranularity.SYLLABLE) }
    var copiedLineIdx by remember { mutableIntStateOf(-1) }

    LaunchedEffect(copiedLineIdx) {
        if (copiedLineIdx >= 0) {
            delay(1_200L)
            copiedLineIdx = -1
        }
    }

    val bundle = remember(lrcText, translationLrc, pronunciationLrc, targetLangCode) {
        TriLineLyricsResolver.buildBundle(
            lrcText = lrcText,
            translationLrc = translationLrc,
            pronunciationLrc = pronunciationLrc,
            targetLangCode = targetLangCode
        )
    }

    val healedRadioMap = remember(songTitle, songArtist, lrcText, targetLangCode) { mutableStateMapOf<Int, String>() }
    var isHealingRadio by remember(songTitle, songArtist, lrcText, targetLangCode) { mutableStateOf(false) }

    LaunchedEffect(songTitle, songArtist, lrcText, translationLrc, targetLangCode) {
        if (bundle.items.isEmpty() || (bundle.rule == LyricDisplayRule.ENGLISH_ONLY && targetLangCode.equals("en", ignoreCase = true))) {
            isHealingRadio = false
            return@LaunchedEffect
        }
        val missing = bundle.items.filter {
            it.line1Original.isNotBlank() &&
                it.line3Translation.isBlank() &&
                !(targetLangCode.startsWith("en", ignoreCase = true) &&
                    com.example.orng.lyrics.LyricsMultilingualBrain.isDefinitelyEnglishLine(it.line1Original))
        }
        if (missing.isEmpty()) {
            isHealingRadio = false
            return@LaunchedEffect
        }
        isHealingRadio = true
        val sem = Semaphore(5)
        val src = bundle.detectedSourceCode.takeIf { !it.equals(targetLangCode, ignoreCase = true) } ?: "auto"
        coroutineScope {
            missing.map { item ->
                async(Dispatchers.IO) {
                    sem.withPermit {
                        val query = if (item.rule == LyricDisplayRule.ROMANIZED_NON_LATIN_TRILINE && item.line2Secondary.isNotBlank()) {
                            item.line2Secondary
                        } else item.line1Original
                        var tr = LyricsTranslator.translateSingleLine(query, src, targetLangCode)
                        if (tr.isBlank() || (targetLangCode.equals("en", ignoreCase = true) && LyricsTranslator.hasNonLatinScript(tr))) {
                            tr = LyricsTranslator.translateSingleLine(item.line1Original, "auto", targetLangCode)
                        }
                        if (tr.isNotBlank()) {
                            withContext(Dispatchers.Main.immediate) {
                                healedRadioMap[item.index] = tr
                            }
                        }
                    }
                }
            }.awaitAll()
        }
        isHealingRadio = false
    }

    // Real-Time Radio Mid-Song Position Detector + LiveRadioLyricsBus reactive clock synchronization
    val busRadioState by com.example.orng.lyrics.LiveRadioLyricsBus.state.collectAsState()
    val radioDetector = remember(songTitle, songArtist, lrcText) { RadioSongPositionDetector() }
    var radioPositionLock by remember(songTitle, songArtist, lrcText) { mutableStateOf(RadioPositionLockResult()) }
    var hasAutoLockedRadio by remember(songTitle, songArtist, lrcText) {
        mutableStateOf(busRadioState.isClockActive || busRadioState.isAudioLocked)
    }
    var userManuallyAnchored by remember(songTitle, songArtist, lrcText) { mutableStateOf(false) }

    var radioSyncAnchorSongMs by remember(songTitle, songArtist, lrcText) {
        mutableLongStateOf(if (busRadioState.isClockActive) busRadioState.anchorSongMs else 0L)
    }
    var radioSyncAnchorWallMs by remember(songTitle, songArtist, lrcText) {
        mutableLongStateOf(if (busRadioState.anchorWallMs > 0L) busRadioState.anchorWallMs else System.currentTimeMillis())
    }
    var radioAutoScrollOn by remember(songTitle, songArtist, lrcText) { mutableStateOf(bundle.parsed.isSynced) }
    var radioDriftOffsetMs by remember(songTitle, songArtist, lrcText) { mutableLongStateOf(0L) }
    var radioClockMs by remember(songTitle, songArtist, lrcText) { mutableLongStateOf(0L) }

    LaunchedEffect(
        busRadioState.anchorSongMs,
        busRadioState.anchorWallMs,
        busRadioState.isAudioLocked,
        busRadioState.isClockActive
    ) {
        if (busRadioState.isClockActive && !userManuallyAnchored) {
            radioSyncAnchorSongMs = busRadioState.anchorSongMs.coerceAtLeast(0L)
            radioSyncAnchorWallMs = busRadioState.anchorWallMs.takeIf { it > 0L } ?: System.currentTimeMillis()
            hasAutoLockedRadio = true
        }
    }

    fun triggerRadioPositionRescan() {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        radioDetector.reset()
        radioPositionLock = RadioPositionLockResult()
        hasAutoLockedRadio = false
        userManuallyAnchored = false
        radioAutoScrollOn = true
    }

    LaunchedEffect(radioAutoScrollOn, bundle, userManuallyAnchored) {
        while (isActive && radioAutoScrollOn) {
            if (bundle.parsed.isSynced && !userManuallyAnchored) {
                val lock = radioDetector.feedAndDetect(
                    parsed = bundle.parsed,
                    telemetry = AudioAnalysisBus.telemetry.value,
                    isPlaying = true
                )
                radioPositionLock = lock
                if (lock.isLocked && lock.estimatedSongMs > 0L) {
                    val nowWall = System.currentTimeMillis()
                    val currentProjected = if (hasAutoLockedRadio) {
                        (radioSyncAnchorSongMs + (nowWall - radioSyncAnchorWallMs)).coerceAtLeast(0L)
                    } else -1L
                    // Continuously apply verified lock updates & smooth drift refinements instead of freezing
                    if (!hasAutoLockedRadio || kotlin.math.abs(lock.estimatedSongMs - currentProjected) >= 180L) {
                        hasAutoLockedRadio = true
                        radioSyncAnchorSongMs = lock.estimatedSongMs
                        radioSyncAnchorWallMs = nowWall
                        val curUrl = com.example.orng.lyrics.LiveRadioLyricsBus.state.value.streamUrl
                        if (curUrl.isNotBlank()) {
                            com.example.orng.lyrics.LiveRadioLyricsBus.updateClock(
                                streamUrl = curUrl,
                                anchorSongMs = lock.estimatedSongMs,
                                anchorWallMs = nowWall,
                                isAudioLocked = true
                            )
                        }
                    }
                } else if (hasAutoLockedRadio && !lock.isLocked && lock.confidence < 0.15f) {
                    hasAutoLockedRadio = false
                }
            }
            if (hasAutoLockedRadio || userManuallyAnchored) {
                val elapsed = (System.currentTimeMillis() - radioSyncAnchorWallMs).coerceAtLeast(0L)
                radioClockMs = (radioSyncAnchorSongMs + elapsed + radioDriftOffsetMs).coerceAtLeast(0L)
            }
            delay(25L)
        }
    }

    val activeIdx = remember(bundle, radioClockMs, radioAutoScrollOn, hasAutoLockedRadio, userManuallyAnchored) {
        if (!radioAutoScrollOn || !bundle.parsed.isSynced || (!hasAutoLockedRadio && !userManuallyAnchored)) -1
        else LrcParser.activeLineIndex(bundle.parsed, (radioClockMs - bundle.parsed.embeddedOffsetMs).coerceAtLeast(0L), 0L)
    }

    val activeRadioLine = bundle.parsed.lines.getOrNull(activeIdx)
    val activeRadioEndMs = bundle.items.getOrNull(activeIdx)?.endTimestampMs ?: (radioClockMs + 4_000L)
    val (radioPlan, radioVocalSnap) = rememberLiveVocalSyncState(
        activeLineIndex = activeIdx,
        activeLine = activeRadioLine,
        nextLineStartMs = activeRadioEndMs,
        positionMs = radioClockMs,
        isPlaying = radioAutoScrollOn && (hasAutoLockedRadio || userManuallyAnchored),
        voiceSyncEnabled = voiceSyncEnabled
    )

    val inlineListState = rememberLazyListState()
    LaunchedEffect(activeIdx, radioAutoScrollOn) {
        if (radioAutoScrollOn && activeIdx >= 0 && bundle.items.isNotEmpty()) {
            runCatching { inlineListState.animateScrollToItem((activeIdx - 1).coerceAtLeast(0)) }
        }
    }

    Box(modifier = modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.palette.ink)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.palette.surface)
                .border(2.4.dp, tokens.palette.borderColor, RoundedCornerShape(18.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF14151E))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(Icons.Rounded.Radio, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(16.dp))
                    Column {
                        Text(
                            text = "LIVE RADIO LYRICS · ${bundle.items.size} LINES",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp
                            ),
                            color = Color(0xFFCCFF00),
                            maxLines = 1
                        )
                        Text(
                            text = if (songTitle.isNotBlank()) "$songTitle — $songArtist" else stationName,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFF7CD4FF))
                            .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                            .bouncyClick { onRefreshLyrics() }
                            .padding(horizontal = 7.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh radio lyrics", tint = Color(0xFF111111), modifier = Modifier.size(14.dp))
                    }
                    if (bundle.items.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFFCCFF00))
                                .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(7.dp))
                                .bouncyClick { showFullModal = true }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Rounded.Fullscreen, contentDescription = "Expand lyrics", tint = Color(0xFF111111), modifier = Modifier.size(14.dp))
                                Text(
                                    "FULL",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.sp
                                    ),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                    }
                }
            }

            if (isLoading || isHealingRadio) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFD84D))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color(0xFF111111))
                    Text(
                        text = if (isLoading) "MATCHING COMPLETE RADIO SONG LYRICS..." else "COMPLETING 3-LINE TRANSLATIONS FOR EVERY LINE...",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                        color = Color(0xFF111111)
                    )
                }
            }

            if (bundle.items.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "WAITING FOR AIRING SONG LYRICS",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = tokens.palette.ink
                    )
                    Text(
                        text = "As soon as $stationName broadcasts a song title (or you run Song Detector), every line loads here with full 3-line pronunciation & English translation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.palette.inkMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                if (bundle.parsed.isSynced) {
                    RadioAutoPositionStrip(
                        lock = radioPositionLock,
                        userManuallyAnchored = userManuallyAnchored,
                        onRescanPosition = { triggerRadioPositionRescan() }
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(tokens.palette.surface2)
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        VocalSyncStatusStrip(
                            voiceSyncEnabled = voiceSyncEnabled,
                            granularity = syncGranularity,
                            snapshot = radioVocalSnap,
                            onToggleVoiceSync = { voiceSyncEnabled = !voiceSyncEnabled },
                            onCycleGranularity = { syncGranularity = syncGranularity.next() }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.palette.surface2)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (bundle.parsed.isSynced) "TAP ANY LINE TO OVERRIDE SYNC" else "COMPLETE FULL LYRICS (${bundle.items.size} LINES)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.5.sp
                        ),
                        color = tokens.palette.inkMuted,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (bundle.parsed.isSynced) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("-1s" to -1000L, "+1s" to 1000L).forEach { (lbl, d) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFFFFD84D))
                                        .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            radioDriftOffsetMs += d
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(lbl, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp), color = Color(0xFF111111))
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (radioAutoScrollOn) Color(0xFFCCFF00) else Color(0xFFFF9DE2))
                                    .border(1.4.dp, Color(0xFF111111), RoundedCornerShape(6.dp))
                                    .clickable { radioAutoScrollOn = !radioAutoScrollOn }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    if (radioAutoScrollOn) "SYNC ON" else "PAUSED",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                    }
                }

                LazyColumn(
                    state = inlineListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .brutalElasticOverscroll(),
                    contentPadding = PaddingValues(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(bundle.items, key = { idx, item -> "rad_l_${idx}_${item.timestampMs}" }) { idx, item ->
                        val finalL3 = item.line3Translation.ifBlank { healedRadioMap[idx].orEmpty() }
                        val resolvedItem = item.copy(line3Translation = finalL3)
                        val isActive = idx == activeIdx
                        val prog = if (isActive) {
                            if (voiceSyncEnabled) radioVocalSnap.voiceAdjustedProgress
                            else TriLineLyricsResolver.computeLineProgress(resolvedItem, radioClockMs)
                        } else if (activeIdx > idx) 1f else 0f
                        TriLineLyricRowCard(
                            item = resolvedItem,
                            isActive = isActive,
                            isPast = activeIdx >= 0 && idx < activeIdx,
                            isSynced = bundle.parsed.isSynced,
                            lineProgress = prog,
                            showLine2 = true,
                            showLine3 = true,
                            fontScale = fontScalePreset.multiplier,
                            showCopiedBadge = copiedLineIdx == idx,
                            activePlan = if (isActive) radioPlan else null,
                            vocalSnapshot = if (isActive) radioVocalSnap else null,
                            voiceSyncEnabled = voiceSyncEnabled,
                            syncGranularity = syncGranularity,
                            onCopyStanza = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                clipboard.setText(AnnotatedString(resolvedItem.formatForCopy()))
                                copiedLineIdx = idx
                            },
                            onClick = {
                                if (bundle.parsed.isSynced) {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    userManuallyAnchored = true
                                    radioSyncAnchorSongMs = item.timestampMs
                                    radioSyncAnchorWallMs = System.currentTimeMillis()
                                    radioAutoScrollOn = true
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showFullModal) {
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val modalListState = rememberLazyListState()
        LaunchedEffect(activeIdx, radioAutoScrollOn) {
            if (radioAutoScrollOn && activeIdx >= 0 && bundle.items.isNotEmpty()) {
                runCatching { modalListState.animateScrollToItem((activeIdx - 1).coerceAtLeast(0)) }
            }
        }
        BounzeFullBleedDialog(onDismissRequest = { showFullModal = false }, lightStatusBarIcons = true) {
            BackHandler { showFullModal = false }
            OrngBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    TriLineModalTopBar(
                        title = songTitle.ifBlank { stationName }.uppercase(Locale.US),
                        subtitle = "$songArtist · ${bundle.items.size} COMPLETE LINES",
                        headerBg = Color(0xFFCCFF00),
                        onClose = { showFullModal = false },
                        trailing = {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF111111))
                                    .bouncyClick {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        fontScalePreset = fontScalePreset.next()
                                    }
                                    .padding(horizontal = 9.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "TEXT ${fontScalePreset.label}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.5.sp
                                    ),
                                    color = Color(0xFFCCFF00)
                                )
                            }
                        }
                    )

                    if (bundle.parsed.isSynced) {
                        RadioAutoPositionStrip(
                            lock = radioPositionLock,
                            userManuallyAnchored = userManuallyAnchored,
                            onRescanPosition = { triggerRadioPositionRescan() }
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF14151E))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            VocalSyncStatusStrip(
                                voiceSyncEnabled = voiceSyncEnabled,
                                granularity = syncGranularity,
                                snapshot = radioVocalSnap,
                                onToggleVoiceSync = { voiceSyncEnabled = !voiceSyncEnabled },
                                onCycleGranularity = { syncGranularity = syncGranularity.next() }
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF14151E))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("-1s" to -1000L, "-0.25s" to -250L, "+0.25s" to 250L, "+1s" to 1000L).forEach { (lbl, d) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFFFD84D))
                                        .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                        .bouncyClick {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            radioDriftOffsetMs += d
                                        }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(lbl, style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp), color = Color(0xFF111111))
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (radioAutoScrollOn) Color(0xFFCCFF00) else Color(0xFFFF9DE2))
                                    .border(1.6.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                                    .bouncyClick { radioAutoScrollOn = !radioAutoScrollOn }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    if (radioAutoScrollOn) "SYNC ON" else "HOLD",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                                    color = Color(0xFF111111)
                                )
                            }
                        }
                    }

                    LazyColumn(
                        state = modalListState,
                        modifier = Modifier.weight(1f).brutalElasticOverscroll(),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = navBottom + 28.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(bundle.items, key = { idx, item -> "rad_full_${idx}_${item.timestampMs}" }) { idx, item ->
                            val finalL3 = item.line3Translation.ifBlank { healedRadioMap[idx].orEmpty() }
                            val resolvedItem = item.copy(line3Translation = finalL3)
                            val isActive = idx == activeIdx
                            val prog = if (isActive) {
                                if (voiceSyncEnabled) radioVocalSnap.voiceAdjustedProgress
                                else TriLineLyricsResolver.computeLineProgress(resolvedItem, radioClockMs)
                            } else if (activeIdx > idx) 1f else 0f
                            TriLineLyricRowCard(
                                item = resolvedItem,
                                isActive = isActive,
                                isPast = activeIdx >= 0 && idx < activeIdx,
                                isSynced = bundle.parsed.isSynced,
                                lineProgress = prog,
                                showLine2 = true,
                                showLine3 = true,
                                fontScale = fontScalePreset.multiplier,
                                showCopiedBadge = copiedLineIdx == idx,
                                activePlan = if (isActive) radioPlan else null,
                                vocalSnapshot = if (isActive) radioVocalSnap else null,
                                voiceSyncEnabled = voiceSyncEnabled,
                                syncGranularity = syncGranularity,
                                onCopyStanza = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    clipboard.setText(AnnotatedString(resolvedItem.formatForCopy()))
                                    copiedLineIdx = idx
                                },
                                onClick = {
                                    if (bundle.parsed.isSynced) {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        userManuallyAnchored = true
                                        radioSyncAnchorSongMs = item.timestampMs
                                        radioSyncAnchorWallMs = System.currentTimeMillis()
                                        radioAutoScrollOn = true
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
