/// The loopback ports the iOS app serves widget files on, tried in order. Compiled into the app and the
/// extension, so both agree.
nonisolated enum WidgetPorts {
    static let all = [47823, 47824, 47825]
    static let header = "X-NhacNheo-Widget"
}
