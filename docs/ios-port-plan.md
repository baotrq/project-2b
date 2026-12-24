# iOS port: feasibility and plan

Written 2026-12-06 on Windows from reading the code; nothing here has been compiled for iOS.
It is the brief for the agent on the Mac, which can build Kotlin/Native and run on a simulator and an iPhone.

**Verdict: feasible.** Every library the app uses ships iOS artifacts except three that are easy to
replace, and the YouTube cipher engine is already common code. The work is a player backend, an
iOS stream extractor, ~35 `expect` files and 17 JVM-only files in `composeApp/commonMain`.

Distribution is a sideloaded IPA, as ZYX does it (see the end).

## What exists today

- **`core` declares iOS targets but has probably never compiled for them.** `kotlinYtmusicScraper`'s
  commonMain imports `java.security.MessageDigest` and `java.time.Instant`
  (`extension/StringExt.kt`, `utils/Utils.kt`), which cannot compile for iOS. Expect more of this.
  The first compile on the Mac is the real inventory.
- `core/data/src/iosMain` has the Room builder, DataStore and file system, but
  `ExpectMediaHandler.ios.kt` is `TODO("Not yet implemented")` and `Loader.ios.kt` binds nothing.
- `kotlinYtmusicScraper/src/iosMain/.../Extractor.ios.kt` returns no URLs, so nothing can play.
- `Ytmusic.ios.kt` has `getCountry()` and `getLanguage()` swapped (country returns `languageCode`).
- `composeApp` has its iOS targets commented out (`composeApp/build.gradle.kts:61-69`). `iosMain`
  holds only `MainViewController` (`ComposeUIViewController { App() }`), `getPlatform` and one stub.
- There is no Xcode project in the repo.

## Dependencies (checked on Maven Central at the pinned versions)

Publish iOS artifacts, so they need no change: Compose 1.12.2, material3 1.12.0-alpha03, adaptive,
navigation-compose 2.9.2, lifecycle 2.11.0, Koin 4.2.2 (core/compose/viewmodel), Room 2.8.5,
sqlite-bundled 2.7.1, DataStore 1.3.0, paging-compose 3.5.3, Coil 3.6.3 (core), kmpalette 3.1.0,
materialkolor 5.0.1, haze 2.0.1 (all three), Kyant backdrop 2.0.1 and shapes 1.2.1, cmptoast 1.0.71,
markdown renderer 0.46.0, aboutlibraries 15.3.0, kermit-io 2.2.0, ksoup 0.6.0, gemini-kotlin 4.2.0,
**quickjs-kt 1.0.15**, Ktor 3.6.0 (CIO and Darwin).

Must change in `composeApp/commonMain.dependencies`:

| Dependency | Problem | Fix |
|---|---|---|
| `coil-network-okhttp` | JVM/Android only | `coil-network-ktor3` in commonMain, or okhttp in android/jvm and ktor3 in iosMain |
| `zxing-core` | JVM library (QR drawing, `ui/component/QrCode.kt`) | move to jvm/android source sets, `expect` the QR bitmap, or use a KMP QR library |
| `commons-io` | JVM library, in the top-level `dependencies {}` block | move to jvm/android |

Not available on iOS, so leave it out: PipePipe/BravePipe (JVM jars), ffmpeg-kit, CameraX,
media3, libmpv, Cast, Wear and `loginSync` (Android + JVM only).

## Blockers in `composeApp/commonMain`

### 17 files import JVM-only APIs

