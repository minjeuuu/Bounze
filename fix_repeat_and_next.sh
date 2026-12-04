#!/data/data/com.termux/files/usr/bin/bash
set -e

if [ ! -d ".git" ]; then
  echo "Error: Run this script inside your ~/Bounze repository folder."
  exit 1
fi

FILE="app/src/main/java/com/example/orng/online/YouTubeMusicService.kt"
git pull --rebase origin main || true

python3 - <<'PYEOF'
path = "app/src/main/java/com/example/orng/online/YouTubeMusicService.kt"
with open(path, "r", encoding="utf-8") as f:
    src = f.read()

# 1. Add SkipNext and SkipPrevious icon imports
if "Icons.Rounded.SkipNext" not in src:
    src = src.replace(
        "import androidx.compose.material.icons.rounded.Speed\n",
        "import androidx.compose.material.icons.rounded.SkipNext\n"
        "import androidx.compose.material.icons.rounded.SkipPrevious\n"
        "import androidx.compose.material.icons.rounded.Speed\n",
        1
    )

# 2. Add optional onPreviousTrack / onNextTrack / onTrackEnded callbacks to AdFreeYouTubeVideoStage
old_sig = """fun AdFreeYouTubeVideoStage(
    videoId: String?,
    directVideoUrl: String? = null,
    trackTitle: String,
    trackArtist: String,
    onCloseVideo: () -> Unit,
    onDownloadVideo: ((resolvedId: String) -> Unit)? = null,
    modifier: Modifier = Modifier
)"""

new_sig = """fun AdFreeYouTubeVideoStage(
    videoId: String?,
    directVideoUrl: String? = null,
    trackTitle: String,
    trackArtist: String,
    onCloseVideo: () -> Unit,
    onDownloadVideo: ((resolvedId: String) -> Unit)? = null,
    onPreviousTrack: (() -> Unit)? = null,
    onNextTrack: (() -> Unit)? = null,
    onTrackEnded: (() -> Unit)? = null,
    modifier: Modifier = Modifier
)"""

assert old_sig in src, "Could not find AdFreeYouTubeVideoStage signature"
src = src.replace(old_sig, new_sig, 1)

# 3. Add internal Up Next / History state so Next, Previous & Autoplay work immediately
old_key_block = """    val cleanInputId = videoId?.takeIf { it.isNotBlank() && !it.startsWith("search_") }
    val (cleanTitle, cleanArtist) = remember(trackTitle, trackArtist) {
        YouTubeMusicService.cleanTrackMetadata(trackTitle, trackArtist)
    }
    val streamKey = "${cleanInputId.orEmpty()}|${directVideoUrl.orEmpty()}|$cleanTitle|$cleanArtist" """.rstrip()

new_key_block = """    var overrideItem by remember(videoId, directVideoUrl, trackTitle, trackArtist) { mutableStateOf<YtMusicItem?>(null) }
    var playedHistory by remember(videoId, directVideoUrl, trackTitle, trackArtist) { mutableStateOf<List<YtMusicItem>>(emptyList()) }
    var upNextQueue by remember(videoId, directVideoUrl, trackTitle, trackArtist) { mutableStateOf<List<YtMusicItem>>(emptyList()) }

    val effectiveVideoId = overrideItem?.videoId ?: videoId
    val effectiveTitle = overrideItem?.title ?: trackTitle
    val effectiveArtist = overrideItem?.artist ?: trackArtist

    val cleanInputId = effectiveVideoId?.takeIf { it.isNotBlank() && !it.startsWith("search_") }
    val (cleanTitle, cleanArtist) = remember(effectiveTitle, effectiveArtist) {
        YouTubeMusicService.cleanTrackMetadata(effectiveTitle, effectiveArtist)
    }
    val streamKey = "${cleanInputId.orEmpty()}|${directVideoUrl.orEmpty()}|$cleanTitle|$cleanArtist" """.rstrip()

assert old_key_block in src, "Could not find streamKey block"
src = src.replace(old_key_block, new_key_block, 1)

# 4. Fix hardcoded Repeat-One: default isLooping to FALSE
old_loop = "var isLooping by remember { mutableStateOf(true) }"
new_loop = "var isLooping by remember { mutableStateOf(false) }"
assert old_loop in src, "Could not find isLooping state"
src = src.replace(old_loop, new_loop, 1)

# 5. Add triggerNextTrack / triggerPreviousTrack helpers right after touchHud()
old_touch_hud = """    fun touchHud() {
        isHudVisible = true
        hudInteractionNonce++
    }"""

