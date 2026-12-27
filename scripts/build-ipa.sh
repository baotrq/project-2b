#!/usr/bin/env bash
# Builds the unsigned IPA that people sign with their own Apple ID, into build/ios/.
#
#   scripts/build-ipa.sh             # build and package
#   scripts/build-ipa.sh --publish   # then onto the download site (needs `npx wrangler login` once)
#
# Built without any signing, so no certificate, team or provisioning profile (which lists the
# registered phones) goes in. Debug symbols are stripped, as they hold this Mac's folder paths.
# The empty ad-hoc entitlements are what lets Feather and friends install over an older copy
# (see .github/workflows/ios-ipa.yml).
set -euo pipefail
cd "$(dirname "$0")/.."

version=$(sed -nE 's/^version-name *= *"(.*)"/\1/p' gradle/libs.versions.toml)
derived=build/ios-ipa-derived
out=build/ios
ipa="$out/NhacNheo-$version-unsigned.ipa"
mkdir -p build "$out"

# IPA_APP=<path to a Release .app> packages that one instead of building.
source_app="${IPA_APP:-}"
if [[ -z "$source_app" ]]; then
  xcodebuild -project iosApp/SimpMusic.xcodeproj -scheme SimpMusic -configuration Release \
    -destination 'generic/platform=iOS' -derivedDataPath "$derived" \
    CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO CODE_SIGN_IDENTITY="" \
    build > build/ios-ipa.log 2>&1 \
    || { grep -E "error:|^e: |BUILD FAILED" build/ios-ipa.log | head -20 >&2; exit 1; }
  source_app="$derived/Build/Products/Release-iphoneos/SimpMusic.app"
fi

rm -rf "$out/Payload" "$ipa"
mkdir -p "$out/Payload"
app="$out/Payload/SimpMusic.app"
ditto "$source_app" "$app"
extension="$app/PlugIns/SimpMusicWidgets.appex"
[[ -d "$extension" ]] || { echo "No widget extension in the app" >&2; exit 1; }
rm -rf "$app/embedded.mobileprovision" "$app/_CodeSignature" "$app"/Frameworks/*.framework/_CodeSignature \
  "$extension/embedded.mobileprovision" "$extension/_CodeSignature"

for binary in "$app/SimpMusic" "$app"/Frameworks/*.framework "$extension/SimpMusicWidgets"; do
  [[ -d "$binary" ]] && binary="$binary/$(basename "$binary" .framework)"
  codesign --remove-signature "$binary" 2>/dev/null || true
  xcrun strip -S -x "$binary" 2>/dev/null
done

printf '%s\n' '<?xml version="1.0" encoding="UTF-8"?>' \
  '<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">' \
  '<plist version="1.0"><dict/></plist>' > "$out/empty.entitlements"
# Inner code first. The extension takes the same empty entitlements as the app: no capability anywhere.
for framework in "$app"/Frameworks/*.framework; do codesign --force --sign - "$framework"; done
codesign --force --sign - --entitlements "$out/empty.entitlements" "$extension"
codesign --force --sign - --entitlements "$out/empty.entitlements" "$app"
codesign --verify --deep --strict "$app"

# Nothing that names this Mac's user, or whoever's signing certificates are on it.
identities=$(security find-identity -v -p codesigning | grep -oE '"[^"]+"' | tr -d '"' || true)
{
  echo "$HOME/"
  git config user.email || true
  grep -oE '[[:alnum:]._+-]+@[[:alnum:].-]+' <<< "$identities" || true
  grep -oE '\([A-Z0-9]{10}\)' <<< "$identities" | tr -d '()' || true
} | grep -v '^$' | sort -u > "$out/private.txt"
if found=$(grep -rlaFf "$out/private.txt" "$app"); then
  echo "Personal details are still in these files, so no IPA was made:" >&2
  echo "$found" >&2
  exit 1
fi
rm "$out/private.txt"

(cd "$out" && zip -qry "$(basename "$ipa")" Payload)
unzip -tq "$ipa"
ls -lh "$ipa"

if [[ "${1:-}" == --publish ]]; then
  node scripts/download-site/publish.mjs --version "$version" "ios=$ipa"
fi
