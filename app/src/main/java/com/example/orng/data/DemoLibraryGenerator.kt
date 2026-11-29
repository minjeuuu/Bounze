package com.example.orng.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

object DemoLibraryGenerator {

    private data class DemoSpec(
        val id: String,
        val title: String,
        val artist: String,
        val album: String,
        val genre: String,
        val year: Int,
        val bpm: Int,
        val sampleRate: Int,
        val bitDepth: Int,
        val durationSec: Int,
        val seedHex: String,
        val accentHex: String,
        val chords: List<FloatArray>,
        val moodTags: String,
        val linerNotes: String,
        val lrcText: String,
        val isEnhanced: Boolean,
        val translationText: String = ""
    )

    private val specs = listOf(
        DemoSpec(
            id = "demo_lavender_static",
            title = "Lavender Static",
            artist = "Pastel Tape Club",
            album = "Soft Editions Vol. 1",
            genre = "Lo-Fi Pastel",
            year = 2026,
            bpm = 92,
            sampleRate = 48000,
            bitDepth = 24,
            durationSec = 24,
            seedHex = "#D7C5F9",
            accentHex = "#8C72CB",
            chords = listOf(
                floatArrayOf(261.63f, 329.63f, 392.00f, 493.88f), // Cmaj7
                floatArrayOf(220.00f, 261.63f, 329.63f, 392.00f), // Am7
                floatArrayOf(174.61f, 220.00f, 261.63f, 329.63f), // Fmaj7
                floatArrayOf(196.00f, 246.94f, 293.66f, 349.23f)  // G7
            ),
            moodTags = "Chill,Cozy,Late Night",
            linerNotes = "Recorded on a lavender cassette deck at 23:40 with soft felt piano harmonics and warm tape flutter.",
            isEnhanced = true,
            lrcText = """
                [ti:Lavender Static]
                [ar:Pastel Tape Club]
                [00:00.50]<00:00.50>Soft <00:01.20>lavender <00:02.10>glow <00:03.00>across <00:03.80>the <00:04.40>desk
                [00:05.50]<00:05.50>Warm <00:06.30>tape <00:07.10>humming <00:08.10>while <00:08.90>the <00:09.50>night <00:10.10>slows <00:10.90>down
                [00:12.00]<00:12.00>Paper <00:12.80>grids <00:13.60>and <00:14.20>pastel <00:15.10>chords <00:16.00>stay <00:16.80>still
                [00:18.00]<00:18.00>Press <00:18.80>play <00:19.60>and <00:20.30>let <00:21.10>the <00:21.80>static <00:22.70>fade
            """.trimIndent(),
            translationText = """
                [00:00.50]Gentle violet light over the quiet study table
                [00:05.50]Analog warmth spinning softly into midnight
                [00:12.00]Grid notebooks and soft harmonies resting
                [00:18.00]Stay in the groove until the quiet fades
            """.trimIndent()
        ),
        DemoSpec(
            id = "demo_midnight_study",
            title = "Midnight Study Desk",
            artist = "Mochi & Keys",
            album = "Graph Paper Sessions",
            genre = "Ambient Keys",
            year = 2026,
            bpm = 84,
            sampleRate = 44100,
            bitDepth = 16,
            durationSec = 22,
            seedHex = "#B9D8F4",
            accentHex = "#5F83D4",
            chords = listOf(
                floatArrayOf(293.66f, 349.23f, 440.00f, 523.25f), // Dm7
                floatArrayOf(196.00f, 246.94f, 293.66f, 392.00f), // G6
                floatArrayOf(261.63f, 329.63f, 392.00f, 493.88f), // Cmaj7
                floatArrayOf(220.00f, 261.63f, 329.63f, 440.00f)  // Am
            ),
            moodTags = "Study,Focus,Pomodoro",
            linerNotes = "25-minute timer ticking gently beside a steaming mug and graph paper sketches.",
            isEnhanced = false,
            lrcText = """
                [00:00.40]Twenty-five minutes on the tiny desk clock
                [00:05.20]Pencil lines tracing margins on grid paper
                [00:10.40]Rain on the glass, coffee still warm
                [00:15.80]One page turned before the bell chimes
            """.trimIndent()
        ),
        DemoSpec(
            id = "demo_matcha_loop",
            title = "Matcha Latte Loop",
            artist = "Cloud Nine Trio",
            album = "Pastel Pressings",
            genre = "Dream Pop",
            year = 2026,
            bpm = 104,
            sampleRate = 48000,
            bitDepth = 24,
            durationSec = 24,
            seedHex = "#C4E2C1",
            accentHex = "#6D9E72",
            chords = listOf(
                floatArrayOf(349.23f, 440.00f, 523.25f, 659.25f), // Fmaj7
                floatArrayOf(329.63f, 392.00f, 493.88f, 587.33f), // Em7
                floatArrayOf(293.66f, 349.23f, 440.00f, 523.25f), // Dm7
                floatArrayOf(261.63f, 329.63f, 392.00f, 493.88f)  // Cmaj7
            ),
            moodTags = "Morning,Bright,Matcha",
            linerNotes = "Pressed in 24-bit Hi-Res mint vinyl. Crisp electric piano arpeggios and airy brush percussion.",
            isEnhanced = false,
            lrcText = """
                [00:00.60]Morning sun through frosted acrylic shelves
                [00:06.00]Matcha foam swirls in a ceramic cup
                [00:12.00]Spinning green wax at thirty-three RPM
                [00:18.00]Bouncing along to a hundred-four BPM
            """.trimIndent()
        ),
        DemoSpec(
            id = "demo_paper_lantern",
            title = "Paper Lantern Drift",
            artist = "Sora Tape Club",
            album = "Cassette Memories",
            genre = "Dream Ballad",
            year = 2025,
            bpm = 76,
            sampleRate = 44100,
            bitDepth = 16,
            durationSec = 22,
            seedHex = "#FAD4E1",
            accentHex = "#D47696",
            chords = listOf(
                floatArrayOf(246.94f, 293.66f, 369.99f, 440.00f), // Bm7
                floatArrayOf(196.00f, 246.94f, 293.66f, 369.99f), // Gmaj7
                floatArrayOf(293.66f, 369.99f, 440.00f, 554.37f), // Dmaj7
                floatArrayOf(220.00f, 277.18f, 329.63f, 415.30f)  // Amaj7
            ),
            moodTags = "Ballad,Dreamy,Evening",
            linerNotes = "Soft analog pad drifting under starry skies. Ideal for Theater Screensaver mode.",
            isEnhanced = false,
            lrcText = """
                [00:00.50]Lanterns floating above quiet rooftops
                [00:05.80]Slow melodies swaying like paper ribbons
                [00:11.50]Every echo softens into pastel dusk
                [00:17.00]Dreaming with the stars until dawn
            """.trimIndent()
        ),
        DemoSpec(
            id = "demo_citrus_sunset",
            title = "Citrus Tape Sunset",
            artist = "Apricot FM",
            album = "Warm Side B",
            genre = "Pastel Synth",
            year = 2026,
            bpm = 116,
            sampleRate = 48000,
            bitDepth = 24,
            durationSec = 24,
            seedHex = "#FAD1B5",
            accentHex = "#E4845C",
            chords = listOf(
                floatArrayOf(261.63f, 329.63f, 392.00f, 440.00f), // C6
                floatArrayOf(293.66f, 369.99f, 440.00f, 493.88f), // D6
                floatArrayOf(329.63f, 392.00f, 493.88f, 587.33f), // Em7
                floatArrayOf(246.94f, 293.66f, 392.00f, 493.88f)  // G/B
            ),
            moodTags = "Upbeat,Sunset,Warm",
            linerNotes = "Warm tangerine synth leads mastered for the Cassette Deck & iPod Cover Flow.",
            isEnhanced = false,
            lrcText = """
                [00:00.40]Golden hour glowing on the pocket LCD
                [00:05.50]Apricot skies behind the city skyline
                [00:11.00]Click wheel spinning through Side B classics
                [00:17.20]Hold the rhythm till the sunset fades
            """.trimIndent()
        )
    )

