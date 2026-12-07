package com.example.orng.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.orng.data.TrackEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class ReplaySfxKind {
    FOIL_TEAR,
    SLIDE_POP,
    SHUTTER_SAVE,
    CHIME_FINALE,
    PACK_TAP
}

class ReplaySoundtrackEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var bgmPlayer: ExoPlayer? = null
    private var currentTrackUri: String? = null
    private var fadeJob: Job? = null
    private var muted: Boolean = false

    fun setMuted(isMuted: Boolean) {
        muted = isMuted
        bgmPlayer?.volume = if (muted) 0f else 0.88f
    }

    fun isMuted(): Boolean = muted

    fun setPaused(paused: Boolean) {
        val p = bgmPlayer ?: return
        if (paused) {
            if (p.isPlaying) p.pause()
        } else {
            if (!p.isPlaying && p.mediaItemCount > 0) p.play()
        }
    }

    fun playSlideTrack(track: TrackEntity?, slideIndex: Int) {
        val uriStr = track?.contentUri?.takeIf { it.isNotBlank() } ?: return
        if (uriStr == currentTrackUri && bgmPlayer != null) {
            if (bgmPlayer?.isPlaying == false) bgmPlayer?.play()
            return
        }
        currentTrackUri = uriStr
        val player = bgmPlayer ?: ExoPlayer.Builder(context).build().also {
            it.repeatMode = Player.REPEAT_MODE_ONE
            it.setAudioAttributes(
                androidx.media3.common.AudioAttributes.Builder()
                    .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                    .setContentType(androidx.media3.common.C.CONTENT_TYPE_MUSIC)
                    .build(),
                true
            )
            bgmPlayer = it
        }

        val hookStartMs = when {
            track.durationMs > 75_000L -> ((track.durationMs * 0.34).toLong() + (slideIndex % 3) * 4_500L)
                .coerceIn(18_000L, track.durationMs - 25_000L)
            track.durationMs > 28_000L -> (track.durationMs * 0.25).toLong()
            else -> 0L
        }

        runCatching {
            player.volume = 0f
            player.setMediaItem(MediaItem.fromUri(Uri.parse(uriStr)), hookStartMs)
            player.prepare()
            player.playWhenReady = true
            fadeVolumeTo(if (muted) 0f else 0.88f, durationMs = 520L)
        }
    }

    private fun fadeVolumeTo(target: Float, durationMs: Long) {
        fadeJob?.cancel()
        val p = bgmPlayer ?: return
        fadeJob = scope.launch {
            val start = p.volume
            val steps = 16
            val stepDelay = (durationMs / steps).coerceAtLeast(16L)
            for (i in 1..steps) {
                if (!isActive) break
                val frac = i.toFloat() / steps.toFloat()
                p.volume = (start + (target - start) * frac).coerceIn(0f, 1f)
                delay(stepDelay)
            }
        }
    }

    fun playSfx(kind: ReplaySfxKind) {
        if (muted) return
        scope.launch(Dispatchers.Default) {
            runCatching {
                val sr = 44100
                val samples = synthesizePcm(kind, sr)
                val minBuf = AudioTrack.getMinBufferSize(
                    sr,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(samples.size * 2)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sr)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(samples, 0, samples.size)
                track.play()
                delay((samples.size * 1000L / sr) + 60L)
                track.stop()
                track.release()
            }
        }
    }

    private fun synthesizePcm(kind: ReplaySfxKind, sr: Int): ShortArray {
        val rng = Random(kind.ordinal * 7919 + 31)
        return when (kind) {
            ReplaySfxKind.FOIL_TEAR -> {
                val count = (sr * 0.34f).toInt()
                ShortArray(count) { i ->
                    val t = i.toFloat() / sr
                    val env = sin(PI * (i.toFloat() / count)).toFloat()
                    val noise = (rng.nextFloat() * 2f - 1f) * 0.42f
                    val sweepFreq = 320f + 1650f * (i.toFloat() / count)
                    val tone = sin(2.0 * PI * sweepFreq * t).toFloat() * 0.25f
                    ((noise + tone) * env * 18000f).toInt().coerceIn(-32768, 32767).toShort()
                }
            }
            ReplaySfxKind.SLIDE_POP -> {
                val count = (sr * 0.11f).toInt()
                ShortArray(count) { i ->
                    val t = i.toFloat() / sr
                    val env = exp(-t * 28f)
                    val f = 440f + 420f * (1f - exp(-t * 20f))
                    val s = sin(2.0 * PI * f * t).toFloat() * 0.55f
                    (s * env * 17000f).toInt().coerceIn(-32768, 32767).toShort()
                }
            }
            ReplaySfxKind.SHUTTER_SAVE -> {
                val count = (sr * 0.16f).toInt()
                ShortArray(count) { i ->
                    val t = i.toFloat() / sr
                    val clickA = if (t < 0.03f) (rng.nextFloat() * 2f - 1f) * exp(-t * 95f) else 0f
                    val chime = sin(2.0 * PI * 1046.5 * t).toFloat() * exp(-t * 22f) * 0.42f
                    ((clickA * 0.55f + chime) * 19000f).toInt().coerceIn(-32768, 32767).toShort()
                }
            }
            ReplaySfxKind.CHIME_FINALE -> {
                val count = (sr * 0.45f).toInt()
                val notes = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.50f)
                ShortArray(count) { i ->
                    val t = i.toFloat() / sr
                    var sum = 0f
                    for (idx in notes.indices) {
                        val onset = idx * 0.06f
                        if (t >= onset) {
                            val dt = t - onset
                            sum += sin(2.0 * PI * notes[idx] * dt).toFloat() * exp(-dt * 8.5f) * 0.28f
                        }
                    }
                    (sum * 21000f).toInt().coerceIn(-32768, 32767).toShort()
                }
            }
            ReplaySfxKind.PACK_TAP -> {
                val count = (sr * 0.07f).toInt()
                ShortArray(count) { i ->
                    val t = i.toFloat() / sr
                    val env = exp(-t * 45f)
                    val s = sin(2.0 * PI * 280f * t).toFloat() * 0.6f
                    (s * env * 16500f).toInt().coerceIn(-32768, 32767).toShort()
                }
            }
        }
    }

    fun release() {
        fadeJob?.cancel()
        currentTrackUri = null
        runCatching {
            bgmPlayer?.stop()
            bgmPlayer?.release()
        }
        bgmPlayer = null
    }
}
