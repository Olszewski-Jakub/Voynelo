import SwiftUI

enum VoyneloColors { // pragma: allowlist secret
    static let teal = Color(red: 7 / 255, green: 63 / 255, blue: 60 / 255)
    static let aqua = Color(red: 94 / 255, green: 234 / 255, blue: 212 / 255)
    static let mist = Color(red: 242 / 255, green: 247 / 255, blue: 246 / 255)
}

struct VoyneloBackground: ViewModifier { // pragma: allowlist secret
    @Environment(\.colorScheme) private var colorScheme

    func body(content: Content) -> some View {
        content
            .background(colorScheme == .dark ? Color.black : VoyneloColors.mist) // pragma: allowlist secret
    }
}
