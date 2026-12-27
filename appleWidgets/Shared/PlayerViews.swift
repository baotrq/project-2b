import AppIntents
import SwiftUI
import WidgetKit

/// Previous, play or pause, next. Always in this order, in right-to-left languages too.
struct TransportRow: View {
    let isPlaying: Bool
    var size: CGFloat = 18
    var spacing: CGFloat = 22

    var body: some View {
        HStack(spacing: spacing) {
            SkipButton(symbol: "backward.fill", command: WidgetCommandName.previous, label: "Previous", size: size)
            PlayPauseButton(isPlaying: isPlaying, size: size * 1.3)
            SkipButton(symbol: "forward.fill", command: WidgetCommandName.next, label: "Next", size: size)
        }
        .environment(\.layoutDirection, .leftToRight)
    }
}

struct SkipButton: View {
    let symbol: String
    let command: String
    let label: LocalizedStringKey
    let size: CGFloat

    var body: some View {
        Button(intent: WidgetCommandIntent(command)) {
            WidgetSymbol(name: symbol, size: size)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(Text(label))
    }
}

/// A toggle rather than a button: the system flips a toggle the moment it is tapped, before the app
/// has answered.
struct PlayPauseButton: View {
    let isPlaying: Bool
    let size: CGFloat

    var body: some View {
        Toggle(isOn: isPlaying, intent: WidgetCommandIntent(WidgetCommandName.playPause)) {
            EmptyView()
        }
        .toggleStyle(Style(size: size))
    }

    private struct Style: ToggleStyle {
        let size: CGFloat

        func makeBody(configuration: Configuration) -> some View {
            WidgetSymbol(name: configuration.isOn ? "pause.fill" : "play.fill", size: size)
                .accessibilityLabel(Text(configuration.isOn ? "Pause" : "Play"))
        }
    }
}

private struct WidgetSymbol: View {
    let name: String
    let size: CGFloat

    var body: some View {
        Image(systemName: name)
            .font(.system(size: size))
            .foregroundStyle(.white)
            .frame(width: size * 1.7, height: size * 1.7)
            .contentShape(Rectangle())
    }
}

struct EmptyStateView: View {
    var body: some View {
        VStack(spacing: 6) {
            Image(systemName: "music.note")
                .font(.title2)
            Text(verbatim: "Nhạc Nhẽo")
                .font(.headline)
            Text("Open the app to start listening")
                .font(.caption)
                .multilineTextAlignment(.center)
                .foregroundStyle(.white.opacity(0.65))
        }
        .foregroundStyle(.white)
        .padding(12)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

/// 2x2: the cover fills the widget; name, play and next lie on its lower edge, which fades to dark.
struct CoverWidgetView: View {
    @Environment(\.displayScale) private var scale
    let entry: PlayerEntry

    var body: some View {
        let playback = entry.state.playback
        GeometryReader { geometry in
            let width = geometry.size.width
            let height = geometry.size.height
            ZStack(alignment: .bottom) {
                if let song = playback.song {
                    // The fade is part of the picture: a tinted or clear Home Screen paints every shape
                    // one light colour, a dark gradient included, but keeps a picture's light and dark.
                    CoverImage(image: CoverImages.faded(entry.cover(song.cover, points: max(width, height), scale: scale)))
                    HStack(spacing: 0) {
                        VStack(alignment: .leading, spacing: 1) {
                            Text(song.title)
                                .font(.system(size: 13, weight: .bold))
                            Text(song.artist)
                                .font(.system(size: 11, weight: .medium))
                                .foregroundStyle(.white.opacity(0.75))
                        }
                        .lineLimit(1)
                        .foregroundStyle(.white)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        PlayPauseButton(isPlaying: playback.isPlaying, size: 19)
                        SkipButton(symbol: "forward.fill", command: WidgetCommandName.next, label: "Next", size: 16)
                    }
                    .padding(.leading, 14)
                    .padding(.trailing, 8)
                    .padding(.bottom, 9)
                    .environment(\.layoutDirection, .leftToRight)
                } else {
                    EmptyStateView()
                }
            }
            .frame(width: width, height: height)
        }
        .instantChanges()
        .containerBackground(for: .widget) { Color.black }
    }
}

/// 2x4: cover, title, artist and transport.
struct NowPlayingWidgetView: View {
    @Environment(\.displayScale) private var scale
    let entry: PlayerEntry

    private static let padding: CGFloat = 16

    var body: some View {
        let playback = entry.state.playback
        GeometryReader { geometry in
            let side = geometry.size.height - Self.padding * 2
            Group {
                if let song = playback.song {
                    HStack(spacing: Self.padding) {
                        CoverImage(image: entry.cover(song.cover, points: side, scale: scale))
                            .frame(width: side, height: side)
                            .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                        VStack(alignment: .leading, spacing: 4) {
                            Text(song.title)
                                .font(.headline)
                                .lineLimit(2)
                            Text(song.artist)
                                .font(.subheadline)
                                .foregroundStyle(.white.opacity(0.7))
                                .lineLimit(1)
                            Spacer(minLength: 4)
                            TransportRow(isPlaying: playback.isPlaying)
                        }
                        .foregroundStyle(.white)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .frame(height: side)
                    }
                    .padding(Self.padding)
                } else {
                    EmptyStateView()
                }
            }
            .frame(width: geometry.size.width, height: geometry.size.height)
        }
        .instantChanges()
        .containerBackground(for: .widget) {
            CoverImages.tint(entry.cover(playback.song?.cover, points: 16, scale: 2))
        }
    }
}

extension View {
    /// The new song simply replaces the old one: WidgetKit otherwise animates every change by itself.
    func instantChanges() -> some View {
        contentTransition(.identity).transition(.identity).transaction { $0.animation = nil }
    }
}
