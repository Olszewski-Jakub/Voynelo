import SwiftUI
import UIKit

enum VoyneloColors { // pragma: allowlist secret
    static let teal = Color(red: 7 / 255, green: 63 / 255, blue: 60 / 255)
    static let aqua = Color(red: 94 / 255, green: 234 / 255, blue: 212 / 255)
    static let mist = Color(red: 242 / 255, green: 247 / 255, blue: 246 / 255)

    static var bannerFill: Color {
        Color(uiColor: UIColor { traits in
            traits.userInterfaceStyle == .dark
                ? UIColor(white: 0.14, alpha: 1)
                : UIColor(red: 230 / 255, green: 240 / 255, blue: 238 / 255, alpha: 1)
        })
    }

    static let uiTeal = UIColor(red: 7 / 255, green: 63 / 255, blue: 60 / 255, alpha: 1)
    static let uiAqua = UIColor(red: 94 / 255, green: 234 / 255, blue: 212 / 255, alpha: 1)

    /// Tint for tabs, icons and prominent buttons. Deep teal on black is ~1.6:1, so dark mode uses aqua.
    static let accent = adaptive(light: 0x073F3C, dark: 0x5EEAD4)
    /// Label colour on an `accent` fill (white on aqua would fail contrast in dark mode).
    static let onAccent = adaptive(light: 0xFFFFFF, dark: 0x073F3C)

    /// UIKit accent for MapLibre ornaments (matches SwiftUI `accent`).
    static let uiAccent = UIColor { traits in
        traits.userInterfaceStyle == .dark ? uiAqua : uiTeal
    }

    /// Foreground drawn on top of `uiAccent` fills in MapLibre annotation views.
    static let uiOnAccent = UIColor { traits in
        traits.userInterfaceStyle == .dark ? uiTeal : .white
    }

    /// Mirrors the Android `freshnessBadgeColors` palette; every pair is >= 4.5:1 (enforced by Android ContrastTest).
    static func freshnessColors(_ freshness: ObservationFreshness) -> (fill: Color, text: Color) {
        switch freshness {
        case .liveOperator:
            return (adaptive(light: 0xCCF5EE, dark: 0x0F5C57), adaptive(light: 0x073F3C, dark: 0xB8F7EC))
        case .predicted:
            return (adaptive(light: 0xDDE7FF, dark: 0x23395F), adaptive(light: 0x1A3A7A, dark: 0xD6E2FF))
        case .scheduled:
            return (adaptive(light: 0xE6ECEB, dark: 0x22302E), adaptive(light: 0x33413F, dark: 0xD3DEDC))
        case .stale:
            return (adaptive(light: 0xFFE8C2, dark: 0x4A3200), adaptive(light: 0x5C3700, dark: 0xFFDDB0))
        case .cancelled:
            return (adaptive(light: 0xF9DEDC, dark: 0x601410), adaptive(light: 0x8C1D18, dark: 0xF9DEDC))
        case .unknown:
            return (adaptive(light: 0xECEFEE, dark: 0x1F2A29), adaptive(light: 0x3F4F4C, dark: 0xC3CFCD))
        }
    }

    private static func adaptive(light: UInt32, dark: UInt32) -> Color {
        Color(uiColor: UIColor { traits in
            VoyneloColors.uiColor(hex: traits.userInterfaceStyle == .dark ? dark : light) // pragma: allowlist secret
        })
    }

    private static func uiColor(hex: UInt32) -> UIColor {
        UIColor(
            red: CGFloat((hex >> 16) & 0xFF) / 255,
            green: CGFloat((hex >> 8) & 0xFF) / 255,
            blue: CGFloat(hex & 0xFF) / 255,
            alpha: 1
        )
    }
}

struct VoyneloBackground: ViewModifier { // pragma: allowlist secret
    @Environment(\.colorScheme) private var colorScheme

    func body(content: Content) -> some View {
        content
            .background(colorScheme == .dark ? Color.black : VoyneloColors.mist) // pragma: allowlist secret
    }
}

extension View {
    func voyneloScreenBackground() -> some View { // pragma: allowlist secret
        modifier(VoyneloBackground()) // pragma: allowlist secret
    }
}
