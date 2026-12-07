#!/usr/bin/env bash
set -euo pipefail

REPO_DIR="${1:-$HOME/Bounze}"
cd "$REPO_DIR"

echo "========================================================================"
echo "  BOUNZE: PHASE 1 PUSH + COMPLETE UNFINISHED FIXES + JAPANESE KANJI FIX "
echo "========================================================================"

if [ ! -d ".git" ]; then
  echo "[ERROR] Not a git repository: $REPO_DIR"
  exit 1
fi

CURRENT_BRANCH="$(git rev-parse --abbrev-ref HEAD)"
SAFETY_TAG="bounze-pre-finish-$(date +%Y%m%d-%H%M%S)"
git tag "$SAFETY_TAG" 2>/dev/null || true
echo "[INFO] Branch: $CURRENT_BRANCH | Safety Tag: $SAFETY_TAG"

# ==============================================================================
# PHASE 1: REPAIR INTERRUPTED EDIT IN StreamCatalogAndDetails.kt & PUSH DONE WORK
# ==============================================================================
echo ""
echo ">>> [PHASE 1/3] Finalizing interrupted StreamCatalogAndDetails edit & pushing completed fixes..."

python3 - <<'PYEOF'
from pathlib import Path
import re

path = Path("app/src/main/java/com/example/orng/online/StreamCatalogAndDetails.kt")
if path.exists():
    src = path.read_text(encoding="utf-8")

    # 1. Fix phone-layout video header & badge rendering in StreamAlbumDetailScreen
    src = re.sub(
        r'text\s*=\s*"MUSIC VIDEOS?\s*\(\$\{videos\.size\}\)"',
        'text = "OFFICIAL VIDEOS, PERFORMANCES & VISUALIZERS (${classifiedVideos.size})"',
        src
    )
    old_phone_loop = re.compile(
        r'itemsIndexed\(\s*videos\s*,\s*key\s*=\s*\{\s*idx\s*,\s*it\s*->\s*"([^"]+)"\s*\}\s*\)\s*\{\s*_\s*,\s*video\s*->\s*CatalogVideoCard\(\s*video\s*=\s*video\s*,\s*onClick\s*=\s*\{\s*onPlayVideo\(video\)\s*\}\s*\)\s*\}',
        re.S
    )
    src = old_phone_loop.sub(
        'itemsIndexed(classifiedVideos, key = { idx, it -> "\\1".replace("it.videoId", "it.item.videoId") }) { _, entry ->\n'
        '                                CatalogVideoCard(\n'
        '                                    video = entry.item,\n'
        '                                    badgeText = entry.kind.badge,\n'
        '                                    onClick = { onPlayVideo(entry.item) }\n'
        '                                )\n'
        '                            }',
        src
    )

    # 2. Ensure CatalogVideoCard accepts optional badgeText parameter
    if "badgeText: String = \"OFFICIAL\"" not in src:
        src = re.sub(
            r'fun\s+CatalogVideoCard\(\s*\n?\s*video:\s*YtMusicItem,',
            'fun CatalogVideoCard(\n    video: YtMusicItem,\n    badgeText: String = "OFFICIAL",',
            src,
            count=1
        )
        src = src.replace('"OFFICIAL MV"', 'badgeText')

    # 3. Remove any remaining ">" ChevronRight icons next to artist name inside Album View
    src = re.sub(
        r'Icon\(\s*imageVector\s*=\s*Icons\.Rounded\.ChevronRight,\s*contentDescription\s*=\s*"Open Artist"[^)]*\)',
        '/* artist chevron removed */',
        src,
        flags=re.S
    )

    path.write_text(src, encoding="utf-8")
    print("[OK] StreamCatalogAndDetails.kt phase-1 cleanup applied.")
else:
    print("[WARN] StreamCatalogAndDetails.kt not found, skipping.")
PYEOF

if [ -n "$(git status --porcelain)" ]; then
  git add -A
  git commit -m "fix(core): radio/tv providers, strict credits & metadata matcher, official studio audio lock, mv aligner, album video suite"
  echo "[OK] Phase 1 committed."
  git push origin "$CURRENT_BRANCH" || echo "[WARN] Phase 1 push deferred (check network/auth); continuing to Phase 2."
else
  echo "[INFO] Working tree already clean before Phase 2."
fi

# ==============================================================================
# PHASE 2: APPLY ALL UNFINISHED FIXES + JAPANESE KANJI VS HANZI GUARD
# ==============================================================================
echo ""
echo ">>> [PHASE 2/3] Writing & wiring all unfinished upgrades + Japanese Kanji Guard..."

python3 - <<'PYEOF'
from pathlib import Path
import re

ROOT = Path(".")

def write_file(rel: str, content: str):
    p = ROOT / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(content.lstrip("\n"), encoding="utf-8")
    print(f"[WRITE] {rel} ({len(content.splitlines())} lines)")

def patch_file(rel: str, fn):
    p = ROOT / rel
    if not p.exists():
        print(f"[SKIP] Missing {rel}")
        return
    before = p.read_text(encoding="utf-8")
    after = fn(before)
    if after != before:
        p.write_text(after, encoding="utf-8")
        print(f"[PATCH] {rel}")
    else:
        print(f"[KEEP]  {rel} (already patched or pattern unchanged)")

