#!/data/data/com.termux/files/usr/bin/bash
set -e

if [ ! -d ".git" ]; then
  echo "Error: Run this script inside your ~/Bounze repository folder."
  exit 1
fi

YT_FILE="app/src/main/java/com/example/orng/online/YouTubeMusicService.kt"

git pull --rebase origin main || true

python3 - <<'PYEOF'
import re

path = "app/src/main/java/com/example/orng/online/YouTubeMusicService.kt"
with open(path, "r", encoding="utf-8") as f:
    src = f.read()

# 1. Add playerParams field to InnerTubeClientProfile
old_profile_cls = """    private data class InnerTubeClientProfile(
        val profileKey: String,
        val clientName: String,
        val clientVersion: String,
        val clientIdHeader: String,
        val userAgent: String,
        val extraFields: Map<String, Any> = emptyMap(),
        val thirdPartyEmbedUrl: String? = null
    )"""

new_profile_cls = """    private data class InnerTubeClientProfile(
        val profileKey: String,
        val clientName: String,
        val clientVersion: String,
        val clientIdHeader: String,
        val userAgent: String,
        val extraFields: Map<String, Any> = emptyMap(),
        val thirdPartyEmbedUrl: String? = null,
        val playerParams: String? = null
    )"""

if "val playerParams: String? = null" not in src:
    assert old_profile_cls in src, "Could not find InnerTubeClientProfile"
    src = src.replace(old_profile_cls, new_profile_cls, 1)

# 2. Replace playerProfiles: lead with IOS (2AMB) & ANDROID (2AMB), drop broken ANDROID_VR
profiles_pattern = re.compile(
    r"private val playerProfiles = listOf\(.*?\n    \)",
    re.DOTALL
)

new_profiles = """private val playerProfiles = listOf(
        InnerTubeClientProfile(
            profileKey = "IOS_2AMB",
            clientName = "IOS",
            clientVersion = "20.14.2",
            clientIdHeader = "5",
            userAgent = IOS_YT_UA,
            extraFields = mapOf(
                "deviceMake" to "Apple",
                "deviceModel" to "iPhone16,2",
                "osName" to "iPhone",
                "osVersion" to "18.4.0.22E240"
            ),
            playerParams = "2AMB"
        ),
        InnerTubeClientProfile(
            profileKey = "ANDROID_2AMB",
            clientName = "ANDROID",
            clientVersion = "20.10.38",
            clientIdHeader = "3",
            userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 15; Pixel 9) gzip",
            extraFields = mapOf(
                "deviceMake" to "Google",
                "deviceModel" to "Pixel 9",
                "androidSdkVersion" to 35,
                "osName" to "Android",
                "osVersion" to "15"
            ),
            playerParams = "2AMB"
        ),
        InnerTubeClientProfile(
            profileKey = "TVHTML5_EMBED",
            clientName = "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
            clientVersion = "2.0",
            clientIdHeader = "85",
            userAgent = TV_EMBED_UA,
            thirdPartyEmbedUrl = "https://www.youtube.com/"
        ),
        InnerTubeClientProfile(
            profileKey = "WEB_EMBEDDED",
            clientName = "WEB_EMBEDDED_PLAYER",
            clientVersion = "1.20261101.01.00",
            clientIdHeader = "56",
            userAgent = WEB_EMBED_UA,
            thirdPartyEmbedUrl = "https://www.youtube.com/"
        ),
        InnerTubeClientProfile(
            profileKey = "VISIONOS",
            clientName = "VISIONOS",
            clientVersion = "0.1",
            clientIdHeader = "101",
            userAgent = VISIONOS_YT_UA,
            extraFields = mapOf(
                "deviceMake" to "Apple",
                "deviceModel" to "RealityDevice14,1",
                "osName" to "visionOS",
                "osVersion" to "2.0"
            ),
            playerParams = "2AMB"
        ),
        InnerTubeClientProfile(
            profileKey = "ANDROID_MUSIC",
            clientName = "ANDROID_MUSIC",
            clientVersion = "7.29.52",
            clientIdHeader = "21",
            userAgent = "com.google.android.apps.youtube.music/7.29.52 (Linux; U; Android 14) gzip",
            extraFields = mapOf("androidSdkVersion" to 34, "osName" to "Android", "osVersion" to "14"),
            playerParams = "2AMB"
        )
    )"""

assert profiles_pattern.search(src), "Could not find playerProfiles block"
src = profiles_pattern.sub(new_profiles, src, count=1)

# 3. Inject profile.playerParams into /youtubei/v1/player payload
old_payload = """        val payload = JSONObject()
            .put("videoId", videoId)
            .put("contentCheckOk", true)
            .put("racyCheckOk", true)
            .put("context", contextObj)"""

new_payload = """        val payload = JSONObject()
            .put("videoId", videoId)
            .put("contentCheckOk", true)
            .put("racyCheckOk", true)
            .put("context", contextObj)
        profile.playerParams?.takeIf { it.isNotBlank() }?.let { p ->
            payload.put("params", p)
        }"""

if 'payload.put("params", p)' not in src:
    assert old_payload in src, "Could not find player payload block"
    src = src.replace(old_payload, new_payload, 1)

# 4. Ensure IOS_2AMB prefers HLS manifest for both audio and video
src = src.replace(
    'val preferHlsFirst = hls != null && (clientKey == "IOS" || clientKey == "VISIONOS")',
    'val preferHlsFirst = hls != null && (clientKey.startsWith("IOS") || clientKey == "VISIONOS")'
)
src = src.replace(
    'audioStreamUrl = if (preferHlsFirst && bestAudio == null) hls else bestAudio,',
    'audioStreamUrl = if (preferHlsFirst) hls else bestAudio,'
)

with open(path, "w", encoding="utf-8") as f:
    f.write(src)
print("Patched YouTubeMusicService.kt successfully.")
PYEOF

git add "$YT_FILE"
git commit -m "fix(stream): switch primary InnerTube clients to IOS/ANDROID with params=2AMB & drop 60s-cutoff ANDROID_VR"
git push origin main

echo "Done! Rebuild the APK."
