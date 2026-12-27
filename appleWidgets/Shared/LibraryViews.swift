import SwiftUI
import WidgetKit

/// A square cover that opens [link].
private struct CoverTile: View {
    let image: CGImage?
    let side: CGFloat
    var corner: CGFloat = 8

    var body: some View {
        CoverImage(image: image)
            .frame(width: side, height: side)
            .clipShape(RoundedRectangle(cornerRadius: corner, style: .continuous))
    }
}

/// Five covers across, spread over the width.
private struct CoverStrip<Item: View>: View {
    let items: [WidgetState.Item]
    let side: CGFloat
    @ViewBuilder let content: (Int, WidgetState.Item) -> Item

    var body: some View {
        HStack(spacing: 0) {
            ForEach(Array(items.prefix(5).enumerated()), id: \.offset) { index, item in
                if index > 0 { Spacer(minLength: 0) }
                Group {
                    if let url = URL(string: item.link) {
                        Link(destination: url) { content(index, item) }
                    } else {
                        content(index, item)
                    }
                }
                .frame(width: side)
            }
            if items.count < 5 { Spacer(minLength: 0) }
        }
    }
}

private func tileSide(width: CGFloat, maximum: CGFloat) -> CGFloat {
    min(maximum, (width - 4 * 8) / 5)
}

/// Now playing over five recently added covers, as Android's PlaylistsWidget.
struct PlaylistsWidgetView: View {
    @Environment(\.widgetFamily) private var family
    @Environment(\.displayScale) private var scale
    let entry: PlayerEntry

    var body: some View {
        let playback = entry.state.playback
        let large = family == .systemLarge
        GeometryReader { geometry in
            let inner = geometry.size.width - 32
            let side = tileSide(width: inner, maximum: large ? 68 : 58)
            let artSide: CGFloat = large ? 130 : 62
            VStack(alignment: .leading, spacing: large ? 14 : 8) {
                HStack(spacing: 12) {
                    CoverTile(image: entry.cover(playback.song?.cover, points: artSide, scale: scale),
                              side: artSide, corner: 10)
                    VStack(alignment: .leading, spacing: 2) {
                        if let song = playback.song {
                            Text(song.title).font(.headline).lineLimit(large ? 2 : 1)
                            Text(song.artist).font(.subheadline).foregroundStyle(.white.opacity(0.7)).lineLimit(1)
                            TransportRow(isPlaying: playback.isPlaying, size: 14, spacing: 16)
                                .padding(.top, large ? 8 : 0)
                        } else {
                            Text(verbatim: "Nhạc Nhẽo").font(.headline)
                            Text("Open the app to start listening")
                                .font(.caption).foregroundStyle(.white.opacity(0.65))
                        }
                    }
                    Spacer(minLength: 0)
                }
                if large { Spacer(minLength: 0) }
                if !entry.state.recents.isEmpty {
                    if large {
                        Text("Recently added").font(.caption.weight(.medium))
                    }
                    CoverStrip(items: entry.state.recents, side: side) { _, item in
                        CoverTile(image: entry.cover(item.cover, points: side, scale: scale), side: side)
                    }
                }
            }
            .foregroundStyle(.white)
            .padding(16)
            .frame(width: geometry.size.width, height: geometry.size.height)
        }
        .containerBackground(for: .widget) {
            CoverImages.tint(entry.cover(playback.song?.cover, points: 16, scale: 2))
        }
    }
}

/// Listening time, plays and the 30-day top songs; the large size adds the top artists. As Android's
/// ListeningInsightsWidget.
struct InsightsWidgetView: View {
    @Environment(\.widgetFamily) private var family
    @Environment(\.widgetRenderingMode) private var renderingMode
    @Environment(\.displayScale) private var scale
    let entry: PlayerEntry

    var body: some View {
        let insights = entry.state.insights
        let large = family == .systemLarge
        GeometryReader { geometry in
            let side = tileSide(width: geometry.size.width - 32, maximum: large ? 62 : 48)
            VStack(alignment: .leading, spacing: large ? 12 : 6) {
                Label("Listening insights", systemImage: "chart.bar.fill")
                    .font((large ? Font.subheadline : Font.caption).weight(.semibold))
                HStack(spacing: 8) {
                    statTile(Text(listeningTime(insights.listeningSeconds)), "Time", large)
                    statTile(Text(insights.plays, format: .number), "Plays", large)
                }
                if !insights.topSongs.isEmpty {
                    if large { Text("Top songs").font(.caption.weight(.medium)) }
                    CoverStrip(items: insights.topSongs, side: side) { index, item in
                        CoverTile(image: entry.cover(item.cover, points: side, scale: scale), side: side)
                            .overlay(alignment: .bottomLeading) {
                                // One colour looks would paint number and plate alike.
                                if renderingMode == .fullColor {
                                    Text(index + 1, format: .number)
                                        .font(.system(size: 10, weight: .bold))
                                        .padding(.horizontal, 5)
                                        .padding(.vertical, 1)
                                        .background(.black.opacity(0.65), in: Capsule())
                                        .padding(3)
                                }
                            }
                    }
                }
                if large && !insights.topArtists.isEmpty {
                    Text("Top artists").font(.caption.weight(.medium))
                    CoverStrip(items: insights.topArtists, side: side) { _, item in
                        VStack(spacing: 3) {
                            CoverTile(image: entry.cover(item.cover, points: side, scale: scale),
                                      side: side, corner: side / 2)
                            Text(item.title)
                                .font(.system(size: 10))
                                .foregroundStyle(.white.opacity(0.65))
                                .lineLimit(1)
                        }
                    }
                }
                Spacer(minLength: 0)
            }
            .foregroundStyle(.white)
            .padding(16)
            .frame(width: geometry.size.width, height: geometry.size.height, alignment: .topLeading)
        }
        .containerBackground(for: .widget) {
            CoverImages.tint(entry.cover(entry.state.playback.song?.cover, points: 16, scale: 2))
        }
    }

    private func statTile(_ value: Text, _ label: LocalizedStringKey, _ large: Bool) -> some View {
        VStack(spacing: 1) {
            value.font((large ? Font.headline : Font.subheadline).weight(.semibold))
            Text(label).font(.system(size: 10)).foregroundStyle(.white.opacity(0.65))
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, large ? 10 : 5)
        .background(.white.opacity(0.1), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
    }

    /// "14h 22m" in the system's language; hours are left out below one.
    private func listeningTime(_ seconds: Int) -> String {
        Duration.seconds(seconds).formatted(.units(allowed: [.hours, .minutes], width: .narrow))
    }
}