| Area | Files | Replacement |
|---|---|---|
| Crypto, Base64, random | `playbacksync/SettingsSync.kt`, `PlaybackSyncSetup.kt`, `SetupHandoff.kt` | `kotlin.io.encoding.Base64`, `kotlin.random`/`SecureRandom` expect, a KMP SHA-256 + AES-GCM (or expect over CryptoKit/CommonCrypto) |
| Raw sockets | `playbacksync/SetupHandoff.kt`, `utils/ProxyCheck.kt` | Android/JVM only for now: put them behind an expect that returns "unsupported" on iOS |
| `java.io.File` | `extension/AllExt.kt`, `utils/CustomLyrics.kt`, `ui/screen/other/AppLogFiles.kt`, `viewModel/SharedViewModel.kt` | okio `FileSystem.SYSTEM` (okio is already a dependency) |
| `java.text.Normalizer` (accent folding) | `SettingItem.kt`, `SettingChoiceDialog.kt`, `SearchViewModel.kt` | expect: `NSString.decomposedStringWithCanonicalMapping` on iOS |
| `java.text.Bidi` | `LyricsView.kt`, `LyricText.kt` | expect; on iOS a strong-character scan is enough for line direction |
| `java.time` | `SettingScreen.kt` | kotlinx-datetime |
| `java.util.UUID` | `utils/NetworkFirstInterceptor.kt` | `kotlin.uuid.Uuid` |
| `ConcurrentHashMap` | `lyricsfix/LyricsFixes.kt` | a Mutex-guarded map |
| `Locale`, `TimeUnit` | `extension/AllExt.kt`, `SettingChoiceDialog.kt` | plain Kotlin |
| zxing | `ui/component/QrCode.kt` | see the dependency table |

Also 14 calls to `System.currentTimeMillis()`/`System.getProperty`/`String.format`, used in
`App.kt`, `Platform.kt`, `PlaybackSync.kt`, `SettingsSync.kt`, `SongLyricsSync.kt`, `Donate.kt`,
`ModalBottomSheet.kt:2486`, `CustomLyrics.kt`, `NetworkFirstInterceptor.kt`, `PodcastViewModel.kt` and
`SharedViewModel.kt`. Use `Clock.System.now().toEpochMilliseconds()`, an expect for the OS name, and
manual zero-padding or a small formatter.

### ~35 `expect` files with no iOS actual

`Platform.kt`, `carmode/ImageContext.kt`, `extension/UIExt.kt`, `LiquidGlassAppBottomNavigationBar.kt`,
`FullscreenPlayer.kt`, `SettingsViewModel.kt`, and every file in `expect/` and `expect/ui/`:
CopyToClipboard, FolderPath, NetworkState, OpenUrl, Orientation, ShareImage, UnmeteredNetwork,
Bitmap, CastButton, Cookies, DesktopModeScale, DeviceVolumeController, FilePicker, ImageIo,
LedStripSettings, LibrarySync, LocalNetworkPermission, LoginSync, MediaPlayerView, OpenEq,
PhotoPicker, PlatformBlur, PlatformColorScheme, PlaybackSyncScan, SaveImagePermission, Scrollbar,
ShellWindowInsets, SongRecognition, WindowTitleBar.

For milestone 1, most can be no-ops or "unsupported". The ones that need real work: OpenUrl
(`UIApplication.openURL`), CopyToClipboard (`UIPasteboard`), FolderPath (`NSDocumentDirectory`),
NetworkState (`NWPathMonitor`), Bitmap/ImageIo (Skia `Image.makeFromEncoded`), ShareImage
(`UIActivityViewController`) and MediaPlayerView (canvas/video; may stay empty at first).

## The two real pieces of work

### 1. Getting a stream URL on iOS

Android and Desktop get URLs from PipePipe/BravePipe through `Extractor.newPipePlayer`, and those
are JVM jars. But `FaradayCipherEngine` (`kotlinYtmusicScraper/.../cipher/`, commonMain, QuickJS)
already exposes `playerInfo()` and `decode(playerId, signatures, nParameters)`. So the iOS
extractor can do the work itself:

1. Get the player id and `signatureTimestamp` from `FaradayCipherEngine.playerInfo()`.
2. Request `player` with the IOS client (`YouTubeClient.IOS` exists; ZYX tries IOS first, then
   ANDROID, TV, WEB_REMIX, WEB), sending that `signatureTimestamp`.
