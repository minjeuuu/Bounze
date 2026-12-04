#!/data/data/com.termux/files/usr/bin/bash
set -e

if [ ! -d ".git" ]; then
  echo "Error: Run this script inside your ~/Bounze repository folder."
  exit 1
fi

FILE="app/src/main/java/com/example/orng/lyrics/VocalSyncLyricsEngine.kt"
git pull --rebase origin main || true

python3 - <<'PYEOF'
path = "app/src/main/java/com/example/orng/lyrics/VocalSyncLyricsEngine.kt"
with open(path, "r", encoding="utf-8") as f:
    src = f.read()

# 1. Expand intro baseline buffer from 32 -> 75 frames (~1.2s at 60Hz) so piano intros are learned
src = src.replace(
    "private val introPresenceHistory = FloatRingBuffer(32)",
    "private val introPresenceHistory = FloatRingBuffer(75)"
)

# 2. Require >= 35 frames (~0.6s) of intro baseline + stronger vocal formant jump over piano
old_intro = """            if (positionMs > firstLineMs + 8_000L) {
                introCalibrationDone = true
            } else if (positionMs < (firstLineMs - 20_000L).coerceAtLeast(600L) || introPresenceHistory.size < 10) {
                introPresenceHistory.add(vocalCue)
            } else {
                val mean = introPresenceHistory.mean()
                val stdDev = introPresenceHistory.stdDev(mean).coerceAtLeast(0.010f)
                val adaptiveEntryThresh = max(mean + stdDev * 1.55f, mean * 1.28f + 0.018f).coerceIn(0.038f, 0.34f)

                val isVocalEntryNow = !features.isPercussionDominant &&
                    vocalCue > adaptiveEntryThresh &&
                    features.f2PresenceEnergy > 0.024f &&
                    features.spectralTonality > 0.16f

                if (isVocalEntryNow) {
                    if (candidateVocalStartMs < 0L) candidateVocalStartMs = positionMs
                    sustainedVocalMs += dtMs
                    if (sustainedVocalMs >= 85L) {
                        val delta = firstLineMs - candidateVocalStartMs
                        if (abs(delta) in 80L..20_000L) {
                            lockedGlobalOffsetMs = delta.coerceIn(-15_000L, 20_000L)
                            isLocked = true
                        }
                        introCalibrationDone = true
                    }
                } else {
                    sustainedVocalMs = (sustainedVocalMs - dtMs * 2L).coerceAtLeast(0L)
                    if (sustainedVocalMs == 0L) {
                        candidateVocalStartMs = -1L
                        introPresenceHistory.add(vocalCue)
                    }
                }
            }"""

new_intro = """            if (positionMs > firstLineMs + 10_000L) {
                introCalibrationDone = true
            } else if (positionMs < (firstLineMs - 20_000L).coerceAtLeast(1_200L) || introPresenceHistory.size < 35) {
                introPresenceHistory.add(vocalCue)
            } else {
                val mean = introPresenceHistory.mean()
                val stdDev = introPresenceHistory.stdDev(mean).coerceAtLeast(0.012f)
                val adaptiveEntryThresh = max(mean + stdDev * 1.85f, mean * 1.45f + 0.026f).coerceIn(0.055f, 0.42f)

                val isVocalEntryNow = !features.isPercussionDominant &&
                    vocalCue > adaptiveEntryThresh &&
                    features.f2PresenceEnergy > 0.035f &&
                    features.harmonicClarity > 0.18f &&
                    features.spectralTonality > 0.18f

                if (isVocalEntryNow) {
                    if (candidateVocalStartMs < 0L) candidateVocalStartMs = positionMs
                    sustainedVocalMs += dtMs
                    if (sustainedVocalMs >= 120L) {
                        val delta = firstLineMs - candidateVocalStartMs
                        if (abs(delta) in 120L..20_000L) {
                            lockedGlobalOffsetMs = delta.coerceIn(-15_000L, 20_000L)
                            isLocked = true
                        }
                        introCalibrationDone = true
                    }
                } else {
                    sustainedVocalMs = (sustainedVocalMs - dtMs * 2L).coerceAtLeast(0L)
                    if (sustainedVocalMs == 0L) {
                        candidateVocalStartMs = -1L
                        introPresenceHistory.add(vocalCue)
                    }
                }
            }"""

assert old_intro in src, "Could not find intro calibration block in VocalSyncLyricsEngine.kt"
src = src.replace(old_intro, new_intro, 1)

with open(path, "w", encoding="utf-8") as f:
    f.write(src)
print("Patched VocalSyncLyricsEngine.kt successfully.")
PYEOF

git add "$FILE"
git commit -m "fix(lyrics): harden intro vocal-entry baseline to auto-correct 6s+ late LRC files"
git push origin main
echo "Done! Rebuild the APK and make sure the Sync pill is turned ON."
