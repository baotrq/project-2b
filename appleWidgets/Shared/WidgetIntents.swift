import AppIntents
import Foundation
#if os(macOS)
import AppKit
#endif

// Compiled into the app and the extension on iOS: AudioPlaybackIntent makes the system run perform() in
// the app's own process, where the player is. On the Mac perform() runs in the extension, which only
// posts a Darwin notification the running app hears (MacWidgets.kt), or opens the app if it is not.

#if os(iOS)
/// A widget button.
struct WidgetCommandIntent: AudioPlaybackIntent {
    static let title: LocalizedStringResource = "Control playback"
    static let isDiscoverable = false

    @Parameter(title: "Command")
    var command: String

    init() {}

    init(_ command: String) {
        self.command = command
    }

    func perform() async throws -> some IntentResult {
        #if !WIDGET_EXTENSION
        await WidgetSupport.run(command)
        #endif
        return .result()
    }
}

/// The Control Center toggle.
@available(iOS 18.0, *)
struct WidgetSetPlayingIntent: SetValueIntent, AudioPlaybackIntent {
    static let title: LocalizedStringResource = "Play or pause"
    static let isDiscoverable = false

    @Parameter(title: "Playing")
    var value: Bool

    func perform() async throws -> some IntentResult {
        #if !WIDGET_EXTENSION
        await WidgetSupport.run(value ? WidgetCommandName.play : WidgetCommandName.pause)
        #endif
        return .result()
    }
}
#else
@available(macOS 15.0, *)
typealias WidgetIntentResult = IntentResultContainer<Never, OpenURLIntent, Never, Never>

@available(macOS 15.0, *)
nonisolated private func sendToApp(_ command: String) async -> WidgetIntentResult {
    var result: WidgetIntentResult = .result(opensIntent: OpenURLIntent(URL(string: "simpmusic://")!))
    if WidgetStore.isAppRunning() {
        let before = WidgetStore.lastWritten()
        let name = "com.maxrave.simpmusic.widget.\(command)" as CFString
        CFNotificationCenterPostNotification(CFNotificationCenterGetDarwinNotifyCenter(),
                                             CFNotificationName(name), nil, nil, true)
        // Nothing to open: the running app has the command.
        result.opensIntent = nil
        // The system redraws this widget as soon as this returns, and holds back later redraws the app
        // asks for by up to seconds. So it waits for the app to have written the result.
        for _ in 0..<60 where WidgetStore.lastWritten() == before {
            try? await Task.sleep(for: .milliseconds(20))
        }
    }
    return result
}

/// A widget button.
@available(macOS 15.0, *)
struct WidgetCommandIntent: AppIntent {
    static let title: LocalizedStringResource = "Control playback"
    static let isDiscoverable = false

    @Parameter(title: "Command")
    var command: String

    init() {}

    init(_ command: String) {
        self.command = command
    }

    func perform() async throws -> WidgetIntentResult {
        await sendToApp(command)
    }
}

/// The Control Center toggle.
@available(macOS 26.0, *)
struct WidgetSetPlayingIntent: SetValueIntent {
    static let title: LocalizedStringResource = "Play or pause"
    static let isDiscoverable = false

    @Parameter(title: "Playing")
    var value: Bool

    func perform() async throws -> WidgetIntentResult {
        await sendToApp(value ? WidgetCommandName.play : WidgetCommandName.pause)
    }
}
#endif
