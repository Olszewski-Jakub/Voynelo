import SwiftUI

@main
struct VoyneloApp: App { // pragma: allowlist secret
    var body: some Scene {
        WindowGroup {
            CoverageScreen()
                .tint(VoyneloColors.teal) // pragma: allowlist secret
        }
    }
}
