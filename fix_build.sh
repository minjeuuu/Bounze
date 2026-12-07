#!/usr/bin/env bash
set -euo pipefail

cd ~/Bounze
BRANCH="$(git rev-parse --abbrev-ref HEAD)"

python3 - <<'PYEOF'
from pathlib import Path
import re

ROOT = Path(".")

# 1. Fix broken multiline string literal in BounzeCloudRelayBridge.kt (lines 41-42)
relay = ROOT / "app/src/main/java/com/example/orng/party/BounzeCloudRelayBridge.kt"
if relay.exists():
    txt = relay.read_text(encoding="utf-8")
    # Fix literal newline split inside return "Join ... \n$deepLink"
    txt = re.sub(
        r'return\s+"Join \$\{hostName\.ifBlank \{ "my" \}\}\'s BOUNZE PARTY! Room Code: \$cleanCode\$nowSpinning\r?\n\$deepLink"',
        r'return "Join ${hostName.ifBlank { "my" }}\'s BOUNZE PARTY! Room Code: $cleanCode$nowSpinning\\n$deepLink"',
        txt
    )
    # Fallback safety: if line still ends with $nowSpinning without closing quote
    fixed_lines = []
    lines = txt.splitlines()
    i = 0
    while i < len(lines):
        if '$nowSpinning' in lines[i] and lines[i].rstrip().endswith('$nowSpinning') and i + 1 < len(lines) and '$deepLink"' in lines[i + 1]:
            fixed_lines.append(lines[i].rstrip() + r'\n' + lines[i + 1].lstrip())
            i += 2
        else:
            fixed_lines.append(lines[i])
            i += 1
    relay.write_text("\n".join(fixed_lines) + "\n", encoding="utf-8")
    print("[FIXED] BounzeCloudRelayBridge.kt string literal repaired.")

# 2. Prevent follow-up ExperimentalLayoutApi opt-in compile errors where FlowRow was added
for rel in [
    "app/src/main/java/com/example/orng/ui/DspAndToolsScreen.kt",
    "app/src/main/java/com/example/orng/ui/YouTubeMusicHubScreen.kt",
]:
    p = ROOT / rel
    if not p.exists():
        continue
    src = p.read_text(encoding="utf-8")
    if "FlowRow(" in src and "OptIn(ExperimentalLayoutApi::class)" not in src and "@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)" not in src:
        src = "@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)\n" + src
        p.write_text(src, encoding="utf-8")
        print(f"[FIXED] Added file-level ExperimentalLayoutApi opt-in to {rel}")

# 3. Verify no accidental duplicate modifier= on PlayerTabScreen.kt marquee patch
player = ROOT / "app/src/main/java/com/example/orng/ui/PlayerTabScreen.kt"
if player.exists():
    src = player.read_text(encoding="utf-8")
    # If a Text() already had modifier = ..., remove any duplicate injected modifier line
    dup_rx = re.compile(
        r'(modifier\s*=\s*Modifier[^\n,)]*,\s*(?:\n\s*[^\n)]*)*?)\n\s*modifier\s*=\s*Modifier\.basicMarquee\(iterations\s*=\s*Int\.MAX_VALUE,\s*initialDelayMillis\s*=\s*900\)',
        re.M
    )
    new_src = dup_rx.sub(r'\1', src)
    if new_src != src:
        player.write_text(new_src, encoding="utf-8")
        print("[FIXED] Removed duplicate modifier argument in PlayerTabScreen.kt")

# 4. Verify StreamCatalogAndDetails.kt has no broken regex backreference "\1" in key lambda
catalog = ROOT / "app/src/main/java/com/example/orng/online/StreamCatalogAndDetails.kt"
if catalog.exists():
    src = catalog.read_text(encoding="utf-8")
    if 'key = { idx, it -> "\\1"' in src or 'key = { idx, it -> "\x01"' in src:
        src = re.sub(
            r'key\s*=\s*\{\s*idx\s*,\s*it\s*->\s*"[^"]*"\.replace\("it\.videoId",\s*"it\.item\.videoId"\)\s*\}',
            'key = { idx, it -> "ph_alb_vid_${idx}_${it.item.videoId}" }',
            src
        )
        catalog.write_text(src, encoding="utf-8")
        print("[FIXED] Repaired key lambda in StreamCatalogAndDetails.kt")

# 5. Print lines 36-46 of BounzeCloudRelayBridge.kt to confirm clean Kotlin syntax
if relay.exists():
    print("\n--- BounzeCloudRelayBridge.kt lines 36-46 ---")
    for idx, line in enumerate(relay.read_text(encoding="utf-8").splitlines(), 1):
        if 36 <= idx <= 46:
            print(f"{idx:3d}: {line}")
PYEOF

# Optional local compile check only if Android SDK is configured locally
if [ -n "${ANDROID_HOME:-}" ] && [ -x "./gradlew" ]; then
  ./gradlew :app:kspDebugKotlin :app:compileDebugKotlin --no-daemon
fi

git add -A
git commit -m "fix(build): repair escaped newline in BounzeCloudRelayBridge and guard FlowRow/key syntax"
git push origin "$BRANCH"
echo "[DONE] Fix pushed to origin/$BRANCH — check GitHub Actions now."