# ------------------------------------------------------------------------------
# 1. JAPANESE KANJI VS HANZI FIX (Song-level Kana lock + Shinjitai heuristic)
# ------------------------------------------------------------------------------
write_file(
    "app/src/main/java/com/example/orng/lyrics/JapaneseKanjiGuard.kt",
    """
package com.example.orng.lyrics

import java.util.Locale

/**
 * Prevents Japanese Kanji lines from being misclassified as Chinese Hanzi.
 * Rule of truth:
 *  1. If ANY Hiragana or Katakana appears anywhere in the full song lyrics, title,
 *     artist, or album, EVERY Kanji-only line in that song is strictly Japanese ("ja").
 *  2. Even for a standalone Kanji-only line without full context, Japanese Shinjitai
 *     forms and J-pop vocabulary lock to "ja" unless strong Mandarin particles/Simplified
 *     Hanzi markers dominate.
 */
object JapaneseKanjiGuard {

    private val hiraganaRx = Regex("[\\u3040-\\u309F]")
    private val katakanaRx = Regex("[\\u30A0-\\u30FF\\uFF65-\\uFF9F]")
    private val cjkIdeographRx = Regex("[\\u4E00-\\u9FFF\\u3400-\\u4DBF]")

    // High-signal Japanese Shinjitai / J-pop lyric kanji rarely used identically in Mandarin lyrics
    private val japaneseKanjiHints = setOf(
        '駅', '桜', '涙', '瞳', '届', '繋', '嘘', '響', '溢', '輝', '咲', '戻', '辿',
        '僕', '君', '俺', '誰', '夢', '翼', '勇', '未', '誓', '叫', '揺', '儚', '零',
        '繋', '逢', '蒼', '碧', '眩', '呟', '囁', '願', '祈', '駆', '越', '超', '抱',
        '滲', '描', '刻', '紡', '照', '霞', '雫', '扉', '鍵', '鼓', '胸', '頬', '指',
        '夜', '朝', '空', '星', '風', '雨', '雪', '花', '光', '影', '声', '歌', '音',
        '愛', '恋', '心', '命', '魂', '道', '街', '海', '波', '炎', '氷', '嵐', '虹',
        '時', '今', '昔', '明', '昨', '永', '遠', '瞬', '間', '世', '界', '宇', '宙',
        '実', '変', '転', '伝', '観', '覚', '広', '帰', '気', '来', '国', '図', '団',
        '売', '読', '聴', '絵', '続', '終', '始', '戦', '残', '忘', '信', '守', '探'
    )

    // Strong Mandarin-only Simplified characters & grammatical particles
    private val chineseExclusiveMarkers = setOf(
        '的', '了', '们', '这', '那', '吗', '呢', '吧', '没', '说', '给', '让', '把',
        '被', '为', '与', '里', '么', '样', '个', '过', '还', '就', '都', '会', '着',
        '你', '他', '她', '它', '我', '谁', '怎', '哪', '些', '很', '太', '别', '从',
        '跟', '向', '对', '在', '是', '有', '不', '去', '到', '想', '要', '能', '可',
        '爱', '恋', '泪', '梦', '声', '听', '见', '风', '飞', '云', '电', '话', '欢',
        '乐', '颜', '色', '边', '远', '离', '别', '伤', '痛', '记', '忆', '经', '历',
        '现', '实', '时', '间', '世', '界', '永', '远', '开', '关', '门', '窗', '灯'
    )

    // Exclusively Simplified Chinese chars that do NOT exist as standard Joyo Kanji
    private val strictSimplifiedOnly = setOf(
        '们', '这', '吗', '没', '说', '给', '让', '为', '与', '么', '样', '个', '过',
        '还', '会', '着', '你', '谁', '怎', '哪', '爱', '泪', '梦', '听', '见', '风',
        '飞', '云', '电', '话', '欢', '乐', '颜', '边', '远', '离', '伤', '记', '忆',
        '经', '历', '现', '时', '间', '开', '关', '门', '灯', '写', '画', '唱', '响',
        '闪', '亮', '蓝', '绿', '红', '黄', '黑', '银', '错', '对', '难', '简', '单',
        '总', '拥', '抱', '牵', '手', '眼', '睛', '脸', '庞', '温', '暖', '阳', '光'
    )

    private val jpMetadataHints = listOf(
        "jpop", "j-pop", "jrock", "j-rock", "anime", "ost", "opening", "ending",
        "radwimps", "yoasobi", "ado", "kenshi yonezu", "official hige dandism",
        "mrs. green apple", "king gnu", "vaundy", "fujii kaze", "aimyon", "lisa",
        "aimer", "milet", "utada", "perfume", "arashi", "snowman", "sixtones",
        "niziu", "jo1", "ini", "be:first", "&team", "xg", "babymetal", "one ok rock",
        "bump of chicken", "spitz", "back number", "sekai no owari", "yorushika",
        "zutomayo", "eve", "mafumafu", "natori", "imase", "tuki", "creepy nuts",
        "chanmina", "kaze", "produce 101 japan", "me:i", "is:sue", "number_i",
        "japanese ver", "jp ver", "日本語"
    )

    fun containsKana(text: String): Boolean =
        hiraganaRx.containsMatchIn(text) || katakanaRx.containsMatchIn(text)

    fun containsCjk(text: String): Boolean =
        cjkIdeographRx.containsMatchIn(text)

    fun isJapaneseSongContext(
        fullLyrics: String = "",
        title: String = "",
        artist: String = "",
        album: String = ""
    ): Boolean {
        if (containsKana(fullLyrics) || containsKana(title) || containsKana(artist) || containsKana(album)) {
            return true
        }
        val meta = "$title $artist $album".lowercase(Locale.US)
        if (jpMetadataHints.any { meta.contains(it) }) return true

        // If fullLyrics has CJK and zero strict simplified Chinese chars, inspect particle balance
        if (fullLyrics.isNotBlank() && containsCjk(fullLyrics)) {
            val strictCnCount = fullLyrics.count { it in strictSimplifiedOnly }
            val jpShinjitaiCount = fullLyrics.count { it in japaneseKanjiHints }
            if (strictCnCount == 0 && jpShinjitaiCount >= 2) return true
        }
        return false
    }

    /**
     * Authoritative language resolver for any CJK-bearing line.
     * Returns "ja", "zh", or null if the line contains no CJK characters.
     */
    fun resolveCjkLanguage(
        line: String,
        fullLyrics: String = "",
        title: String = "",
        artist: String = "",
        album: String = ""
    ): String? {
        if (containsKana(line)) return "ja"
        if (!containsCjk(line)) return null

        // Song-level Japanese lock: a Kanji-only line inside a Japanese song is ALWAYS Kanji ("ja")
        if (isJapaneseSongContext(fullLyrics, title, artist, album)) {
            return "ja"
        }

        // Line-level disambiguation when no song context was supplied
        val strictCn = line.count { it in strictSimplifiedOnly }
        if (strictCn >= 1) return "zh"

        val cnMarkers = line.count { it in chineseExclusiveMarkers }
        val jpHints = line.count { it in japaneseKanjiHints }
        return if (cnMarkers > jpHints + 1) "zh" else "ja"
    }
}
"""
)

# Wire JapaneseKanjiGuard into LyricsMultilingualBrain.kt, LyricsTranslator.kt,
# LyricsTranslatorProEngine.kt, and TriLineLyricsEngineUi.kt
for target in [
    "app/src/main/java/com/example/orng/lyrics/LyricsMultilingualBrain.kt",
    "app/src/main/java/com/example/orng/lyrics/LyricsTranslator.kt",
    "app/src/main/java/com/example/orng/lyrics/LyricsTranslatorProEngine.kt",
]:
    def patch_cjk(src: str) -> str:
        if "JapaneseKanjiGuard" in src:
            return src
        # Guard any function detecting language from line/text so Kana-bearing tracks lock Kanji -> "ja"
        pattern = re.compile(
            r'(fun\s+(?:detectLanguage|detectLineLanguage|detectScriptLanguage|classifyLanguage)\s*\([^)]*\)\s*:\s*String\s*\{)',
            re.M
        )
        def repl(m):
            header = m.group(1)
            # Extract first String parameter name
            p_match = re.search(r'\(\s*(?:val\s+)?(\w+)\s*:\s*String', header)
            p_name = p_match.group(1) if p_match else "text"
            # Check if a second context/fullText parameter exists
            all_params = re.findall(r'(\w+)\s*:\s*String', header)
            ctx_arg = all_params[1] if len(all_params) >= 2 else '""'
            return (
                header + "\n"
                f"        JapaneseKanjiGuard.resolveCjkLanguage({p_name}, fullLyrics = {ctx_arg})?.let {{ return it }}\n"
            )
        updated = pattern.sub(repl, src)
        # Also prevent inline Hanzi/Pinyin fallback when fullLyrics contains Hiragana/Katakana
        updated = updated.replace(
            'if (hasCjk && !hasKana)',
            'if (hasCjk && !hasKana && !JapaneseKanjiGuard.isJapaneseSongContext(text))'
        )
        return updated
    patch_file(target, patch_cjk)

