#!/usr/bin/env bash
# Builds the Mac widgets (macWidgets/) and puts them into a built SimpMusic .app, then signs the app
# again. Run by build-mac.sh before notarizing; works alone on any signed copy of the app:
#
#   scripts/embed-mac-widgets.sh <path to the .app>
#
# The widget extension goes into Contents/PlugIns, the library the app loads it with into
# Contents/Frameworks. MAC_SIGN_IDENTITY picks the certificate, as in build-mac.sh.
set -euo pipefail

app="${1:?usage: scripts/embed-mac-widgets.sh <path to the .app>}"
[[ -d "$app/Contents" ]] || { echo "Not an app bundle: $app" >&2; exit 64; }
app=$(cd "$app" && pwd)
cd "$(dirname "$0")/.."

IDENTITY="${MAC_SIGN_IDENTITY:-Developer ID Application}"
version=$(sed -nE 's/^version-name *= *"(.*)"/\1/p' gradle/libs.versions.toml)
code=$(sed -nE 's/^version-code *= *"(.*)"/\1/p' gradle/libs.versions.toml)
derived=build/mac-widgets-derived
mkdir -p build

echo "==> building the widgets $version ($code)"
xcodebuild -project macWidgets/NhacNheoWidgets.xcodeproj -scheme NhacNheoWidgets -configuration Release \
  -derivedDataPath "$derived" MARKETING_VERSION="$version" CURRENT_PROJECT_VERSION="$code" \
  CODE_SIGNING_ALLOWED=NO build > build/mac-widgets.log 2>&1 \
  || { grep -E "error:|BUILD FAILED" build/mac-widgets.log | head -20 >&2; exit 1; }
products="$derived/Build/Products/Release"

mkdir -p "$app/Contents/PlugIns" "$app/Contents/Frameworks"
appex="$app/Contents/PlugIns/NhacNheoWidgets.appex"
dylib="$app/Contents/Frameworks/libNhacNheoWidgets.dylib"
rm -rf "$appex"
ditto "$products/NhacNheoWidgets.appex" "$appex"
ditto "$products/libNhacNheoWidgets.dylib" "$dylib"
# The debug symbols hold this Mac's folder paths.
xcrun strip -S -x "$dylib" "$appex/Contents/MacOS/NhacNheoWidgets"

# Inner code first, then the app over it, keeping what Conveyor signed the app with. No --deep: it would
# give the extension the app's entitlements.
codesign --force --sign "$IDENTITY" --options runtime --timestamp "$dylib"
codesign --force --sign "$IDENTITY" --options runtime --timestamp \
  --entitlements macWidgets/Widgets/NhacNheoWidgets.entitlements "$appex"

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
codesign -d --entitlements - --xml "$app" > "$work/app.entitlements" 2>/dev/null || true
identifier=$(codesign -dv "$app" 2>&1 | sed -n 's/^Identifier=//p')
[[ -n "$identifier" ]] || { echo "$app is not signed, so there is nothing to sign it like." >&2; exit 1; }
options=(--force --sign "$IDENTITY" --options runtime --timestamp --identifier "$identifier")
[[ -s "$work/app.entitlements" ]] && options+=(--entitlements "$work/app.entitlements")
codesign "${options[@]}" "$app"
codesign --verify --strict --deep "$app"
echo "==> widgets embedded and signed"
