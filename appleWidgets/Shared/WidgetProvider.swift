import SwiftUI
import WidgetKit

nonisolated struct PlayerEntry: TimelineEntry, Sendable {
    let date: Date
    let state: WidgetState
    /// Where the cover files named in [state] are.
    let directory: URL

    func cover(_ name: String?, points: CGFloat, scale: CGFloat) -> CGImage? {
        CoverImages.load(name, in: directory, maxPixels: points * scale)
    }

    static func sample() -> PlayerEntry {
        var state = WidgetState()
        state.playback.song = WidgetState.Song(videoId: "", title: "Nhạc Nhẽo", artist: "—", cover: nil)
        return PlayerEntry(date: .now, state: state, directory: FileManager.default.temporaryDirectory)
    }
}

/// The one provider: every widget draws from the same state.json. The app asks WidgetKit to reload when
/// it changes; the timeline's own refresh is only a safety net.
nonisolated struct PlayerProvider: TimelineProvider {
    private static let refresh: TimeInterval = 60 * 60

    func placeholder(in context: Context) -> PlayerEntry {
        PlayerEntry.sample()
    }

    func getSnapshot(in context: Context, completion: @escaping @Sendable (PlayerEntry) -> Void) {
        let preview = context.isPreview
        Task {
            let snapshot = await WidgetStore.load()
            if preview, snapshot.state.playback.song == nil {
                completion(PlayerEntry.sample())
            } else {
                completion(PlayerEntry(date: .now, state: snapshot.state, directory: snapshot.directory))
            }
        }
    }

    func getTimeline(in context: Context, completion: @escaping @Sendable (Timeline<PlayerEntry>) -> Void) {
        Task {
            let snapshot = await WidgetStore.load()
            let now = Date.now
            let entry = PlayerEntry(date: now, state: snapshot.state, directory: snapshot.directory)
            completion(Timeline(entries: [entry], policy: .after(now.addingTimeInterval(Self.refresh))))
        }
    }
}
