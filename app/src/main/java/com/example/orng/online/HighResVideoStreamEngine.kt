package com.example.orng.online

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.trackselection.AdaptiveTrackSelection
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

enum class VideoQualityPreference(val id: String, val label: String, val maxHeightPx: Int) {
    AUTO_MAX("auto_max", "MAX HD", 2160),
    UHD_4K("2160p", "4K UHD", 2160),
    QHD_1440("1440p", "1440p QHD", 1440),
    FHD_1080("1080p", "1080p FHD", 1080),
    HD_720("720p", "720p HD", 720),
    SD_480("480p", "480p", 480);

    companion object {
        fun byId(id: String): VideoQualityPreference =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: AUTO_MAX
    }
}

data class AdaptiveVideoVariant(
    val itag: Int,
    val url: String,
    val width: Int,
    val height: Int,
    val fps: Int,
    val bitrate: Int,
    val mimeType: String,
    val codecLabel: String,
    val qualityLabel: String
)

data class AdaptiveAudioVariant(
    val itag: Int,
    val url: String,
    val bitrate: Int,
    val mimeType: String,
    val sampleRateHz: Int
)

data class HighResVideoPackage(
    val videoId: String,
    val userAgent: String,
    val hlsManifestUrl: String?,
    val videoVariants: List<AdaptiveVideoVariant>,
    val audioVariants: List<AdaptiveAudioVariant>,
    val muxedFallbackUrl: String?
) {
    val bestHeightPx: Int
        get() = videoVariants.maxOfOrNull { it.height } ?: if (!hlsManifestUrl.isNullOrBlank()) 1080 else 360

    val bestQualityBadge: String
        get() {
            val top = videoVariants.maxByOrNull { it.height * 100 + it.fps }
            return when {
                top != null && top.height >= 2160 -> "4K${if (top.fps >= 50) "60" else ""}"
                top != null && top.height >= 1440 -> "1440p${if (top.fps >= 50) "60" else ""}"
                top != null && top.height >= 1080 -> "1080p${if (top.fps >= 50) "60" else ""}"
                top != null && top.height >= 720 -> "720p${if (top.fps >= 50) "60" else ""}"
                !hlsManifestUrl.isNullOrBlank() -> "HD HLS"
                else -> "360p"
            }
        }
}

/**
 * High-Resolution (720p / 1080p60 / 1440p / 4K) Video Stream Engine for BOUNZE!:
 * - Extracts all adaptive video-only (`H.264 / VP9 / AV1`) and audio-only (`AAC / Opus`)
 *   variants from InnerTube `/youtubei/v1/player` JSON.
 * - Registers per-URL User-Agent bindings in [StreamUserAgentRegistry] so every HD chunk
 *   passes `googlevideo.com` verification cleanly.
 * - Builds a Media3 [MergingMediaSource] pairing the chosen HD/4K video stream with the
 *   highest-bitrate audio stream, or an instant-max-bitrate [HlsMediaSource] when HLS is used.
 */
@OptIn(UnstableApi::class)
object HighResVideoStreamEngine {

