#if os(iOS)
import AppIntents
import SwiftUI
import WidgetKit

struct LockScreenWidgetView: View {
    @Environment(\.widgetFamily) private var family
    let entry: PlayerEntry

    var body: some View {
        let playback = entry.state.playback
        Group {
            switch family {
            case .accessoryCircular:
                Button(intent: WidgetCommandIntent(WidgetCommandName.playPause)) {
                    ZStack {
                        AccessoryWidgetBackground()
                        Image(systemName: playback.isPlaying ? "pause.fill" : "play.fill").font(.title2)
                    }
                }
                .buttonStyle(.plain)
                .accessibilityLabel(Text(playback.isPlaying ? "Pause" : "Play"))
            case .accessoryInline:
                Label {
                    if let song = playback.song {
                        Text(verbatim: song.artist.isEmpty ? song.title : "\(song.title) – \(song.artist)")
                    } else {
                        Text(verbatim: "Nhạc Nhẽo")
                    }
                } icon: {
                    Image(systemName: "music.note")
                }
            default:
                VStack(alignment: .leading, spacing: 1) {
                    if let song = playback.song {
                        Text(song.title).font(.headline).lineLimit(2)
                        Text(song.artist).font(.caption).foregroundStyle(.secondary).lineLimit(1)
                    } else {
                        Text(verbatim: "Nhạc Nhẽo").font(.headline)
                        Text("Nothing playing").font(.caption).foregroundStyle(.secondary)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .containerBackground(for: .widget) { Color.clear }
    }
}
#endif
