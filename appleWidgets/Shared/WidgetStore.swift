import Foundation
#if os(macOS)
import AppKit
#endif

/// Where the widgets read from, and what they found there.
nonisolated struct WidgetSnapshot: Sendable {
    var state: WidgetState
    /// The directory the cover file names in [state] are in.
    var directory: URL
}

nonisolated enum WidgetStore {
    static let stateFile = "state.json"

    /// state.json, and next to it every cover it names.
    static func load() async -> WidgetSnapshot {
        #if os(iOS)
        return await loadFromApp()
        #else
        return loadFromHome()
        #endif
    }

    private static func read(_ directory: URL) -> WidgetState? {
        guard let data = try? Data(contentsOf: directory.appendingPathComponent(stateFile)) else { return nil }
        return try? JSONDecoder().decode(WidgetState.self, from: data)
    }

    #if os(macOS)
    /// The Mac app writes into the real home, which a sandboxed extension may only read (entitlement
    /// temporary-exception.files.home-relative-path.read-only). NSHomeDirectory() is the container.
    private static func loadFromHome() -> WidgetSnapshot {
        let directory = homeDirectory()
        var state = read(directory) ?? WidgetState()
        // A crash leaves `running` behind, so the process is checked too.
        if !isAppRunning() { state = state.stopped() }
        return WidgetSnapshot(state: state, directory: directory)
    }

    private static func homeDirectory() -> URL {
        let home = getpwuid(getuid()).flatMap { $0.pointee.pw_dir }.map { String(cString: $0) } ?? NSHomeDirectory()
        return URL(fileURLWithPath: home, isDirectory: true)
            .appendingPathComponent("Library/Application Support/NhacNheoWidgets", isDirectory: true)
    }

    /// Changes each time the app writes a new state.
    static func lastWritten() -> Date? {
        let path = homeDirectory().appendingPathComponent(stateFile).path
        return try? FileManager.default.attributesOfItem(atPath: path)[.modificationDate] as? Date
    }

    static func isAppRunning() -> Bool {
        !NSRunningApplication.runningApplications(withBundleIdentifier: "com.maxrave.simpmusic").isEmpty
    }
    #endif

    #if os(iOS)
    /// The app serves its files on the loopback interface (WidgetSupport.swift); this keeps a copy in the
    /// extension's own Caches, used when the app is not there to ask. No App Group: people sign the IPA.
    private static func loadFromApp() async -> WidgetSnapshot {
        let directory = FileManager.default.urls(for: .cachesDirectory, in: .userDomainMask)[0]
            .appendingPathComponent("Widgets", isDirectory: true)
        try? FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)

        for port in WidgetPorts.all {
            guard let data = await fetch(stateFile, port: port),
                  let state = try? JSONDecoder().decode(WidgetState.self, from: data) else { continue }
            try? data.write(to: directory.appendingPathComponent(stateFile), options: .atomic)
            await sync(covers: covers(in: state), into: directory, port: port)
            return WidgetSnapshot(state: state, directory: directory)
        }
        // Not reachable: the app is gone or suspended, so it is not playing either.
        return WidgetSnapshot(state: (read(directory) ?? WidgetState()).stopped(), directory: directory)
    }

    private static func covers(in state: WidgetState) -> Set<String> {
        let songs = [state.playback.song?.cover]
        let items = state.recents + state.insights.topSongs + state.insights.topArtists
        return Set((songs + items.map(\.cover)).compactMap { $0 })
    }

    private static func sync(covers: Set<String>, into directory: URL, port: Int) async {
        for name in covers where !FileManager.default.fileExists(atPath: directory.appendingPathComponent(name).path) {
            if let data = await fetch(name, port: port) {
                try? data.write(to: directory.appendingPathComponent(name), options: .atomic)
            }
        }
        let files = (try? FileManager.default.contentsOfDirectory(atPath: directory.path)) ?? []
        for file in files where file.hasPrefix("c_") && !covers.contains(file) {
            let url = directory.appendingPathComponent(file)
            // Another widget may still be drawing the state that names it.
            let written = try? url.resourceValues(forKeys: [.contentModificationDateKey]).contentModificationDate
            if let written, written.timeIntervalSinceNow > -600 { continue }
            try? FileManager.default.removeItem(at: url)
        }
    }

    private static func fetch(_ name: String, port: Int) async -> Data? {
        guard let url = URL(string: "http://127.0.0.1:\(port)/\(name)") else { return nil }
        let configuration = URLSessionConfiguration.ephemeral
        configuration.timeoutIntervalForRequest = 2
        configuration.timeoutIntervalForResource = 2
        configuration.waitsForConnectivity = false
        let session = URLSession(configuration: configuration)
        defer { session.finishTasksAndInvalidate() }
        guard let (data, response) = try? await session.data(from: url),
              let http = response as? HTTPURLResponse, http.statusCode == 200,
              // Another app holding the port is not ours.
              http.value(forHTTPHeaderField: WidgetPorts.header) != nil else { return nil }
        return data
    }
    #endif
}