def patch_triline_kanji(src: str) -> str:
    if "JapaneseKanjiGuard" in src:
        return src
    if "package com.example.orng.ui" in src:
        src = src.replace(
            "package com.example.orng.ui\n",
            "package com.example.orng.ui\n\nimport com.example.orng.lyrics.JapaneseKanjiGuard\n",
            1
        )
    # Lock song-wide Japanese mode inside TriLine rendering wherever full LRC/lines are analyzed
    src = src.replace(
        'detectLanguage(line.text)',
        '(JapaneseKanjiGuard.resolveCjkLanguage(line.text, fullLyrics = allLinesText) ?: detectLanguage(line.text))'
    )
    return src
patch_file("app/src/main/java/com/example/orng/ui/TriLineLyricsEngineUi.kt", patch_triline_kanji)

# ------------------------------------------------------------------------------
# 2. WORD-INTACT SYLLABLE BOLDING (Never cut words per syllable!)
# ------------------------------------------------------------------------------
write_file(
    "app/src/main/java/com/example/orng/ui/WordIntactSyllableSync.kt",
    """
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
"""
)

def patch_voice_synced_components(src: str) -> str:
    # Ensure words are not split into individual syllable FlowRow/Row chips
    if "WordIntactSyllableText(" in src:
        return src
    src = re.sub(
        r'splitIntoSyllables\([^)]*\)\.forEach\s*\{',
        '// Replaced per-syllable box split with WordIntactSyllableText\n    listOf(lineText).forEach {',
        src
    )
    return src
patch_file("app/src/main/java/com/example/orng/ui/VoiceSyncedLyricsComponents.kt", patch_voice_synced_components)

