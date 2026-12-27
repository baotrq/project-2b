import Foundation

/// The kinds, the same strings the Kotlin feed asks to reload (WidgetKinds in WidgetFeed.kt).
nonisolated enum WidgetKind {
    static let cover = "NhacNheoCover"
    static let nowPlaying = "NhacNheoNowPlaying"
    static let playlists = "NhacNheoPlaylists"
    static let insights = "NhacNheoInsights"
    static let lockScreen = "NhacNheoLock"
    static let control = "NhacNheoPlayPause"
}

/// What a widget button or the Control Center toggle asks the app for (WidgetCommand in Kotlin).
nonisolated enum WidgetCommandName {
    static let playPause = "playpause"
    static let play = "play"
    static let pause = "pause"
    static let next = "next"
    static let previous = "previous"
}

/// state.json as WidgetFeed.kt writes it. Every field has a default there, so kotlinx omits it here.
nonisolated struct WidgetState: Codable, Sendable {
    var running: Bool = true
    var playback = Playback()
    var recents: [Item] = []
    var insights = Insights()

    nonisolated struct Song: Codable, Sendable {
        var videoId: String
        var title: String
        var artist: String
        var cover: String?
    }

    nonisolated struct Playback: Codable, Sendable {
        var song: Song?
        var isPlaying = false

        init() {}

        init(from decoder: Decoder) throws {
            let values = try decoder.container(keyedBy: CodingKeys.self)
            song = try values.decodeIfPresent(Song.self, forKey: .song)
            isPlaying = try values.decodeIfPresent(Bool.self, forKey: .isPlaying) ?? false
        }
    }

    nonisolated struct Item: Codable, Sendable {
        var title: String
        var cover: String?
        var link: String
    }

    nonisolated struct Insights: Codable, Sendable {
        var listeningSeconds: Int = 0
        var plays: Int = 0
        var topSongs: [Item] = []
        var topArtists: [Item] = []

        init() {}

        init(from decoder: Decoder) throws {
            let values = try decoder.container(keyedBy: CodingKeys.self)
            listeningSeconds = try values.decodeIfPresent(Int.self, forKey: .listeningSeconds) ?? 0
            plays = try values.decodeIfPresent(Int.self, forKey: .plays) ?? 0
            topSongs = try values.decodeIfPresent([Item].self, forKey: .topSongs) ?? []
            topArtists = try values.decodeIfPresent([Item].self, forKey: .topArtists) ?? []
        }
    }

    init() {}

    init(from decoder: Decoder) throws {
        let values = try decoder.container(keyedBy: CodingKeys.self)
        running = try values.decodeIfPresent(Bool.self, forKey: .running) ?? true
        playback = try values.decodeIfPresent(Playback.self, forKey: .playback) ?? Playback()
        recents = try values.decodeIfPresent([Item].self, forKey: .recents) ?? []
        insights = try values.decodeIfPresent(Insights.self, forKey: .insights) ?? Insights()
    }

    /// Nothing is playing: the app has quit, or cannot be reached.
    func stopped() -> WidgetState {
        var copy = self
        copy.running = false
        copy.playback.isPlaying = false
        return copy
    }
}