new_touch_hud = """    fun touchHud() {
        isHudVisible = true
        hudInteractionNonce++
    }

    fun triggerNextTrack(fromAutoEnd: Boolean = false) {
        if (fromAutoEnd && onTrackEnded != null) {
            onTrackEnded()
            return
        }
        if (onNextTrack != null) {
            onNextTrack()
            return
        }
        val nextItem = upNextQueue.firstOrNull()
        if (nextItem != null) {
            val currentItem = YtMusicItem(
                videoId = resolvedVideoId.orEmpty(),
                title = cleanTitle,
                artist = cleanArtist,
                isVideo = !audioOnlyMode
            )
            if (currentItem.videoId.isNotBlank()) {
                playedHistory = (playedHistory + currentItem).takeLast(25)
            }
            upNextQueue = upNextQueue.drop(1)
            overrideItem = nextItem
            showGestureFeedback("NEXT: ${nextItem.title.take(22)}", Icons.Rounded.SkipNext)
        } else {
            showGestureFeedback("LOADING NEXT TRACK...", Icons.Rounded.SkipNext)
        }
    }

    fun triggerPreviousTrack() {
        if (exoPlayer.currentPosition > 3_500L) {
            exoPlayer.seekTo(0L)
            positionMs = 0L
            showGestureFeedback("RESTART TRACK", Icons.Rounded.SkipPrevious)
            return
        }
        if (onPreviousTrack != null) {
            onPreviousTrack()
            return
        }
        val prevItem = playedHistory.lastOrNull()
        if (prevItem != null) {
            playedHistory = playedHistory.dropLast(1)
            overrideItem = prevItem
            showGestureFeedback("PREV: ${prevItem.title.take(22)}", Icons.Rounded.SkipPrevious)
        } else {
            exoPlayer.seekTo(0L)
            positionMs = 0L
            showGestureFeedback("RESTART TRACK", Icons.Rounded.SkipPrevious)
        }
    }"""

assert old_touch_hud in src, "Could not find touchHud()"
src = src.replace(old_touch_hud, new_touch_hud, 1)

# 6. Auto-advance to Next track when STATE_ENDED fires at natural end of track
old_ended_block = """                            showGestureFeedback("REFRESHING STREAM AT ${formatNativeClock(pos)}...", Icons.Rounded.Refresh)
                            reloadNonce += 1
                        }
                    }
                }
            }"""

new_ended_block = """                            showGestureFeedback("REFRESHING STREAM AT ${formatNativeClock(pos)}...", Icons.Rounded.Refresh)
                            reloadNonce += 1
                        }
                    } else if (!isLooping) {
                        triggerNextTrack(fromAutoEnd = true)
                    }
                }
            }"""

assert old_ended_block in src, "Could not find STATE_ENDED block"
src = src.replace(old_ended_block, new_ended_block, 1)

# 7. Pre-fetch Up Next related tracks whenever resolvedVideoId changes
old_reset_effect = """    LaunchedEffect(isPlaying, streamKey) {"""
new_reset_effect = """    LaunchedEffect(resolvedVideoId) {
        val vid = resolvedVideoId
        if (!vid.isNullOrBlank() && vid.length == 11 && upNextQueue.size < 3) {
            val related = withTimeoutOrNull(6_000L) {
                YouTubeMusicService.fetchRelatedTracks(vid)
            }.orEmpty()
            if (related.isNotEmpty()) {
                val existingIds = (playedHistory.map { it.videoId } + vid + upNextQueue.map { it.videoId }).toSet()
                val fresh = related.filterNot { it.videoId in existingIds }
                if (fresh.isNotEmpty()) {
                    upNextQueue = upNextQueue + fresh
                }
            }
        }
    }

    LaunchedEffect(isPlaying, streamKey) {"""

assert old_reset_effect in src, "Could not find LaunchedEffect(isPlaying, streamKey)"
src = src.replace(old_reset_effect, new_reset_effect, 1)

# 8. Add Previous (⏮) and Next (⏭) buttons to the center transport controls
old_center_row = """                        if (!resolving && errorMessage == null) {
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalArrangement = Arrangement.spacedBy(22.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {"""

new_center_row = """                        if (!resolving && errorMessage == null) {
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xCC14151F))
                                        .border(2.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                        .clickable {
                                            triggerPreviousTrack()
                                            touchHud()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous Track", tint = Color.White, modifier = Modifier.size(22.dp))
                                }"""

assert old_center_row in src, "Could not find center transport Row"
src = src.replace(old_center_row, new_center_row, 1)

old_fwd_end = """                                    Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(24.dp))
                                }
                            }
                        }"""

new_fwd_end = """                                    Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(24.dp))
                                }

                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xCC14151F))
                                        .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(12.dp))
                                        .clickable {
                                            triggerNextTrack(fromAutoEnd = false)
                                            touchHud()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next Track", tint = Color(0xFFCCFF00), modifier = Modifier.size(22.dp))
                                }
                            }
                        }"""

assert old_fwd_end in src, "Could not find Forward10 closing block"
src = src.replace(old_fwd_end, new_fwd_end, 1)

with open(path, "w", encoding="utf-8") as f:
    f.write(src)
print("Patched YouTubeMusicService.kt successfully: Repeat-One off by default, Previous/Next buttons & Autoplay Up Next added.")
PYEOF

git add "$FILE"
git commit -m "fix(player): disable forced repeat-one, add Prev/Next controls & auto-advance to Up Next"
git push origin main

echo "Done! Rebuild the APK."
