import AppIntents
import SwiftUI
import WidgetKit

extension WidgetConfiguration {
    /// A Mac also offers the iPhone's widgets, under the same names as the Mac app's own. Those show the
    /// phone's song, so on a Mac they step back.
    func notFromPhoneOnMac(_ families: [WidgetFamily]) -> some WidgetConfiguration {
        #if os(iOS)
        return disfavoredLocations([.iPhoneWidgetsOnMac], for: families)
        #else
        return self
        #endif
    }
}

struct CoverWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: WidgetKind.cover, provider: PlayerProvider()) { entry in
            CoverWidgetView(entry: entry)
        }
        .configurationDisplayName("Cover")
        .description("The artwork of what is playing, with playback controls.")
        .supportedFamilies([.systemSmall])
        .contentMarginsDisabled()
        .notFromPhoneOnMac([.systemSmall])
    }
}

struct NowPlayingWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: WidgetKind.nowPlaying, provider: PlayerProvider()) { entry in
            NowPlayingWidgetView(entry: entry)
        }
        .configurationDisplayName("Now Playing")
        .description("Cover, title and playback controls.")
        .supportedFamilies([.systemMedium])
        .contentMarginsDisabled()
        .notFromPhoneOnMac([.systemMedium])
    }
}

struct PlaylistsWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: WidgetKind.playlists, provider: PlayerProvider()) { entry in
            PlaylistsWidgetView(entry: entry)
        }
        .configurationDisplayName("Playlists")
        .description("Now playing and what you added recently.")
        .supportedFamilies([.systemMedium, .systemLarge])
        .contentMarginsDisabled()
        .notFromPhoneOnMac([.systemMedium, .systemLarge])
    }
}

struct InsightsWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: WidgetKind.insights, provider: PlayerProvider()) { entry in
            InsightsWidgetView(entry: entry)
        }
        .configurationDisplayName("Listening insights")
        .description("Your listening time and top songs.")
        .supportedFamilies([.systemMedium, .systemLarge])
        .contentMarginsDisabled()
        .notFromPhoneOnMac([.systemMedium, .systemLarge])
    }
}

#if os(iOS)
struct LockScreenWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: WidgetKind.lockScreen, provider: PlayerProvider()) { entry in
            LockScreenWidgetView(entry: entry)
        }
        .configurationDisplayName("Now Playing")
        .description("What is playing, on the Lock Screen.")
        .supportedFamilies([.accessoryRectangular, .accessoryCircular, .accessoryInline])
    }
}
#endif

/// The Control Center (and, on iPhone, Lock Screen and Action button) play/pause toggle.
@available(iOS 18.0, macOS 26.0, *)
struct PlayPauseControl: ControlWidget {
    var body: some ControlWidgetConfiguration {
        StaticControlConfiguration(kind: WidgetKind.control, provider: Provider()) { isPlaying in
            ControlWidgetToggle("Play or pause", isOn: isPlaying, action: WidgetSetPlayingIntent()) { on in
                Label(on ? "Playing" : "Paused", systemImage: on ? "pause.fill" : "play.fill")
            }
        }
        .displayName("Play or pause")
    }

    nonisolated struct Provider: ControlValueProvider {
        var previewValue: Bool { false }

        func currentValue() async throws -> Bool {
            await WidgetStore.load().state.playback.isPlaying
        }
    }
}

@main
struct NhacNheoWidgets: WidgetBundle {
    var body: some Widget {
        CoverWidget()
        NowPlayingWidget()
        PlaylistsWidget()
        InsightsWidget()
        #if os(iOS)
        LockScreenWidget()
        if #available(iOS 18.0, *) {
            PlayPauseControl()
        }
        #else
        if #available(macOS 26.0, *) {
            PlayPauseControl()
        }
        #endif
    }
}