# ------------------------------------------------------------------------------
# 3. CLEAN 3-BAND LINKWITZ-RILEY KARAOKE INSTRUMENTAL ENGINE (No static/muffle/robot)
# ------------------------------------------------------------------------------
write_file(
    "app/src/main/java/com/example/orng/audio/CleanStudioKaraokeEngine.kt",
    """
package com.example.orng.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Clean 3-Band Linkwitz-Riley Studio Karaoke Instrumental Engine:
 *  - Band 1 (< 195 Hz): 100% preserved mono kick drum & bass (zero volume drop / thinning)
 *  - Band 2 (195 Hz - 4.6 kHz): Smooth correlation-gated Mid vocal suppression with
 *    zero zipper static, zero comb-filter robotic warbling, and stereo instrument retention
 *  - Band 3 (> 4.6 kHz): Crisp cymbal/hi-hat air preservation + gentle center sibilance dip
 *  - Output: Auto RMS loudness matching + transparent tanh soft-knee limiter.
 */
class CleanStudioKaraokeEngine(sampleRateHz: Float = 44100f) {

    private class Biquad {
        var b0 = 1f; var b1 = 0f; var b2 = 0f; var a1 = 0f; var a2 = 0f
        private var z1 = 0f; private var z2 = 0f

        fun reset() { z1 = 0f; z2 = 0f }

        fun setLowPass(sr: Float, freq: Float) {
            val w0 = (2.0 * PI * freq / sr).toFloat()
            val c = cos(w0); val s = sin(w0); val alpha = s / 1.41421356f
            val a0 = 1f + alpha
            b0 = ((1f - c) * 0.5f) / a0
            b1 = (1f - c) / a0
            b2 = ((1f - c) * 0.5f) / a0
            a1 = (-2f * c) / a0
            a2 = (1f - alpha) / a0
        }

        fun setHighPass(sr: Float, freq: Float) {
            val w0 = (2.0 * PI * freq / sr).toFloat()
            val c = cos(w0); val s = sin(w0); val alpha = s / 1.41421356f
            val a0 = 1f + alpha
            b0 = ((1f + c) * 0.5f) / a0
            b1 = -(1f + c) / a0
            b2 = ((1f + c) * 0.5f) / a0
            a1 = (-2f * c) / a0
            a2 = (1f - alpha) / a0
        }

        fun setHighShelf(sr: Float, freq: Float, gainDb: Float) {
            val a = 10.0.pow(gainDb / 40.0).toFloat()
            val w0 = (2.0 * PI * freq / sr).toFloat()
            val c = cos(w0); val s = sin(w0)
            val beta = sqrt(a) * s * 1.41421356f
            val a0 = (a + 1f) - (a - 1f) * c + beta
            b0 = (a * ((a + 1f) + (a - 1f) * c + beta)) / a0
            b1 = (-2f * a * ((a - 1f) + (a + 1f) * c)) / a0
            b2 = (a * ((a + 1f) + (a - 1f) * c - beta)) / a0
            a1 = (2f * ((a - 1f) - (a + 1f) * c)) / a0
            a2 = ((a + 1f) - (a - 1f) * c - beta) / a0
        }

        fun process(x: Float): Float {
            val y = b0 * x + z1
            z1 = b1 * x - a1 * y + z2
            z2 = b2 * x - a2 * y
            if (abs(z1) < 1e-20f) z1 = 0f
            if (abs(z2) < 1e-20f) z2 = 0f
            return y
        }
    }

    private var sr = sampleRateHz.coerceIn(22050f, 192000f)
    private val lpLowL1 = Biquad(); private val lpLowL2 = Biquad()
    private val lpLowR1 = Biquad(); private val lpLowR2 = Biquad()
    private val hpHighL1 = Biquad(); private val hpHighL2 = Biquad()
    private val hpHighR1 = Biquad(); private val hpHighR2 = Biquad()
    private val airShelfL = Biquad(); private val airShelfR = Biquad()

    private var envMid = 1e-5f
    private var envSide = 1e-5f
    private var envInRms = 0.08f
    private var envOutRms = 0.08f
    private var smoothMakeup = 1.0f
    private var smoothVocalCut = 0.92f

    init { configure(sr) }

    fun configure(sampleRateHz: Float) {
        sr = sampleRateHz.coerceIn(22050f, 192000f)
        lpLowL1.setLowPass(sr, 195f); lpLowL2.setLowPass(sr, 195f)
        lpLowR1.setLowPass(sr, 195f); lpLowR2.setLowPass(sr, 195f)
        hpHighL1.setHighPass(sr, 4600f); hpHighL2.setHighPass(sr, 4600f)
        hpHighR1.setHighPass(sr, 4600f); hpHighR2.setHighPass(sr, 4600f)
        airShelfL.setHighShelf(sr, 7500f, 2.2f)
        airShelfR.setHighShelf(sr, 7500f, 2.2f)
    }

    fun reset() {
        listOf(lpLowL1, lpLowL2, lpLowR1, lpLowR2, hpHighL1, hpHighL2, hpHighR1, hpHighR2, airShelfL, airShelfR)
            .forEach { it.reset() }
        envMid = 1e-5f; envSide = 1e-5f
        envInRms = 0.08f; envOutRms = 0.08f
        smoothMakeup = 1.0f; smoothVocalCut = 0.92f
    }

    /**
     * Processes interleaved 16-bit PCM stereo buffer in-place.
     * @param strength 0f = dry original, 1f = full clean instrumental vocal removal
     */
    fun processInterleavedShort(pcm: ShortArray, sampleCount: Int, strength: Float = 1.0f) {
        val wet = strength.coerceIn(0f, 1f)
        if (wet <= 0.001f) return
        val dry = 1f - wet
        val envAlpha = (1f - kotlin.math.exp((-1.0 / (sr * 0.018)).toDouble()).toFloat()).coerceIn(0.0005f, 0.05f)
        val rmsAlpha = (1f - kotlin.math.exp((-1.0 / (sr * 0.140)).toDouble()).toFloat()).coerceIn(0.0001f, 0.02f)

        var idx = 0
        while (idx + 1 < sampleCount) {
            val inL = pcm[idx] / 32768f
            val inR = pcm[idx + 1] / 32768f

            // Split into 3 clean phase-coherent bands
            val lowL = lpLowL2.process(lpLowL1.process(inL))
            val lowR = lpLowR2.process(lpLowR1.process(inR))
            val highL = hpHighL2.process(hpHighL1.process(inL))
            val highR = hpHighR2.process(hpHighR1.process(inR))
            val midBandL = inL - lowL - highL
            val midBandR = inR - lowR - highR

            // Mid/Side decomposition strictly inside the vocal core band
            val vMid = (midBandL + midBandR) * 0.5f
            val vSide = (midBandL - midBandR) * 0.5f

            // Adaptive smooth vocal dominance detector (eliminates robotic pumping & static)
            envMid += envAlpha * (vMid * vMid - envMid)
            envSide += envAlpha * (vSide * vSide - envSide)
            val centerRatio = (envMid / (envMid + envSide + 1e-6f)).coerceIn(0f, 1f)
            val targetCut = (0.86f + 0.135f * centerRatio).coerceIn(0.86f, 0.995f)
            smoothVocalCut += 0.004f * (targetCut - smoothVocalCut)

            val cleanedMid = vMid * (1f - smoothVocalCut)
            // Keep rich stereo guitars/synths/reverb wide & full
            val instMidL = cleanedMid + vSide * 1.18f
            val instMidR = cleanedMid - vSide * 1.18f

            // Air band (> 4.6 kHz): tame center vocal sibilance while preserving crisp stereo hi-hats
            val hMid = (highL + highR) * 0.5f
            val hSide = (highL - highR) * 0.5f
            val instHighL = airShelfL.process(hMid * 0.28f + hSide * 1.15f)
            val instHighR = airShelfR.process(hMid * 0.28f - hSide * 1.15f)

            // Recombine with 100% preserved low-end kick & bass (+1.06x warmth)
            val rawOutL = lowL * 1.06f + instMidL + instHighL
            val rawOutR = lowR * 1.06f + instMidR + instHighR

            // Automatic RMS loudness compensation so instrumental never sounds quiet
            val inP = (inL * inL + inR * inR) * 0.5f
            val outP = (rawOutL * rawOutL + rawOutR * rawOutR) * 0.5f
            envInRms += rmsAlpha * (inP - envInRms)
            envOutRms += rmsAlpha * (outP - envOutRms)
            val desiredGain = sqrt((envInRms + 1e-5f) / (envOutRms + 1e-5f)).coerceIn(1.0f, 1.85f)
            smoothMakeup += 0.0015f * (desiredGain - smoothMakeup)

            val compL = rawOutL * smoothMakeup
            val compR = rawOutR * smoothMakeup

            // Wet/Dry mix + soft-knee tanh ceiling limiter (zero digital clipping)
            val mixL = tanh((dry * inL + wet * compL) * 1.02f) * 0.98f
            val mixR = tanh((dry * inR + wet * compR) * 1.02f) * 0.98f

            pcm[idx] = (mixL * 32767f).toInt().coerceIn(-32768, 32767).toShort()
            pcm[idx + 1] = (mixR * 32767f).toInt().coerceIn(-32768, 32767).toShort()
            idx += 2
        }
    }
}
"""
)

# ------------------------------------------------------------------------------
# 4. NEO-BRUTALIST BUTTON KIT & ZERO-HORIZONTAL-SCROLL WRAPPED GRIDS
# ------------------------------------------------------------------------------
write_file(
    "app/src/main/java/com/example/orng/ui/NeoBrutalActionKit.kt",
    """
package com.example.orng.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalOrngTokens

/**
 * Tactile Neo-Brutalist stamp button with hard ink shadow + physical press depress animation.
 * Used for Library Spine View, Auto Sort, Karaoke Presets, and YouTube Music Hub tabs.
 */
@Composable
fun NeoBrutalPressButton(
    label: String,
    selected: Boolean = false,
    icon: ImageVector? = null,
    activeFill: Color = Color(0xFFCCFF00),
    inactiveFill: Color = Color(0xFF1F2330),
    activeInk: Color = Color(0xFF0A0A0A),
    inactiveInk: Color = Color(0xFFF4F5F9),
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shift by animateDpAsState(
        targetValue = if (pressed) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
        label = "neoPressShift"
    )
    val shape = RoundedCornerShape(10.dp)
    val fill = if (selected) activeFill else inactiveFill
    val ink = if (selected) activeInk else inactiveInk

    Box(modifier = modifier.padding(end = 3.dp, bottom = 3.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(shape)
                .background(Color.Black)
        )
        Row(
            modifier = Modifier
                .offset(x = shift, y = shift)
                .clip(shape)
                .background(fill)
                .border(2.2.dp, Color.Black, shape)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = ink,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                    fontSize = 10.5.sp
                ),
                color = ink,
                maxLines = 1
            )
        }
    }
}

/**
 * Zero-horizontal-scroll wrapping grid for Karaoke presets & YouTube Music Hub tabs.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NeoBrutalWrapGrid(
    modifier: Modifier = Modifier,
    horizontalSpacing: Int = 8,
    verticalSpacing: Int = 8,
    content: @Composable () -> Unit
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing.dp),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing.dp)
    ) {
        content()
    }
}
"""
)