    suspend fun ensureInitialized(db: OrngDatabase, context: Context) = withContext(Dispatchers.IO) {
        // Purge any previously seeded fake demo audio tracks, lyrics, playlist links, and generated WAVs
        db.trackDao().deleteDemoTracks()
        db.lyricsDao().deleteDemoLyrics()
        db.playlistDao().deleteDemoPlaylistRefs()
        db.shelfDao().deleteDemoShelfItems()
        val demoDir = File(context.filesDir, "demos")
        if (demoDir.exists()) {
            demoDir.listFiles()?.forEach { runCatching { it.delete() } }
        }

        if (db.shelfDao().getShelvesOnce().isEmpty()) {
            db.shelfDao().upsertShelves(
                listOf(
                    ShelfEntity("shelf_study", "Cozy Study Desk", "Chill", 0),
                    ShelfEntity("shelf_hires", "Hi-Res Pressings", "Hi-Res", 1),
                    ShelfEntity("shelf_favorites", "Nightstand Favorites", "Favorites", 2)
                )
            )
        }

        if (db.shelfDao().getShelfDecorOnce().isEmpty()) {
            db.shelfDao().upsertShelfDecor(
                listOf(
                    ShelfDecorEntity("decor_plant", "potted_plant", "Monstera Sprout", "shelf_study", 0, isUnlocked = true, cost = 0),
                    ShelfDecorEntity("decor_books", "tiny_books", "Pastel Mini Zines", "shelf_study", 1, isUnlocked = true, cost = 0),
                    ShelfDecorEntity("decor_lights", "fairy_lights", "Warm Fairy Lights", "shelf_hires", 0, isUnlocked = true, cost = 0),
                    ShelfDecorEntity("decor_bookends", "cat_bookends", "Mochi Bookends", "shelf_favorites", 0, isUnlocked = true, cost = 0),
                    ShelfDecorEntity("decor_stand", "vinyl_stand", "Vinyl Display Stand", "shelf_study", 2, isUnlocked = true, cost = 0)
                )
            )
        }

        if (db.companionDao().getCompanionOnce() == null) {
            db.companionDao().upsertCompanion(CompanionEntity())
        }

        if (db.customizationDao().getWidgetLayoutsOnce().isEmpty()) {
            db.customizationDao().upsertWidgetLayout(
                WidgetLayoutEntity(
                    id = "widget_default_np",
                    name = "Acid Lime Bento 4x2",
                    widgetType = "NOW_PLAYING",
                    sizePreset = "4x2",
                    themeId = "acid_lime_brutal"
                )
            )
        }
    }

