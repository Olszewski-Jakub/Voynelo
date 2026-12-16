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

    /// Teal on light backgrounds, aqua on dark — keeps brand accents legible in both modes.
    static let uiAccent = UIColor { traits in
        traits.userInterfaceStyle == .dark ? uiAqua : uiTeal
    }

    /// Foreground drawn on top of `accent` fills.
    static let uiOnAccent = UIColor { traits in
        traits.userInterfaceStyle == .dark ? uiTeal : .white
    }

    static var accent: Color { Color(uiColor: uiAccent) }
    static var onAccent: Color { Color(uiColor: uiOnAccent) }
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
