package com.example.orng.ui

import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.lyrics.LyricsTranslator
import com.example.orng.lyrics.TranslationLanguage
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale

private object RecentTranslationLanguagesStore {
    private const val PREF_NAME = "bounze_recent_langs"
    private const val KEY_CODES = "recent_codes"

    fun load(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CODES, "en,es,fr,ko,ja,tl")
            .orEmpty()
        return raw.split(",").map { it.trim() }.filter { it.isNotBlank() }.distinct().take(6)
    }

    fun record(context: Context, code: String): List<String> {
        val updated = (listOf(code) + load(context).filterNot { it.equals(code, ignoreCase = true) }).take(6)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CODES, updated.joinToString(","))
            .apply()
        return updated
    }
}

/**
 * Inline Neo-Brutalist Global Translation Language Selector for Settings:
 * - Shows the currently active language with native script + ISO code + region badge
 * - Displays all 32 Global Major Languages cleanly (never replaced by regional subsets!)
 * - Opens a full-screen searchable 156-language directory so ZERO languages are ever cut off.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlobalTranslationLanguageSelectorBlock(
    selectedLangCode: String,
    onSelectLangCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val view = LocalView.current

    var showAllLanguagesModal by remember { mutableStateOf(false) }
    var expandAllGlobalPills by remember { mutableStateOf(false) }

    val activeEntry = remember(selectedLangCode) {
        LyricsTranslator.languageEntryForCode(selectedLangCode)
    }
    val allGlobalMajors = remember { LyricsTranslator.globalMajorLanguages }
    val visibleGlobalPills = remember(allGlobalMajors, expandAllGlobalPills) {
        if (expandAllGlobalPills) allGlobalMajors else allGlobalMajors.take(18)
    }
    val totalCount = remember { LyricsTranslator.targetLanguages.size }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Default Translation Target Language",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.palette.ink
                )
                Text(
                    text = "${allGlobalMajors.size} global major · $totalCount total languages",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont),
                    color = tokens.palette.inkMuted
                )
            }
            OrngPillBadge(
                text = activeEntry.code.uppercase(Locale.US),
                bgColor = Color(0xFFCCFF00),
                contentColor = Color(0xFF111111),
                useMono = true
            )
        }

        // Active Language Summary + Full-Screen All-Languages Launcher Card
        val cardShape = RoundedCornerShape(14.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 3.dp, bottom = 3.dp)
                .bouncyClick {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    showAllLanguagesModal = true
                }
                .testTag("open_all_translation_langs_btn")
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 3.dp, y = 3.dp)
                    .clip(cardShape)
                    .background(tokens.palette.ink)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(Color(0xFF14151E))
                    .border(2.2.dp, tokens.palette.borderColor, cardShape)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFCCFF00))
                        .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = "All Languages",
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = buildString {
                            append(activeEntry.label)
                            if (activeEntry.nativeName.isNotBlank() &&
                                !activeEntry.nativeName.equals(activeEntry.label, ignoreCase = true)
                            ) {
                                append(" · ${activeEntry.nativeName}")
                            }
                        },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = tokens.displayFont,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "BROWSE & SEARCH ALL $totalCount WORLD LANGUAGES",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.monoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp
                        ),
                        color = Color(0xFFCCFF00),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open all languages",
                    tint = Color(0xFFCCFF00),
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Quick-Tap Global Major Languages Grid (ZERO regional crowding!)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            visibleGlobalPills.forEach { lang ->
                val isSelected = selectedLangCode.equals(lang.code, ignoreCase = true)
                NeoBrutalOptionPill(
                    label = lang.label,
                    selected = isSelected,
                    selectedColor = Color(0xFFCCFF00),
                    leadingIcon = if (isSelected) Icons.Rounded.Check else null,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        RecentTranslationLanguagesStore.record(context, lang.code)
                        onSelectLangCode(lang.code)
                    }
                )
            }

            // Toggle between 18 and all 32 Global Major Languages inline
            NeoBrutalOptionPill(
                label = if (expandAllGlobalPills) "SHOW LESS" else "+${allGlobalMajors.size - 18} MORE GLOBAL",
                selected = false,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    expandAllGlobalPills = !expandAllGlobalPills
                }
            )

            // Direct jump to full 156-language directory
            NeoBrutalOptionPill(
                label = "ALL $totalCount LANGUAGES →",
                selected = true,
                selectedColor = Color(0xFF7CD4FF),
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    showAllLanguagesModal = true
                }
            )
        }
    }

    if (showAllLanguagesModal) {
        TranslationLanguagePickerModal(
            selectedLangCode = selectedLangCode,
            onSelectLanguage = { lang ->
                RecentTranslationLanguagesStore.record(context, lang.code)
                onSelectLangCode(lang.code)
                showAllLanguagesModal = false
            },
            onDismiss = { showAllLanguagesModal = false }
        )
    }
}

/**
 * Full-Screen Zero-Crop Searchable 156-Language Directory Modal:
 * - Instant search across English names, native script names, ISO codes, and regions
 * - Region filter tabs (Global Major, All, Europe, East Asia, Southeast Asia, Caucasus & Turkic,
 *   Middle East, South Asia, Philippines, Africa, Americas & Pacific)
 * - Recent language shortcuts + active selection indicator
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TranslationLanguagePickerModal(
    selectedLangCode: String,
    onSelectLanguage: (TranslationLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val context = LocalContext.current
    val view = LocalView.current
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var searchQuery by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf(LyricsTranslator.REGION_GLOBAL) }
    val recentCodes = remember { RecentTranslationLanguagesStore.load(context) }
    val recentEntries = remember(recentCodes) {
        recentCodes.map { LyricsTranslator.languageEntryForCode(it) }
    }

    val effectiveRegion = if (searchQuery.isNotBlank()) LyricsTranslator.REGION_ALL else selectedRegion
    val filteredLanguages = remember(searchQuery, effectiveRegion) {
        LyricsTranslator.searchLanguages(searchQuery, effectiveRegion)
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = true) {
        BackHandler { onDismiss() }
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().imePadding()) {
                BrutalModalTopHeader(
                    title = "TRANSLATION LANGUAGE",
                    subtitle = "${LyricsTranslator.targetLanguages.size} WORLD LANGUAGES · ${LyricsTranslator.globalMajorLanguages.size} GLOBAL MAJOR",
                    headerBg = Color(0xFFCCFF00),
                    onClose = onDismiss
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .brutalElasticOverscroll(),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 12.dp,
                        bottom = navBottomInset + 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Search Bar
                    item(key = "lang_search_bar") {
                        Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(x = 3.dp, y = 3.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(tokens.palette.ink)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(tokens.palette.surface)
                                    .border(2.2.dp, tokens.palette.borderColor, RoundedCornerShape(13.dp))
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search languages",
                                    tint = tokens.palette.ink,
                                    modifier = Modifier.size(19.dp)
                                )
                                Box(modifier = Modifier.weight(1f)) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search name, native script, code or region...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.palette.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = tokens.palette.ink,
                                            fontWeight = FontWeight.Black
                                        ),
                                        cursorBrush = SolidColor(tokens.palette.accent),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("lang_picker_search_input")
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear",
                                        tint = tokens.palette.ink,
                                        modifier = Modifier
                                            .size(17.dp)
                                            .clickable { searchQuery = "" }
                                    )
                                }
                            }
                        }
                    }

                    // Recent Languages Quick Strip
                    if (searchQuery.isBlank() && recentEntries.isNotEmpty()) {
                        item(key = "lang_recents") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "RECENTLY USED",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = tokens.palette.inkMuted
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    recentEntries.forEach { lang ->
                                        val isSel = lang.code.equals(selectedLangCode, ignoreCase = true)
                                        NeoBrutalOptionPill(
                                            label = lang.label,
                                            selected = isSel,
                                            selectedColor = Color(0xFFFFD84D),
                                            leadingIcon = if (isSel) Icons.Rounded.Check else Icons.Rounded.Translate,
                                            onClick = {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                onSelectLanguage(lang)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Region Filter Pills (wrapped cleanly, zero horizontal clipping)
                    if (searchQuery.isBlank()) {
                        item(key = "lang_regions") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "FILTER BY REGION",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = tokens.palette.inkMuted
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    LyricsTranslator.languageRegions.forEach { region ->
                                        val count = LyricsTranslator.languagesForRegion(region).size
                                        val active = selectedRegion == region
                                        NeoBrutalOptionPill(
                                            label = "${region.uppercase(Locale.US)} ($count)",
                                            selected = active,
                                            selectedColor = when (region) {
                                                LyricsTranslator.REGION_GLOBAL -> Color(0xFFCCFF00)
                                                LyricsTranslator.REGION_ALL -> Color(0xFF7CD4FF)
                                                else -> Color(0xFFFF9DE2)
                                            },
                                            onClick = {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                selectedRegion = region
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Result Count Banner
                    item(key = "lang_count_banner") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (searchQuery.isNotBlank()) {
                                    "SEARCH RESULTS (${filteredLanguages.size})"
                                } else {
                                    "${selectedRegion.uppercase(Locale.US)} (${filteredLanguages.size})"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = tokens.monoFont,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp
                                ),
                                color = tokens.palette.accent
                            )
                            if (searchQuery.isNotBlank()) {
                                Text(
                                    text = "SEARCHING ALL ${LyricsTranslator.targetLanguages.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = tokens.monoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 8.5.sp
                                    ),
                                    color = tokens.palette.inkMuted
                                )
                            }
                        }
                    }

                    if (filteredLanguages.isEmpty()) {
                        item(key = "lang_empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.palette.surface)
                                    .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                                    .padding(18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No languages matched \"$searchQuery\". Try an English name, native script, or ISO code like \"es\", \"ko\", \"fr\", or \"ka\".",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.palette.inkMuted
                                )
                            }
                        }
                    } else {
                        items((filteredLanguages).distinctBy { it.code }, key = { it.code }) { lang ->
                            val isSelected = lang.code.equals(selectedLangCode, ignoreCase = true)
                            val rowShape = RoundedCornerShape(13.dp)
                            val cardBg = if (isSelected) Color(0xFFCCFF00) else tokens.palette.surface
                            val primaryInk = if (isSelected) Color(0xFF111111) else tokens.palette.ink
                            val subInk = if (isSelected) Color(0xFF282433) else tokens.palette.inkMuted

                            Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .offset(x = 3.dp, y = 3.dp)
                                        .clip(rowShape)
                                        .background(tokens.palette.ink)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(rowShape)
                                        .background(cardBg)
                                        .border(
                                            width = if (isSelected) 2.4.dp else 1.8.dp,
                                            color = if (isSelected) Color(0xFF111111) else tokens.palette.borderColor,
                                            shape = rowShape
                                        )
                                        .bouncyClick {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            onSelectLanguage(lang)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFF111111)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected",
                                                tint = Color(0xFFCCFF00),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = lang.label,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = tokens.displayFont,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = primaryInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val subLine = buildString {
                                            if (lang.nativeName.isNotBlank() &&
                                                !lang.nativeName.equals(lang.label, ignoreCase = true)
                                            ) {
                                                append(lang.nativeName)
                                                append(" · ")
                                            }
                                            append(lang.region.uppercase(Locale.US))
                                            if (lang.isGlobalMajor) append(" · MAJOR")
                                        }
                                        Text(
                                            text = subLine,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = tokens.monoFont,
                                                fontSize = 9.5.sp
                                            ),
                                            color = subInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    OrngPillBadge(
                                        text = lang.code.uppercase(Locale.US),
                                        bgColor = if (isSelected) Color(0xFF111111) else tokens.palette.surface2,
                                        contentColor = if (isSelected) Color(0xFFCCFF00) else tokens.palette.ink,
                                        useMono = true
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