    private fun synthesizeWavFile(file: File, spec: DemoSpec): Pair<List<Float>, List<Long>> {
        val sampleRate = spec.sampleRate
        val channels = 2
        val bitsPerSample = spec.bitDepth
        val bytesPerSample = bitsPerSample / 8
        val totalFrames = sampleRate * spec.durationSec
        val dataByteCount = totalFrames * channels * bytesPerSample

        val peaksBucketCount = 80
        val framesPerBucket = (totalFrames / peaksBucketCount).coerceAtLeast(1)
        val peaks = FloatArray(peaksBucketCount)
        val onsets = mutableListOf<Long>()
        val beatIntervalSec = 60.0 / spec.bpm
        var nextBeatSec = 0.25
        while (nextBeatSec < spec.durationSec - 0.5) {
            onsets.add((nextBeatSec * 1000.0).toLong())
            nextBeatSec += beatIntervalSec
        }

        BufferedOutputStream(FileOutputStream(file), 32768).use { out ->
            // RIFF WAV Header
            out.write("RIFF".toByteArray())
            writeIntLE(out, 36 + dataByteCount)
            out.write("WAVE".toByteArray())
            out.write("fmt ".toByteArray())
            writeIntLE(out, 16)
            writeShortLE(out, 1) // PCM
            writeShortLE(out, channels)
            writeIntLE(out, sampleRate)
            writeIntLE(out, sampleRate * channels * bytesPerSample)
            writeShortLE(out, channels * bytesPerSample)
            writeShortLE(out, bitsPerSample)
            out.write("data".toByteArray())
            writeIntLE(out, dataByteCount)

            val beatSamples = (beatIntervalSec * sampleRate).toInt().coerceAtLeast(1)
            val chordLenSamples = (totalFrames / spec.chords.size).coerceAtLeast(1)

            for (i in 0 until totalFrames) {
                val t = i.toDouble() / sampleRate
                val chordIdx = (i / chordLenSamples).coerceIn(0, spec.chords.lastIndex)
                val chord = spec.chords[chordIdx]
                val beatPos = (i % beatSamples).toDouble() / sampleRate
                val envBeat = exp(-beatPos * 6.5)

                // Soft electric piano chord + melody harmonic
                var pad = 0.0
                for (f in chord) {
                    pad += sin(2.0 * PI * f * t) * 0.14
                    pad += sin(2.0 * PI * (f * 2.0) * t) * 0.04 * envBeat
                }
                val melodyFreq = chord[(i / (beatSamples * 2)) % chord.size] * 2.0
                val melody = sin(2.0 * PI * melodyFreq * t) * 0.16 * exp(-((i % (beatSamples * 2)).toDouble() / sampleRate) * 4.0)

                // Gentle low kick + soft hat tick
                val kick = if (beatPos < 0.12) sin(2.0 * PI * (55.0 + 90.0 * exp(-beatPos * 32.0)) * beatPos) * 0.22 * exp(-beatPos * 18.0) else 0.0
                val subBass = sin(2.0 * PI * (chord[0] * 0.5) * t) * 0.15

                // Fade in/out
                val fadeIn = (t / 0.4).coerceIn(0.0, 1.0)
                val fadeOut = ((spec.durationSec - t) / 0.6).coerceIn(0.0, 1.0)
                val master = fadeIn * fadeOut

                val left = ((pad + melody + kick + subBass + sin(2.0 * PI * 0.3 * t) * 0.02) * master).coerceIn(-0.92, 0.92)
                val right = ((pad * 0.96 + melody * 1.04 + kick + subBass) * master).coerceIn(-0.92, 0.92)

                val bucket = (i / framesPerBucket).coerceIn(0, peaksBucketCount - 1)
                val amp = abs(left).toFloat().coerceAtLeast(abs(right).toFloat())
                if (amp > peaks[bucket]) peaks[bucket] = amp

                if (bitsPerSample == 24) {
                    writeSample24LE(out, (left * 8388607.0).toInt())
                    writeSample24LE(out, (right * 8388607.0).toInt())
                } else {
                    writeShortLE(out, (left * 32767.0).toInt())
                    writeShortLE(out, (right * 32767.0).toInt())
                }
            }
        }
        return peaks.map { it.coerceIn(0.12f, 1f) } to onsets
    }

    private fun generateSyntheticPeaksAndOnsets(durationSec: Int, bpm: Int): Pair<List<Float>, List<Long>> {
        val peaks = List(80) { idx ->
            (0.25f + 0.65f * abs(sin(idx * 0.37f))).coerceIn(0.15f, 1f)
        }
        val onsets = mutableListOf<Long>()
        val stepMs = (60_000.0 / bpm).toLong().coerceAtLeast(250L)
        var t = 250L
        while (t < durationSec * 1000L - 400L) {
            onsets.add(t)
            t += stepMs
        }
        return peaks to onsets
    }

    private fun writeIntLE(out: BufferedOutputStream, v: Int) {
        out.write(v and 0xFF)
        out.write((v shr 8) and 0xFF)
        out.write((v shr 16) and 0xFF)
        out.write((v shr 24) and 0xFF)
    }

    private fun writeShortLE(out: BufferedOutputStream, v: Int) {
        out.write(v and 0xFF)
        out.write((v shr 8) and 0xFF)
    }

    private fun writeSample24LE(out: BufferedOutputStream, v: Int) {
        out.write(v and 0xFF)
        out.write((v shr 8) and 0xFF)
        out.write((v shr 16) and 0xFF)
    }
}