3. Keep **AAC formats only** (itag 140, plus 141 for Premium). AVPlayer cannot play Opus/WebM.
4. Split each `signatureCipher` into `s` / `sp` / `url`, collect the `n` parameters, call
   `decode()`, and rebuild the URLs.
5. HEAD-check one URL, as `headCheckRandomStream` does, and on a 403 `invalidate()` the engine and
   try the next client.

The QuickJS engine needs a thread with a large stack (the JVM uses 32 MB, `maxStackSize` 8 MB).
On iOS use an `NSThread` with `stackSize` set, wrapped as a `CoroutineDispatcher`. A stack overrun
in QuickJS is a crash, not an exception.

### 2. The player

`MediaPlayerInterface` (`domain/.../player/MediaPlayerInterface.kt`, 57 members) needs an
`AVPlayer` implementation. Milestone 1 needs: playlist window, play/pause/seek/next/prev,
position/duration/state callbacks, volume, and gapless track changes (`AVQueuePlayer`). Leave
crossfade, the equalizer, delay, reverb, 8D, speed/pitch and the waveform as default no-ops. Do
them later with `AVAudioEngine`, not AVPlayer.

Required for background playback: `AVAudioSession` category `.playback`, the `audio` background
mode in Info.plist, `MPNowPlayingInfoCenter` and `MPRemoteCommandCenter` for the lock screen.

**Reuse the desktop handler.** `JvmMediaPlayerHandlerImpl` (`data/src/jvmMain/.../mediaservice/`,
3,337 lines) is queue, history, SponsorBlock, scrobbling and position logic over
`MediaPlayerInterface`. Its only desktop parts are NowPlayingCenter (`NPYC`, the system media
controls), `java.util.concurrent.atomic` and `System.nanoTime()`/`getProperty`. Suggested approach:
add an intermediate source set shared by jvm and ios (`jvmAndIosMain`), move the handler there,
put the system media controls behind an interface (NPYC on JVM, MPNowPlayingInfoCenter on iOS),
and replace the atomics with `kotlin.concurrent.atomics`. Copying it into iosMain also works but
doubles every future fix.

## Milestone 1 (definition of done)

On a real iPhone, from a sideloaded IPA: open the app, browse Home, search, play a song, keep
playing with the screen locked, control it from the lock screen, see lyrics, like a song.
Signed in or not.

Out of scope for milestone 1: downloads and offline, crossfade/EQ/effects, Cast, video and canvas,
Login Sync, Library sync, playback sync (Cloudflare Worker), Shazam, widgets, Wear, Car mode, LED.

## Order of work on the Mac

1. `git submodule update --init` (`core` is empty otherwise).
2. Compile `core` alone for the simulator, module by module, and fix what breaks:
   `./gradlew :common:compileKotlinIosSimulatorArm64`, then `:domain`, `:ktorExt`,
   `:kotlinYtmusicScraper`, `:spotify`, `:lyricsService`, `:aiService`, `:autoEqService`, `:kizzy`,
   `:listenTogether`, `:lastfm`, `:data`. `data` depends on `loginSync` (Android + JVM only):
   move that dependency to the android/jvm source sets.
3. Re-enable `iosArm64()` + `iosSimulatorArm64()` in `composeApp`, apply the dependency table,
   and work through the JVM-only files and the missing actuals until it links.
4. Add a minimal Xcode project (`iosApp/`, SwiftUI `App` hosting `MainViewController()` in a
   `UIViewControllerRepresentable`, the framework built by a Gradle run-script phase). Turn on
   Background Modes → Audio. Bundle id: pick a new one; do not reuse `com.maxrave.simpmusic` signing.
5. Boot it on the simulator with a stub player and check that Home loads.
6. iOS extractor (above). Verify that a URL plays with a bare `AVPlayer`, then in the app.
7. AVPlayer `MediaPlayerInterface` + the shared handler + lock-screen controls. Test on the
   iPhone with the screen locked for at least 5 minutes. YouTube sometimes cuts a stream off
   ~30 s in, which a short test misses.
