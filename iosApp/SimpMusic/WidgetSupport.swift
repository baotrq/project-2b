import Foundation
import Network
import WidgetKit
import ComposeApp

/// The app's side of the widgets: the bridge the Kotlin feed reloads through, the loopback server the
/// extension reads from, and the commands its intents run here.
enum WidgetSupport {
    /// A widget button or the Control Center toggle. AudioPlaybackIntent runs perform() in this process,
    /// which iOS may have launched in the background only for this.
    static func run(_ command: String) async {
        WidgetFileServer.shared.ensureRunning()
        await withCheckedContinuation { (continuation: CheckedContinuation<Void, Never>) in
            IosAppHooksKt.iosWidgetCommand(name: command) { continuation.resume() }
        }
    }
}

/// Kotlin calls this from a background thread.
nonisolated final class SwiftWidgetBridge: NSObject, WidgetBridge {
    func reload(kinds: [String]) {
        // The extension fetches the files the moment it is told to reload.
        WidgetFileServer.shared.ensureRunning {
            for kind in kinds {
                if kind == WidgetKind.control {
                    if #available(iOS 18.0, *) { ControlCenter.shared.reloadControls(ofKind: kind) }
                } else {
                    WidgetCenter.shared.reloadTimelines(ofKind: kind)
                }
            }
        }
    }
}

/// Serves the feed's files to the widget extension, on 127.0.0.1 only. There is no App Group, because
/// people sign the IPA themselves and any capability would tie it to one team. GET only, and only the
/// file names the feed writes. iOS can take a suspended app's listening socket back without telling the
/// listener, so it is asked (by connecting to it) before each reload and on every return to the app.
nonisolated final class WidgetFileServer: @unchecked Sendable {
    static let shared = WidgetFileServer()

    private let queue = DispatchQueue(label: "com.baotrq.simpmusic.widgetserver")
    private let directory = FileManager.default.urls(for: .cachesDirectory, in: .userDomainMask)[0]
        .appendingPathComponent("Widgets", isDirectory: true)

    // All only touched on `queue`.
    private var listener: NWListener?
    private var port: Int?
    private var waiting: [@Sendable () -> Void] = []
    private var starting = false

    /// Makes sure something is listening, then calls [then].
    func ensureRunning(then: (@Sendable () -> Void)? = nil) {
        queue.async { [self] in
            if let then { waiting.append(then) }
            if starting { return }
            guard let port, listener != nil else {
                start(from: 0)
                return
            }
            starting = true
            probe(port) { [self] alive in
                starting = false
                if alive {
                    done()
                } else {
                    listener?.cancel()
                    listener = nil
                    start(from: 0)
                }
            }
        }
    }

    private func done() {
        let callbacks = waiting
        waiting = []
        callbacks.forEach { $0() }
    }

    private func start(from index: Int) {
        guard index < WidgetPorts.all.count else {
            starting = false
            done()
            return
        }
        starting = true
        let wanted = WidgetPorts.all[index]
        let parameters = NWParameters.tcp
        parameters.requiredLocalEndpoint = .hostPort(host: "127.0.0.1", port: NWEndpoint.Port(rawValue: UInt16(wanted))!)
        parameters.allowLocalEndpointReuse = true
        guard let created = try? NWListener(using: parameters) else {
            start(from: index + 1)
            return
        }
        created.newConnectionHandler = { [self] connection in serve(connection) }
        created.stateUpdateHandler = { [self] state in
            switch state {
            case .ready:
                port = wanted
                listener = created
                starting = false
                done()
            case .failed, .waiting:
                // A port in use can also report "waiting"; either way, try the next one.
                created.cancel()
                if listener === created { listener = nil }
                if starting { start(from: index + 1) }
            default:
                break
            }
        }
        created.start(queue: queue)
    }

    private func probe(_ port: Int, completion: @escaping @Sendable (Bool) -> Void) {
        let connection = NWConnection(host: "127.0.0.1", port: NWEndpoint.Port(rawValue: UInt16(port))!, using: .tcp)
        let answered = Answered()
        let finish: @Sendable (Bool) -> Void = { alive in
            if answered.first() {
                connection.cancel()
                completion(alive)
            }
        }
        connection.stateUpdateHandler = { state in
            switch state {
            case .ready: finish(true)
            case .failed, .waiting: finish(false)
            default: break
            }
        }
        connection.start(queue: queue)
        queue.asyncAfter(deadline: .now() + 1) { finish(false) }
    }

    private func serve(_ connection: NWConnection) {
        connection.start(queue: queue)
        // A request here is one short GET; anything that has not arrived in one read is not one.
        connection.receive(minimumIncompleteLength: 1, maximumLength: 2048) { [self] data, _, _, _ in
            let request = data.flatMap { String(data: $0, encoding: .utf8) } ?? ""
            // Not a search for "\r": Swift reads "\r\n" as one Character, so that never matches.
            let parts = (request.split(whereSeparator: \.isNewline).first ?? "").split(separator: " ")
            var body: Data?
            if parts.count == 3, parts[0] == "GET", parts[1].hasPrefix("/") {
                let name = String(parts[1].dropFirst())
                if Self.isFeedFile(name) { body = try? Data(contentsOf: directory.appendingPathComponent(name)) }
            }
            let status = body == nil ? "404 Not Found" : "200 OK"
            var response = Data(("HTTP/1.1 \(status)\r\nContent-Length: \(body?.count ?? 0)\r\n"
                + "\(WidgetPorts.header): 1\r\nConnection: close\r\n\r\n").utf8)
            if let body { response.append(body) }
            connection.send(content: response, completion: .contentProcessed { _ in connection.cancel() })
        }
    }

    /// state.json or a cover (`c_` + SHA-1 + `.img`): no slashes or dots can reach outside the folder.
    private static func isFeedFile(_ name: String) -> Bool {
        if name == "state.json" { return true }
        guard name.hasPrefix("c_"), name.hasSuffix(".img"), name.count == 46 else { return false }
        return name.dropFirst(2).dropLast(4).allSatisfy(\.isHexDigit)
    }

    private final class Answered: @unchecked Sendable {
        private var done = false
        /// Only ever called on the server's queue.
        func first() -> Bool {
            defer { done = true }
            return !done
        }
    }
}