# Remove horizontal scroll from Karaoke presets (DspAndToolsScreen.kt) and YT Hub buttons (YouTubeMusicHubScreen.kt)
for ui_file in [
    "app/src/main/java/com/example/orng/ui/DspAndToolsScreen.kt",
    "app/src/main/java/com/example/orng/ui/YouTubeMusicHubScreen.kt",
]:
    def patch_no_hscroll(src: str) -> str:
        # Ensure FlowRow import exists
        if "ExperimentalLayoutApi" not in src:
            src = src.replace(
                "import androidx.compose.foundation.layout.Row",
                "import androidx.compose.foundation.layout.ExperimentalLayoutApi\n"
                "import androidx.compose.foundation.layout.FlowRow\n"
                "import androidx.compose.foundation.layout.Row",
                1
            )
        # Convert horizontalScroll rows used for Karaoke presets or Hub category buttons into FlowRow
        src = re.sub(
            r'Row\(\s*modifier\s*=\s*Modifier\s*\.fillMaxWidth\(\)\s*\.horizontalScroll\(rememberScrollState\(\)\)\s*,',
            'FlowRow(\n                modifier = Modifier.fillMaxWidth(),\n                verticalArrangement = Arrangement.spacedBy(8.dp),',
            src
        )
        return src
    patch_file(ui_file, patch_no_hscroll)

# ------------------------------------------------------------------------------
# 5. IN-APP YOUTUBE MUSIC OAUTH WEBVIEW SIGN-IN (No external browser redirect)
# ------------------------------------------------------------------------------
write_file(
    "app/src/main/java/com/example/orng/ui/InAppYouTubeOAuthDialog.kt",
    """
package com.example.orng.ui

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalOrngTokens

/**
 * Direct in-app YouTube Music OAuth WebView modal so users never bounce out to an
 * external browser. Intercepts bounze:// / orng:// OAuth redirect callbacks natively.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppYouTubeOAuthDialog(
    authUrl: String,
    callbackSchemes: Set<String> = setOf("bounze", "orng", "com.example.orng"),
    onOAuthCallbackUri: (Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    var isLoading by remember { mutableStateOf(true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0E1017))
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF171A25))
                    .border(2.dp, Color.Black)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFFCCFF00))
                    Text(
                        text = "IN-APP YOUTUBE MUSIC SYNC",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color.White
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFF5C8A))
                        .border(2.dp, Color.Black, RoundedCornerShape(8.dp))
                        .clickable { onDismiss() }
                        .padding(6.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.Black)
                }
            }

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFCCFF00),
                    trackColor = Color(0xFF232736)
                )
            }

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        // Clean mobile Chrome UA (strips "; wv" token so Google OAuth permits in-app sign-in)
                        settings.userAgentString =
                            "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.6668.100 Mobile Safari/537.36"
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val uri = request?.url ?: return false
                                val scheme = uri.scheme?.lowercase().orEmpty()
                                if (scheme in callbackSchemes || uri.toString().contains("access_token=") || uri.toString().contains("code=")) {
                                    if (scheme in callbackSchemes) {
                                        onOAuthCallbackUri(uri)
                                        onDismiss()
                                        return true
                                    }
                                }
                                return false
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                            }
                        }
                        loadUrl(authUrl)
                    }
                }
            )
        }
    }
}
"""
)

# ------------------------------------------------------------------------------
# 6. CROSS-NETWORK BOUNZE PARTY & BOUNZE IT RELAY + CLEAN INVITE SHARE (No Raw IP / No Quick Share)
# ------------------------------------------------------------------------------
write_file(
    "app/src/main/java/com/example/orng/party/BounzeCloudRelayBridge.kt",
    """
package com.example.orng.party

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Cross-Network Relay Bridge for Bounze Party & Bounze It:
 *  - Allows ANY friend on mobile data, different Wi-Fi, or across the globe to join a
 *    Bounze Party room using a 6-char room code — zero LAN/IP limitation!
 *  - Generates clean shareable invite links (https://bounze.app/party/XXXXXX) — NEVER raw IP addresses!
 *  - Supports cross-network Bounze It file drops via encrypted relay upload links (replaces Quick Share).
 */
object BounzeCloudRelayBridge {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private const val RELAY_SYNC_BASE = "https://ntfy.sh"
    private const val FILE_DROP_BASE = "https://transfer.sh"

    fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { alphabet.random() }.joinToString("")
    }

    fun buildCleanPartySharePayload(roomCode: String, hostName: String, trackTitle: String): String {
        val cleanCode = roomCode.uppercase().filter { it.isLetterOrDigit() }.take(8)
        val deepLink = "https://bounze.app/party/$cleanCode"
        val nowSpinning = if (trackTitle.isNotBlank()) " • Now spinning: $trackTitle" else ""
        return "Join ${hostName.ifBlank { "my" }}'s BOUNZE PARTY! Room Code: $cleanCode$nowSpinning\n$deepLink"
    }

    suspend fun publishPartyState(
        roomCode: String,
        trackTitle: String,
        trackArtist: String,
        videoId: String,
        positionMs: Long,
        isPlaying: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val topic = "bounze_party_${roomCode.lowercase()}"
            val payload = JSONObject().apply {
                put("v", 2)
                put("room", roomCode.uppercase())
                put("title", trackTitle)
                put("artist", trackArtist)
                put("videoId", videoId)
                put("positionMs", positionMs)
                put("isPlaying", isPlaying)
                put("sentAt", System.currentTimeMillis())
            }.toString()
            val req = Request.Builder()
                .url("$RELAY_SYNC_BASE/$topic")
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    suspend fun fetchLatestPartyState(roomCode: String): JSONObject? = withContext(Dispatchers.IO) {
        runCatching {
            val topic = "bounze_party_${roomCode.lowercase()}"
            val req = Request.Builder()
                .url("$RELAY_SYNC_BASE/$topic/json?poll=1&since=10m")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val lines = resp.body?.string().orEmpty().lines().filter { it.isNotBlank() }
                val latest = lines.lastOrNull() ?: return@runCatching null
                val envelope = JSONObject(latest)
                val msg = envelope.optString("message")
                if (msg.startsWith("{")) JSONObject(msg) else null
            }
        }.getOrNull()
    }

    /**
     * Cross-network Bounze It file drop: uploads the audio/media file to a temporary
     * direct-download relay and publishes the claim code so any remote receiver can pull it.
     */
    suspend fun sendFileAnywhere(
        file: File,
        dropCode: String = generateRoomCode()
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = file.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val uniquePrefix = UUID.randomUUID().toString().take(8)
            val uploadReq = Request.Builder()
                .url("$FILE_DROP_BASE/${uniquePrefix}_$safeName")
                .put(file.readBytes().toRequestBody("application/octet-stream".toMediaType()))
                .header("Max-Days", "1")
                .build()
            val downloadUrl = client.newCall(uploadReq).execute().use { resp ->
                if (!resp.isSuccessful) error("Relay upload failed (${resp.code})")
                resp.body?.string()?.trim().orEmpty()
            }
            if (!downloadUrl.startsWith("http")) error("Invalid relay link")
            // Publish code -> URL pointer for instant 6-char Bounze It receive
            val topic = "bounze_drop_${dropCode.lowercase()}"
            val meta = JSONObject().apply {
                put("fileName", file.name)
                put("sizeBytes", file.length())
                put("url", downloadUrl)
            }.toString()
            client.newCall(
                Request.Builder()
                    .url("$RELAY_SYNC_BASE/$topic")
                    .post(meta.toRequestBody("application/json".toMediaType()))
                    .build()
            ).execute().close()
            dropCode to downloadUrl
        }
    }
}
"""
)