8. CI: unsigned IPA (below).

## Building and shipping the IPA

As ZYX does (`henrywizzrd/zyx`, `.github/workflows/build-test-apps.yml`): on a `macos` GitHub runner,

```
xcodebuild -workspace/-project ... -scheme ... -configuration Release \
  -sdk iphoneos -destination 'generic/platform=iOS' -archivePath build/App.xcarchive archive \
  CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO CODE_SIGN_IDENTITY=""
mkdir Payload && cp -R build/App.xcarchive/Products/Applications/*.app Payload/
zip -qry SimpMusic-unsigned.ipa Payload
```

Users sign it themselves with Sideloadly, AltStore or ESign (a free Apple ID expires every 7 days).
Kotlin/Native is native code, so there is no over-the-air JS update as in ZYX: every update is a
new IPA. Publish it on the download site (`scripts/download-site`) as a new platform `ios`, and
have the in-app updater tell users that a new IPA exists.

## Risks

- Stream extraction has only the on-device cipher tier on iOS: no PipePipe or BravePipe fallback.
  When YouTube changes its player before the faraday table catches up, iOS playback stops while
  Android keeps working.
- AAC only: no Opus 256 kbps. Premium's 141 is AAC, so the quality ceiling is the same.
- QuickJS on Kotlin/Native in a large-stack thread has not been tried in this codebase.
- Compose Multiplatform on iOS: scrolling feel, text input and memory differ from Android. haze and
  backdrop (liquid glass) are the GPU-heavy parts to watch.
- App Store distribution is not realistic; this stays sideload-only.

## Status on 2026-12-07: step 7, first test on a real iPhone

Step 7 (the AVPlayer player) is committed: core `80c7cb3`, app `47857056`. Nothing is pushed.
The app was installed on the iPhone 13 mini (iOS 27.2, Developer Mode on) and plays music.
Background playback was checked on the simulator only: 35 s in the background, still playing.

### Uncommitted work

All of it is in `core` (iosMain only) plus one line in the Xcode project.

| Change | File | State |
|---|---|---|
| Settings and Log in crashed: `SettingsViewModel` needs a `LibrarySyncRepository` and iOS bound none. iOS now binds one that is never paired and does nothing | `core/data/.../di/loader/Loader.ios.kt` | Built, checked on the simulator: both open |
| The launch restore loaded nothing: `clearMediaItems` and `setMediaItem` changed the queue later, after the handler's appends, so the queue was cut to one track and the seek pointed past its end. Both now change the queue at once | `IosAvPlayerAdapter.kt` | Built. Both loads now start |
| The start position is applied when the item is ready, not on an item still loading (`LoadedTrack.startMs`) | `IosAvPlayerAdapter.kt` | Built. Not the cause of the stall below, kept as the safer order |
| Info log lines: `Resolving`/`Resolved`, `<id> ready`, `Seek to`, and each byte range AVPlayer asks for | `IosAvPlayerAdapter.kt`, `IosAudioLoader.kt` | Built. They reach `Library/Caches/logs/app.log` |
| `cancelAll()` now finishes each pending request with an error instead of only cancelling our job | `IosAudioLoader.kt` | Built 2026-12-08. On the simulator a restored song was ready 3 s after launch |
| Every song was twice as long as it is, and the second half was silence (see "Solved" below). The player takes the length from the URL's `dur`, ends the item there (`forwardPlaybackEndTime`) and never seeks past it | `IosAvPlayerAdapter.kt`, `StreamUrls.kt` (`durationMsOfUrl`) | Built 2026-12-08, checked on the simulator |
| The whole song is downloaded when its first byte is asked for, four 256 KB pieces at a time, and every read is answered from memory (see "Solved" below). Files over 64 MB keep the old on-demand reads. The stall watchdog counts a download that is still moving as progress | `IosAudioLoader.kt`, `IosAvPlayerAdapter.kt` | Built 2026-12-08, checked on the simulator |
| `DEVELOPMENT_TEAM = 68L3Z3XBXQ` | `iosApp/iosApp.xcodeproj/project.pbxproj` | Device build signs with it |

