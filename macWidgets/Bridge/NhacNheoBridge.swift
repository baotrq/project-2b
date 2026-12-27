// The Mac app is a JVM app, so it reaches WidgetKit through this small library, loaded with JNA
// (composeApp/src/jvmMain/.../widget/MacWidgets.kt). Its two functions are the whole interface.

import Foundation
import WidgetKit
import notify

public typealias CommandCallback = @convention(c) (UnsafePointer<CChar>) -> Void

private let commands = ["playpause", "play", "pause", "next", "previous"]

/// Hands each Darwin notification the widget extension posts to [callback] as its command name.
@_cdecl("nn_widgets_start")
public func start(_ callback: CommandCallback) {
    let queue = DispatchQueue(label: "com.maxrave.simpmusic.widget.commands")
    for command in commands {
        var token: Int32 = 0
        // notify(3), which the Darwin notification center sits on, delivers on a queue of our own; the
        // JVM's threads run no Core Foundation run loop for the center to deliver on.
        _ = notify_register_dispatch("com.maxrave.simpmusic.widget.\(command)", &token, queue) { _ in
            command.withCString { callback($0) }
        }
    }
}

/// Reloads the widgets and controls named in a comma-separated list of kinds.
@_cdecl("nn_widgets_reload")
public func reload(_ kinds: UnsafePointer<CChar>) {
    for kind in String(cString: kinds).split(separator: ",").map(String.init) {
        if kind == "NhacNheoPlayPause" {
            if #available(macOS 26.0, *) { ControlCenter.shared.reloadControls(ofKind: kind) }
        } else {
            WidgetCenter.shared.reloadTimelines(ofKind: kind)
        }
    }
}