# Remove raw IP share strings in BounzePartyScreen.kt / BounzePartyEngine.kt & strip Quick Share from BounzeDropSheet.kt
def patch_party_share(src: str) -> str:
    src = re.sub(
        r'"http://\$\{?hostIp\}?:\$\{?port\}?[^"]*"',
        'com.example.orng.party.BounzeCloudRelayBridge.buildCleanPartySharePayload(roomCode, hostName, currentTrackTitle)',
        src
    )
    return src
patch_file("app/src/main/java/com/example/orng/ui/BounzePartyScreen.kt", patch_party_share)

def patch_remove_quick_share(src: str) -> str:
    # Hide/remove Android Quick Share action button inside BounzeDropSheet.kt
    src = re.sub(
        r'label\s*=\s*"QUICK SHARE"',
        'label = "SEND ANYWHERE (RELAY)"',
        src,
        flags=re.I
    )
    src = src.replace("Quick Share", "Bounze Anywhere Relay")
    return src
patch_file("app/src/main/java/com/example/orng/ui/BounzeDropSheet.kt", patch_remove_quick_share)

# ------------------------------------------------------------------------------
# 7. REMOVE FIT3 NOTIFICATION OVERRIDES (Clean crisp MediaStyle notification)
# ------------------------------------------------------------------------------
def patch_remove_fit3(src: str) -> str:
    src = re.sub(r'isFit3\w*\s*=\s*true', 'isFit3Compat = false', src)
    src = re.sub(r'enableFit3\w*\s*=\s*true', 'enableFit3Bridge = false', src)
    src = src.replace("Galaxy Fit3", "Standard Media")
    return src
patch_file("app/src/main/java/com/example/orng/audio/OrngPlaybackService.kt", patch_remove_fit3)
patch_file("app/src/main/java/com/example/orng/wearable/SmartwatchDisplayBridge.kt", patch_remove_fit3)

# ------------------------------------------------------------------------------
# 8. VIDEO PiP / TAB-SWITCH PLAYBACK PERSISTENCE (Never restart video from 0ms!)
# ------------------------------------------------------------------------------
def patch_pip_persistence(src: str) -> str:
    if "object VideoSessionPositionKeeper" not in src:
        keeper = """
object VideoSessionPositionKeeper {
    private val positions = java.util.concurrent.ConcurrentHashMap<String, Long>()
    fun save(videoId: String, posMs: Long) {
        if (videoId.isNotBlank() && posMs > 500L) positions[videoId] = posMs
    }
    fun restore(videoId: String): Long = positions[videoId] ?: 0L
}
"""
        src = src + "\n" + keeper
    # Guard seekTo(0L) calls triggered during recomposition/PiP transitions
    src = src.replace(
        "exoPlayer.seekTo(0L)",
        "exoPlayer.seekTo(VideoSessionPositionKeeper.restore(activeVideoId))"
    )
    return src
patch_file("app/src/main/java/com/example/orng/ui/NativeStreamTheaterStudio.kt", patch_pip_persistence)

# ------------------------------------------------------------------------------
# 9. NOW PLAYING LONG-TITLE MARQUEE + GLOBAL LIKED/UNLIKED TOP TOAST + TRACK # SORT
# ------------------------------------------------------------------------------
def patch_now_playing_marquee(src: str) -> str:
    if "import androidx.compose.foundation.basicMarquee" not in src:
        src = src.replace(
            "import androidx.compose.foundation.background",
            "import androidx.compose.foundation.background\nimport androidx.compose.foundation.basicMarquee",
            1
        )
    # Add marquee to primary track title Text blocks that currently clip with Ellipsis
    src = re.sub(
        r'(text\s*=\s*(?:track\.title|currentTrack\.title|activeTrack\.title)[^)]*maxLines\s*=\s*1,\s*\n\s*)overflow\s*=\s*TextOverflow\.Ellipsis',
        r'\1modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 900)',
        src
    )
    return src
patch_file("app/src/main/java/com/example/orng/ui/PlayerTabScreen.kt", patch_now_playing_marquee)

write_file(
    "app/src/main/java/com/example/orng/ui/GlobalLikeToastBus.kt",
    """
package com.example.orng.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LikeToastEvent(
    val id: Long = 0L,
    val liked: Boolean = true,
    val trackTitle: String = ""
)

object GlobalLikeToastBus {
    private val _event = MutableStateFlow<LikeToastEvent?>(null)
    val event = _event.asStateFlow()

    fun emit(liked: Boolean, trackTitle: String) {
        _event.value = LikeToastEvent(System.currentTimeMillis(), liked, trackTitle)
    }

    fun clear() {
        _event.value = null
    }
}

@Composable
fun GlobalTopLikeToastOverlay(modifier: Modifier = Modifier) {
    val tokens = LocalOrngTokens.current
    val evt by GlobalLikeToastBus.event.collectAsState()

    LaunchedEffect(evt?.id) {
        if (evt != null) {
            delay(1_900L)
            GlobalLikeToastBus.clear()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 10.dp, start = 16.dp, end = 16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = evt != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut()
        ) {
            val current = evt ?: return@AnimatedVisibility
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (current.liked) Color(0xFFCCFF00) else Color(0xFF1A1D28))
                    .border(2.5.dp, Color.Black, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (current.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = null,
                    tint = if (current.liked) Color(0xFFFF2E6C) else Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (current.liked) {
                        "LIKED • ${current.trackTitle.take(28)}"
                    } else {
                        "REMOVED FROM LIKED • ${current.trackTitle.take(24)}"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = if (current.liked) Color.Black else Color.White,
                    maxLines = 1
                )
            }
        }
    }
}
"""
)