### Open problems

1. **The Log in page is empty.** `PlatformWebView` on iOS is a placeholder (`expect/ui/Cookies.ios.kt`), so
   there is no sign-in yet. It needs a WKWebView and its cookie store.
2. **The Library sync row does nothing on iOS** (no crash). Expected: sync is not built for iOS.
3. Not tested on the phone yet: the fixes above, 5 minutes with the screen locked, lock-screen controls,
   calls, headphones, Airplane mode.
4. Resolving a stream URL takes about 2 s per song on the phone, and 12 s for the first song after a cold
   launch: 7 s went to the 403 check of the saved URL before a new one was extracted. Not looked into.
5. The phone runs a Debug build. Kotlin/Native debug code is not optimized, so the UI is slower than a Release
   build would be. No Release build has been made yet.

### Solved on 2026-12-08

- **No sound after scrubbing to the middle or the end, while the time kept moving.** AVFoundation reports
  every YouTube audio file as twice its length: measured 514.67 s for a 257.34 s song. The file is a fragmented
  MP4 whose header (`mvhd`, `tkhd`, `mdhd`) already states the full length, and AVFoundation adds the 26
  fragments on top. The file itself has sound from start to end (decoded with `afconvert`, loudness checked
  every 30 s). So the bar was twice as long as the song: its middle was the song's real end, and everything
  after it was silence that AVPlayer played through. It also means each song was followed by a silence as long
  as itself before the next one started. After the fix the bar reads 02:09 / -02:07 at its middle for that
  song, and a seek to 249.6 s is followed by the next song 8 s later, once.
- **A restored song took about two minutes to load after launch.** The restore loads the track twice; the
  first load's pending request was dropped by `cancelAll()` without being finished, and AVFoundation held the
  second asset's requests until it timed out. `cancelAll()` now finishes them.

- **Songs took 7 to 15 s to start on the phone, and some restarted their load over and over.** Before it plays
  a fragmented MP4, AVFoundation reads the header of every fragment, one request after another (about 25 for a
  four-minute song). Each was a round trip to the CDN: 5 to 14 s between `Resolved` and `ready` in the phone's
  log. Twice it passed 12 s, the stall watchdog took that for a stall and reloaded the song, which started the
  same reads again. The loader now downloads the whole file up front (AVPlayer fetched all of it within
  seconds anyway) and answers from memory. On the simulator `Resolved` to `ready` went from 2-3 s to about 1 s
  for a 5.5 MB song; not measured on the phone yet.

### How to pick this up

- Simulator build (iPhone 13 mini only, UDID `8ACAD5F4-F02D-4396-B1E0-D69E27B7B2D9`):
  `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -sdk iphonesimulator -destination id=<UDID> -derivedDataPath build/ios-derived build`
- Phone build: same with `-destination 'generic/platform=iOS' -derivedDataPath build/ios-derived-device -allowProvisioningUpdates`,
  then `xcrun devicectl device install app --device 00008110-000479E22611801E build/ios-derived-device/Build/Products/Debug-iphoneos/iosApp.app`.
- Phone log: `xcrun devicectl device copy from --device 00008110-000479E22611801E --domain-type appDataContainer --domain-identifier com.baotrq.simpmusic --source Library/Caches/logs --destination <folder>`.
- Kotlin's crash message goes to stderr, not the system log: `xcrun simctl launch --console-pty <UDID> com.baotrq.simpmusic > file`.
- Debug-level log lines are not stored by iOS. Use `Logger.i` for anything that must be read afterwards.
