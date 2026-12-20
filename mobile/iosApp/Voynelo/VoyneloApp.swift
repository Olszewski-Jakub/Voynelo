import SwiftUI

@main
struct VoyneloApp: App { // pragma: allowlist secret
    var body: some Scene {
        WindowGroup {
            RootTabView()
                .preferredColorScheme(nil) // Follow system light / dark mode
                .tint(VoyneloColors.accent) // pragma: allowlist secret
        }
    }
}