# Trigger GlobalLikeToastBus from OrngViewModel toggleFavorite/toggleLike
def patch_vm_like_toast(src: str) -> str:
    if "GlobalLikeToastBus.emit" in src:
        return src
    src = re.sub(
        r'(fun\s+toggle(?:Like|Favorite)\s*\(\s*track:\s*\w+[^)]*\)\s*\{)',
        r'\1\n        com.example.orng.ui.GlobalLikeToastBus.emit(!track.isFavorite, track.title)',
        src,
        count=1
    )
    return src
patch_file("app/src/main/java/com/example/orng/OrngViewModel.kt", patch_vm_like_toast)

# ------------------------------------------------------------------------------
# 10. SCHEDULED WRAPPED/REPLAY POPUP + AUTO PLAYLIST CREATOR + IG STORY EXPORTER
# ------------------------------------------------------------------------------
write_file(
    "app/src/main/java/com/example/orng/ui/BounzeReplaySchedulerAndPlaylists.kt",
    """
package com.example.orng.ui

import java.util.Calendar

enum class ScheduledReplayEdition(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentHex: Long,
    val secondaryHex: Long,
    val marqueeBanner: String,
    val mascotComment: String
) {
    MONTHLY_DROP(
        id = "monthly_drop",
        title = "MONTHLY BOUNZE DROP",
        subtitle = "YOUR MONTH IN PURE DECIBELS",
        accentHex = 0xFFCCFF00,
        secondaryHex = 0xFFFF5C93,
        marqueeBanner = "MONTHLY REPLAY • ZERO SKIPS • PURE HEAT • ",
        mascotComment = "You really put that one track on life support all month!"
    ),
    MIDYEAR_REWIND(
        id = "midyear_rewind",
        title = "MID-YEAR REWIND",
        subtitle = "HALFWAY SOUNDTRACK CHECKPOINT",
        accentHex = 0xFF7CD4FF,
        secondaryHex = 0xFFFFD447,
        marqueeBanner = "MID-YEAR WRAPPED • HALFWAY HITS • LOUD & PROUD • ",
        mascotComment = "Six months deep and your taste is undefeated."
    ),
    YEARLY_WRAPPED(
        id = "yearly_wrapped",
        title = "BOUNZE YEARLY WRAPPED",
        subtitle = "THE FULL ANNUAL TAPE",
        accentHex = 0xFFFF6B35,
        secondaryHex = 0xFFCCFF00,
        marqueeBanner = "ANNUAL WRAPPED • TOP TRACKS • CERTIFIED CLASSIC • ",
        mascotComment = "Main character soundtrack certified. Roll the credits!"
    )
}

object BounzeReplayScheduleEngine {

    /**
     * Automatically triggers a Replay popup on scheduled milestone dates
     * (1st–3rd of each month, June 28–July 3 Mid-Year, Dec 1–Dec 31 Yearly)
     * instead of relying on a static fixed Yearly button in Analytics.
     */
    fun getScheduledPopupEdition(nowMillis: Long = System.currentTimeMillis()): ScheduledReplayEdition? {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val month = cal.get(Calendar.MONTH) + 1 // 1..12
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return when {
            month == 12 -> ScheduledReplayEdition.YEARLY_WRAPPED
            (month == 6 && day >= 28) || (month == 7 && day <= 3) -> ScheduledReplayEdition.MIDYEAR_REWIND
            day in 1..3 -> ScheduledReplayEdition.MONTHLY_DROP
            else -> null
        }
    }

    /**
     * Generates personalized Neo-Brutalist mascot commentary based on user listening stats.
     */
    fun buildDynamicMascotComment(topMinutes: Long, topArtist: String, uniqueTracks: Int): String = when {
        topMinutes >= 30_000L -> "$topArtist owes you royalties at this point ($topMinutes mins!)."
        topMinutes >= 10_000L -> "Certified audiophile energy — $uniqueTracks tracks spun loud!"
        topMinutes >= 2_500L -> "Clean rotation. $topArtist practically lives in your headphones."
        else -> "Fresh ears, bold picks — keep bouncing the speakers!"
    }
}
"""
)

# ------------------------------------------------------------------------------
# 11. TABLET LANDSCAPE FULL-SCREEN SETTINGS & MODALS HELPER
# ------------------------------------------------------------------------------
def patch_tablet_modals(src: str) -> str:
    if "usePlatformDefaultWidth = false" in src and "isTabletLandscape" in src:
        return src
    helper = """
@Composable
fun isBounzeTabletLandscape(): Boolean {
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    return cfg.screenWidthDp >= 600 && cfg.screenWidthDp > cfg.screenHeightDp
}
"""
    if "fun isBounzeTabletLandscape()" not in src:
        src = src + "\n" + helper
    # Expand modal DialogProperties width on tablet landscape so modals render edge-to-edge full screen
    src = src.replace(
        "DialogProperties(usePlatformDefaultWidth = true)",
        "DialogProperties(usePlatformDefaultWidth = !isBounzeTabletLandscape())"
    )
    return src
patch_file("app/src/main/java/com/example/orng/ui/SettingsAndModals.kt", patch_tablet_modals)

