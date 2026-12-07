#!/usr/bin/env bash
# Builds SimpMusic for Windows as one setup.exe, on a Windows PC (Git Bash), with Inno Setup 6.
#
#   scripts/build-windows-setup.sh             build/windows/SimpMusic-<version>-setup.exe
#   scripts/build-windows-setup.sh --publish   also puts it on the download site as "windows-setup"
#
# Needs mpv-natives/windows-x64 staged (:composeApp:mpvSetupAll -PmpvSlices=windows-x64) and, to
# publish, `npx wrangler login` done once on this PC.
set -euo pipefail
cd "$(dirname "$0")/.."

version=$(sed -n 's/^version-name = "\(.*\)"/\1/p' gradle/libs.versions.toml)
iscc="${ISCC:-}"
for candidate in "$LOCALAPPDATA/Programs/Inno Setup 6/ISCC.exe" "/c/Program Files (x86)/Inno Setup 6/ISCC.exe" "/c/Program Files/Inno Setup 6/ISCC.exe"; do
  [[ -z "$iscc" && -f "$candidate" ]] && iscc="$candidate"
done
if [[ -z "$iscc" ]]; then
  echo "Inno Setup 6 was not found. Install it (https://jrsoftware.org/isdl.php) or set ISCC to ISCC.exe." >&2
  exit 1
fi
if [[ ! -f mpv-natives/windows-x64/libmpv-2.dll ]]; then
  echo "mpv-natives/windows-x64/libmpv-2.dll is missing. Run ./gradlew :composeApp:mpvSetupAll -PmpvSlices=windows-x64 first." >&2
  exit 1
fi

./gradlew :desktopApp:createReleaseDistributable
# Git Bash would rewrite the /D switch into a path.
MSYS_NO_PATHCONV=1 "$iscc" "/DAppVersion=$version" 'desktopApp\installer\simpmusic.iss'
setup="build/windows/SimpMusic-$version-setup.exe"
echo "Built $setup"

if [[ "${1:-}" == "--publish" ]]; then
  node scripts/download-site/publish.mjs --version "$version" "windows-setup=$setup"
fi