    /**
     * Parses `streamingData` from an InnerTube `/player` JSON response into all available
     * HD/4K video variants, high-bitrate audio variants, and HLS manifest URL.
     */
    fun extractFromPlayerJson(
        videoId: String,
        playerJson: JSONObject,
        userAgent: String
    ): HighResVideoPackage {
        val streamingData = playerJson.optJSONObject("streamingData")
            ?: return HighResVideoPackage(videoId, userAgent, null, emptyList(), emptyList(), null)

        val hlsUrl = streamingData.optString("hlsManifestUrl").trim().takeIf { it.startsWith("http") }
        if (hlsUrl != null) {
            StreamUserAgentRegistry.register(hlsUrl, userAgent)
            StreamUrlRefreshRegistry.registerVideoId(hlsUrl, videoId)
        }

        val adaptive = streamingData.optJSONArray("adaptiveFormats") ?: JSONArray()
        val videoList = mutableListOf<AdaptiveVideoVariant>()
        val audioList = mutableListOf<AdaptiveAudioVariant>()

        for (i in 0 until adaptive.length()) {
            val obj = adaptive.optJSONObject(i) ?: continue
            val url = obj.optString("url").trim()
            if (!url.startsWith("http")) continue

            val mime = obj.optString("mimeType").trim()
            val itag = obj.optInt("itag", 0)
            val bitrate = obj.optInt("bitrate", 0)

            StreamUserAgentRegistry.register(url, userAgent)
            StreamUrlRefreshRegistry.registerVideoId(url, videoId)

            if (mime.startsWith("video/", ignoreCase = true)) {
                val width = obj.optInt("width", 0)
                val height = obj.optInt("height", 0)
                val fps = obj.optInt("fps", 30).coerceAtLeast(24)
                if (height < 240) continue

                val codec = when {
                    mime.contains("avc1", ignoreCase = true) -> "H.264"
                    mime.contains("vp9", ignoreCase = true) || mime.contains("vp09", ignoreCase = true) -> "VP9"
                    mime.contains("av01", ignoreCase = true) -> "AV1"
                    else -> "VIDEO"
                }
                val label = obj.optString("qualityLabel").trim().ifBlank {
                    "${height}p${if (fps >= 50) fps.toString() else ""}"
                }

                videoList.add(
                    AdaptiveVideoVariant(
                        itag = itag,
                        url = url,
                        width = width,
                        height = height,
                        fps = fps,
                        bitrate = bitrate,
                        mimeType = mime.substringBefore(';'),
                        codecLabel = codec,
                        qualityLabel = label
                    )
                )
            } else if (mime.startsWith("audio/", ignoreCase = true)) {
                val sampleRate = obj.optString("audioSampleRate").toIntOrNull() ?: 48000
                audioList.add(
                    AdaptiveAudioVariant(
                        itag = itag,
                        url = url,
                        bitrate = bitrate,
                        mimeType = mime.substringBefore(';'),
                        sampleRateHz = sampleRate
                    )
                )
            }
        }

        // Muxed fallback (360p itag 18) only used if both adaptive and HLS are missing
        val formats = streamingData.optJSONArray("formats") ?: JSONArray()
        var muxedUrl: String? = null
        var bestMuxedHeight = -1
        for (i in 0 until formats.length()) {
            val obj = formats.optJSONObject(i) ?: continue
            val url = obj.optString("url").trim()
            val h = obj.optInt("height", 0)
            if (url.startsWith("http") && h >= bestMuxedHeight) {
                bestMuxedHeight = h
                muxedUrl = url
            }
        }
        if (muxedUrl != null) {
            StreamUserAgentRegistry.register(muxedUrl, userAgent)
            StreamUrlRefreshRegistry.registerVideoId(muxedUrl, videoId)
        }

        val sortedVideos = videoList.sortedWith(
            compareByDescending<AdaptiveVideoVariant> { it.height }
                .thenByDescending { it.fps }
                .thenByDescending { codecHardwarePriority(it.codecLabel) }
                .thenByDescending { it.bitrate }
        )
        val sortedAudios = audioList.sortedWith(
            compareByDescending<AdaptiveAudioVariant> { if (it.mimeType.contains("mp4", true)) 1 else 0 }
                .thenByDescending { it.bitrate }
        )

        return HighResVideoPackage(
            videoId = videoId,
            userAgent = userAgent,
            hlsManifestUrl = hlsUrl,
            videoVariants = sortedVideos,
            audioVariants = sortedAudios,
            muxedFallbackUrl = muxedUrl
        )
    }

    /**
     * Picks the best adaptive video variant under [preference], preferring hardware-decoded
     * H.264/VP9 at 1080p60/1440p/4K for zero frame drops on Android.
     */
    fun selectVideoVariant(
        pkg: HighResVideoPackage,
        preference: VideoQualityPreference = VideoQualityPreference.AUTO_MAX
    ): AdaptiveVideoVariant? {
        if (pkg.videoVariants.isEmpty()) return null
        val capHeight = preference.maxHeightPx
        val underCap = pkg.videoVariants.filter { it.height <= capHeight }
        return underCap.firstOrNull() ?: pkg.videoVariants.last()
    }

    fun selectBestAudioVariant(pkg: HighResVideoPackage): AdaptiveAudioVariant? =
        pkg.audioVariants.firstOrNull()