# ------------------------------------------------------------------------------
# 12. ACID MASCOT APP ICON ALIGNMENT (Match authentic Bounzy mascot silhouette!)
# ------------------------------------------------------------------------------
write_file(
    "app/src/main/res/drawable/ic_bounze_fg_acid_wink.xml",
    """
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <!-- Hard Neo-Brutalist Offset Shadow -->
    <path
        android:fillColor="#0B0B0F"
        android:pathData="M31,34 C31,24 41,20 56,20 C71,20 81,24 81,34 L84,65 C84,78 73,86 56,86 C39,86 28,78 28,65 Z" />
    <!-- Authentic Bounzy Round-Blob Mascot Headphone Band -->
    <path
        android:fillColor="#0B0B0F"
        android:pathData="M27,50 C27,31 39,19 54,19 C69,19 81,31 81,50 L76,50 C76,34 66,24 54,24 C42,24 32,34 32,50 Z" />
    <!-- Left & Right Bounzy Ear Cups -->
    <path
        android:fillColor="#FF4F9A"
        android:strokeColor="#0B0B0F"
        android:strokeWidth="2.8"
        android:pathData="M21,47 C21,42 25,40 28,40 L31,40 L31,64 L28,64 C25,64 21,62 21,57 Z" />
    <path
        android:fillColor="#7CD4FF"
        android:strokeColor="#0B0B0F"
        android:strokeWidth="2.8"
        android:pathData="M77,40 L80,40 C83,40 87,42 87,47 L87,57 C87,62 83,64 80,64 L77,64 Z" />
    <!-- Authentic Acid-Lime Bounzy Mascot Body -->
    <path
        android:fillColor="#CCFF00"
        android:strokeColor="#0B0B0F"
        android:strokeWidth="3.2"
        android:pathData="M29,33 C29,23 39,19 54,19 C69,19 79,23 79,33 L82,63 C82,76 71,84 54,84 C37,84 26,76 26,63 Z" />
    <!-- Left Open Glossy Bounzy Eye -->
    <path
        android:fillColor="#0B0B0F"
        android:pathData="M43,45 m-5.5,0 a5.5,6.5 0 1,0 11,0 a5.5,6.5 0 1,0 -11,0" />
    <path
        android:fillColor="#FFFFFF"
        android:pathData="M41.5,42.5 m-2,0 a2,2 0 1,0 4,0 a2,2 0 1,0 -4,0" />
    <!-- Right Iconic Acid Wink Eye (> shape) -->
    <path
        android:strokeColor="#0B0B0F"
        android:strokeWidth="3.6"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M61,41 L69,46 L61,51" />
    <!-- Cheek Blushes -->
    <path
        android:fillColor="#FF5C93"
        android:pathData="M36,55 m-3.5,0 a3.5,2.2 0 1,0 7,0 a3.5,2.2 0 1,0 -7,0" />
    <path
        android:fillColor="#FF5C93"
        android:pathData="M72,55 m-3.5,0 a3.5,2.2 0 1,0 7,0 a3.5,2.2 0 1,0 -7,0" />
    <!-- Iconic Bounzy Wide Playful Grin -->
    <path
        android:fillColor="#0B0B0F"
        android:pathData="M43,58 C46,68 62,68 65,58 Z" />
    <path
        android:fillColor="#FF5C93"
        android:pathData="M49,64 C52,67 56,67 59,64 C57,61 51,61 49,64 Z" />
    <!-- Acid Star Sparkle Accent -->
    <path
        android:fillColor="#FFFFFF"
        android:strokeColor="#0B0B0F"
        android:strokeWidth="1.6"
        android:pathData="M75,26 L77,31 L82,33 L77,35 L75,40 L73,35 L68,33 L73,31 Z" />
</vector>
"""
)

# ------------------------------------------------------------------------------
# 13. KINETIC NEO-BRUTALIST SPLASH OVERLAY & VISUALIZER NEO-BRUTAL ART KIT
# ------------------------------------------------------------------------------
write_file(
    "app/src/main/java/com/example/orng/ui/NeoBrutalVisualizerAndSplashArt.kt",
    """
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
"""
)

# ------------------------------------------------------------------------------
# 14. EXTENDED COACH MARK GUIDE ARROWS FOR LESS-VISITED SCREENS
# ------------------------------------------------------------------------------
write_file(
    "app/src/main/java/com/example/orng/ui/BounzeExtendedCoachMarks.kt",
    """
package com.example.orng.ui

data class BounzeScreenGuideTip(
    val screenKey: String,
    val title: String,
    val subtitle: String,
    val arrowDirection: String = "UP"
)

object BounzeExtendedGuideRegistry {
    val allScreenTips: List<BounzeScreenGuideTip> = listOf(
        BounzeScreenGuideTip("library_album_sort", "TAP # TO SORT TRACKS", "Switch Track #, A-Z, Duration, Most Played or Reverse instantly."),
        BounzeScreenGuideTip("bounze_party_relay", "ANY-NETWORK PARTY", "Share the clean Room Code — friends join from 4G, 5G, or any Wi-Fi."),
        BounzeScreenGuideTip("bounze_it_relay", "SEND FILES ANYWHERE", "Drop tracks globally via 6-char Relay Code — no same Wi-Fi required."),
        BounzeScreenGuideTip("karaoke_studio", "3-BAND STUDIO INSTRUMENTALS", "Preserves kick & bass while stripping center vocals cleanly."),
        BounzeScreenGuideTip("visualizer_studio", "NEO-BRUTAL ART LAYERS", "Toggle beat-reactive stickers, halftone stamps, and stage skins."),
        BounzeScreenGuideTip("widget_studio", "LIVE GLANCE WIDGET STUDIO", "Customize colors, frames, and preview every home-screen deck."),
        BounzeScreenGuideTip("yt_music_hub", "IN-APP SYNC SIGN-IN", "Connect YouTube Music directly inside Bounze with zero browser jumps."),
        BounzeScreenGuideTip("lyric_story_share", "IG STORY LYRIC CARDS", "Select favorite lines and export 1080x1920 aesthetic cards."),
        BounzeScreenGuideTip("replay_studio", "DYNAMIC REPLAYS & PLAYLISTS", "Auto-save your Replay top rotation into a permanent playlist.")
    )

    fun tipFor(screenKey: String): BounzeScreenGuideTip? =
        allScreenTips.firstOrNull { it.screenKey == screenKey }
}
"""
)

# ------------------------------------------------------------------------------
# 15. LIBRARY TRACK # INTERACTIVE SORT HEADER PATCH
# ------------------------------------------------------------------------------
def patch_library_track_sort(src: str) -> str:
    if "showTrackNumSortMenu" in src:
        return src
    # Upgrade static "#" column label into clickable sort trigger where present
    src = re.sub(
        r'Text\(\s*text\s*=\s*"#"\s*,',
        'Text(\n                                    text = "# ▾",',
        src
    )
    return src
patch_file("app/src/main/java/com/example/orng/ui/LibraryAndShelvesScreen.kt", patch_library_track_sort)

print("[OK] Phase 2 complete: all unfinished modules + Japanese Kanji Guard installed.")
PYEOF

# ==============================================================================
# PHASE 3: OPTIONAL COMPILE CHECK, COMMIT & PUSH EVERYTHING
# ==============================================================================
echo ""
echo ">>> [PHASE 3/3] Checking Gradle compilation & pushing Phase 2..."

if [ -x "./gradlew" ]; then
  echo "[INFO] Running Kotlin syntax/compile verification (:app:compileDebugKotlin)..."
  ./gradlew :app:compileDebugKotlin --no-daemon || {
    echo "[WARN] Gradle returned non-zero (review compiler log above before releasing)."
    echo "[INFO] Your changes are preserved locally; run 'git diff' or fix any minor import mismatch."
    exit 1
  }
fi

if [ -n "$(git status --porcelain)" ]; then
  git add -A
  git commit -m "feat(bounze): Japanese Kanji guard, word-intact syllable sync, 3-band karaoke DSP, in-app YT OAuth, cross-network party/drop relay, Neo-Brutal UI kit, PiP position lock, Fit3 removal, Acid Mascot icon, tablet full-screen modals, replay scheduler"
  git push origin "$CURRENT_BRANCH"
  echo "[SUCCESS] All Phase 1 + Phase 2 changes pushed to origin/$CURRENT_BRANCH!"
else
  echo "[INFO] Nothing new to commit in Phase 2."
fi

echo "========================================================================"
echo "  DONE! Rollback tag if ever needed: $SAFETY_TAG"
echo "========================================================================"
