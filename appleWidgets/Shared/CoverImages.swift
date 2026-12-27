import CoreGraphics
import Foundation
import ImageIO
import SwiftUI
import WidgetKit

/// Covers decoded at no more than what is drawn: an extension gets about 30 MB, and a widget whose
/// images are larger than it can archive draws nothing at all.
nonisolated enum CoverImages {
    static func load(_ name: String?, in directory: URL, maxPixels: CGFloat) -> CGImage? {
        guard let name, !name.isEmpty,
              let source = CGImageSourceCreateWithURL(directory.appendingPathComponent(name) as CFURL, nil)
        else { return nil }
        // ImageIO limits the longer side, but a video's wide thumbnail is cropped to its shorter one.
        let info = CGImageSourceCopyPropertiesAtIndex(source, 0, nil) as? [CFString: Any]
        let width = info?[kCGImagePropertyPixelWidth] as? CGFloat ?? 1
        let height = info?[kCGImagePropertyPixelHeight] as? CGFloat ?? 1
        let stretch = min(2, max(width, height) / max(1, min(width, height)))
        let options: [CFString: Any] = [
            kCGImageSourceCreateThumbnailFromImageAlways: true,
            kCGImageSourceCreateThumbnailWithTransform: true,
            kCGImageSourceThumbnailMaxPixelSize: max(32, maxPixels * stretch),
        ]
        return CGImageSourceCreateThumbnailAtIndex(source, 0, options as CFDictionary)
    }

    /// The middle square of [image], its lower half fading to near black for white text to lie on.
    static func faded(_ image: CGImage?) -> CGImage? {
        guard let image, let space = CGColorSpace(name: CGColorSpace.sRGB) else { return nil }
        let side = min(image.width, image.height)
        guard let context = CGContext(data: nil, width: side, height: side, bitsPerComponent: 8, bytesPerRow: 0,
                                      space: space, bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue)
        else { return image }
        context.draw(image, in: CGRect(x: (side - image.width) / 2, y: (side - image.height) / 2,
                                       width: image.width, height: image.height))
        // Eased, so the fade has no line where it starts.
        let steps = 12
        let stops = (0...steps).map { CGFloat($0) / CGFloat(steps) }
        let colors = stops.map { stop -> CGColor in
            let ease = 1 - stop * stop * (3 - 2 * stop)
            return CGColor(srgbRed: 0, green: 0, blue: 0, alpha: 0.82 * ease)
        }
        if let gradient = CGGradient(colorsSpace: space, colors: colors as CFArray, locations: stops) {
            context.drawLinearGradient(gradient, start: .zero, end: CGPoint(x: 0, y: CGFloat(side) * 0.55), options: [])
        }
        return context.makeImage() ?? image
    }

    /// The cover's average colour, darkened until white text reads on it.
    static func tint(_ image: CGImage?) -> Color {
        guard let image,
              let space = CGColorSpace(name: CGColorSpace.sRGB),
              let context = CGContext(data: nil, width: 1, height: 1, bitsPerComponent: 8, bytesPerRow: 4,
                                      space: space, bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)
        else { return Color(white: 0.11) }
        context.interpolationQuality = .medium
        context.draw(image, in: CGRect(x: 0, y: 0, width: 1, height: 1))
        guard let data = context.data?.assumingMemoryBound(to: UInt8.self) else { return Color(white: 0.11) }
        var red = Double(data[0]) / 255, green = Double(data[1]) / 255, blue = Double(data[2]) / 255
        let luminance = 0.2126 * red + 0.7152 * green + 0.0722 * blue
        if luminance > 0.18 {
            let factor = 0.18 / luminance
            red *= factor
            green *= factor
            blue *= factor
        }
        return Color(.sRGB, red: red, green: green, blue: blue)
    }
}

extension Image {
    /// Full colour normally. On a tinted or clear Home Screen, or a Mac desktop in its one colour look, the
    /// cover takes the system's colour and keeps its light and dark.
    @ViewBuilder
    func coverStyle() -> some View {
        if #available(iOS 18.0, macOS 15.0, *) {
            resizable().widgetAccentedRenderingMode(.accentedDesaturated).aspectRatio(contentMode: .fill)
        } else {
            resizable().aspectRatio(contentMode: .fill)
        }
    }
}

/// A decoded cover, or the placeholder plate with a music note.
struct CoverImage: View {
    let image: CGImage?
    var note: Bool = true
    @Environment(\.widgetRenderingMode) private var renderingMode

    var body: some View {
        // Overlays, so an aspect-filled picture cannot make the view larger than it was offered.
        // One colour looks paint any solid shape as light as the note on it, so the plate is see-through there.
        (renderingMode == .fullColor ? Color(white: 0.17) : Color.white.opacity(0.15))
            .overlay {
                if note {
                    Image(systemName: "music.note")
                        .font(.title3)
                        .foregroundStyle(.white.opacity(0.5))
                }
            }
            .overlay {
                if let image {
                    Image(decorative: image, scale: 1).coverStyle()
                }
            }
            .clipped()
    }
}
