import SwiftUI

/// Adaptive surface chrome: Liquid Glass on iOS 26+ (when the SDK knows the API),
/// `.ultraThinMaterial` on older OS / older toolchains, opaque fill when Reduce Transparency is on.
///
/// Compile gate: `glassEffect` exists only in the iOS 26 SDK (Swift 6.2 / Xcode 26).
/// A runtime `#available` alone still fails to compile against older SDKs used by CI.
struct VoyneloGlassBackground<S: Shape>: ViewModifier { // pragma: allowlist secret
    let shape: S
    var interactive: Bool = false // pragma: allowlist secret

    @Environment(\.accessibilityReduceTransparency) private var reduceTransparency
    @Environment(\.colorScheme) private var colorScheme

    func body(content: Content) -> some View {
        if reduceTransparency {
            content.background(opaqueFill, in: shape)
        } else {
            #if compiler(>=6.2)
            if #available(iOS 26, *) {
                content.glassEffect(glassStyle, in: shape)
            } else {
                content.background(.ultraThinMaterial, in: shape)
            }
            #else
            content.background(.ultraThinMaterial, in: shape)
            #endif
        }
    }

    #if compiler(>=6.2)
    @available(iOS 26, *)
    private var glassStyle: Glass {
        interactive ? .regular.interactive() : .regular
    }
    #endif

    private var opaqueFill: Color {
        colorScheme == .dark
            ? Color(uiColor: .secondarySystemBackground)
            : Color(uiColor: .secondarySystemBackground)
    }
}

/// Full-bleed bar chrome (tab bar / map attribution strip) without a clipped shape.
struct VoyneloBarMaterial: ViewModifier { // pragma: allowlist secret
    @Environment(\.accessibilityReduceTransparency) private var reduceTransparency
    @Environment(\.colorScheme) private var colorScheme

    func body(content: Content) -> some View {
        if reduceTransparency {
            content.background(Color(uiColor: .secondarySystemBackground))
        } else {
            // System tab bars adopt Liquid Glass on iOS 26; for custom strips we keep material
            // so older OS and Reduce Transparency stay honest. glassEffect is reserved for
            // shaped overlays (selected-stop card, Live hub rows) where a Shape is required.
            content.background(.ultraThinMaterial)
        }
    }
}

extension View {
    /// Shaped glass / material for overlays and cards (map stop sheet, Live hub rows).
    func voyneloGlass<S: Shape>( // pragma: allowlist secret
        in shape: S,
        interactive: Bool = false // pragma: allowlist secret
    ) -> some View {
        modifier(VoyneloGlassBackground(shape: shape, interactive: interactive)) // pragma: allowlist secret
    }

    /// Full-width chrome strip (map attribution).
    func voyneloBarMaterial() -> some View { // pragma: allowlist secret
        modifier(VoyneloBarMaterial()) // pragma: allowlist secret
    }
}