    /**
     * Builds the highest-resolution Media3 [MediaSource] for ExoPlayer:
     * 1. **Adaptive HD/4K `MergingMediaSource`** (instant 1080p/1440p/4K from frame 1, zero ABR ramp-up)
     * 2. **HLS `HlsMediaSource`** (when `IOS_2AMB` provides an adaptive HLS manifest with 1080p+ variants)
     * 3. **Progressive fallback** (if only a muxed stream exists)
     */
    fun buildHighResMediaSource(
        pkg: HighResVideoPackage,
        dataSourceFactory: DataSource.Factory,
        preference: VideoQualityPreference = VideoQualityPreference.AUTO_MAX
    ): MediaSource? {
        val chosenVideo = selectVideoVariant(pkg, preference)
        val chosenAudio = selectBestAudioVariant(pkg)

        // Priority 1: Adaptive MergingMediaSource for ANY resolution (480p / 720p / 1080p60 / 1440p / 4K)
        // Always merges chosenVideo + chosenAudio so selecting 480p or lower NEVER produces silent video!
        if (chosenVideo != null && chosenAudio != null) {
            val videoItem = MediaItem.Builder()
                .setUri(Uri.parse(chosenVideo.url))
                .setMimeType(chosenVideo.mimeType)
                .build()
            val audioItem = MediaItem.Builder()
                .setUri(Uri.parse(chosenAudio.url))
                .setMimeType(chosenAudio.mimeType)
                .build()

            val videoSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                .createMediaSource(videoItem)
            val audioSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                .createMediaSource(audioItem)

            return MergingMediaSource(
                /* adjustPeriodTimeOffsets = */ true,
                /* clipDurations = */ true,
                videoSource,
                audioSource
            )
        }

        // Priority 2: Adaptive HLS manifest (IOS_2AMB 720p/1080p)
        if (!pkg.hlsManifestUrl.isNullOrBlank()) {
            val hlsItem = MediaItem.Builder()
                .setUri(Uri.parse(pkg.hlsManifestUrl))
                .setMimeType(MimeTypes.APPLICATION_M3U8)
                .build()
            return HlsMediaSource.Factory(dataSourceFactory)
                .setAllowChunklessPreparation(true)
                .createMediaSource(hlsItem)
        }

        // Priority 3: Muxed progressive fallback (prefer muxed with audio before video-only)
        val fallbackUrl = pkg.muxedFallbackUrl ?: chosenVideo?.url ?: return null
        return ProgressiveMediaSource.Factory(dataSourceFactory)
            .createMediaSource(MediaItem.fromUri(fallbackUrl))
    }

    /**
     * Creates a [DefaultTrackSelector] tuned for immediate HD/4K playback on HLS & DASH
     * streams (forces highest supported resolution/bitrate instead of starting at 360p).
     */
    fun buildHighResTrackSelector(
        context: Context,
        preference: VideoQualityPreference = VideoQualityPreference.AUTO_MAX
    ): DefaultTrackSelector {
        val maxH = preference.maxHeightPx.coerceIn(480, 2160)
        val maxW = when {
            maxH >= 2160 -> 3840
            maxH >= 1440 -> 2560
            maxH >= 1080 -> 1920
            maxH >= 720 -> 1280
            else -> 854
        }

        val adaptiveFactory = AdaptiveTrackSelection.Factory(
            /* minDurationForQualityIncreaseMs = */ 1_500,
            /* maxDurationForQualityDecreaseMs = */ 12_000,
            /* minDurationToRetainAfterDiscardMs = */ 10_000,
            /* bandwidthFraction = */ 0.85f
        )

        return DefaultTrackSelector(context, adaptiveFactory).apply {
            val builder = buildUponParameters()
                .setMaxVideoSize(maxW, maxH)
                .setForceHighestSupportedBitrate(preference == VideoQualityPreference.AUTO_MAX || maxH >= 1080)
                .setPreferredVideoMimeTypes(
                    MimeTypes.VIDEO_H264,
                    MimeTypes.VIDEO_VP9,
                    MimeTypes.VIDEO_AV1
                )
                .setPreferredAudioMimeTypes(
                    MimeTypes.AUDIO_AAC,
                    MimeTypes.AUDIO_OPUS
                )
                .setAllowVideoMixedMimeTypeAdaptiveness(true)
                .setAllowAudioMixedMimeTypeAdaptiveness(true)
                .setExceedVideoConstraintsIfNecessary(true)
            if (maxH >= 720) {
                builder.setMinVideoSize(1280, 720)
            }
            parameters = builder.build()
        }
                .setExceedRendererCapabilitiesIfNecessary(false)
                .build()
        }
    }

    private fun codecHardwarePriority(codecLabel: String): Int = when (codecLabel.uppercase(Locale.US)) {
        "H.264" -> 3
        "VP9" -> 2
        "AV1" -> 1
        else -> 0
    }
}
