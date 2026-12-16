import SwiftUI

struct RootTabView: View {
    var body: some View {
        TabView {
            // Order matches Android TopDest / UX_REFINEMENT: Nearby · Favourites · Search · Plan · Live
            NearbyStopsScreen()
                .tabItem {
                    Label("Nearby", systemImage: "mappin.and.ellipse")
                }

            FavouritesScreen()
                .tabItem {
                    Label("Favourites", systemImage: "star.fill")
                }

            SearchScreen()
                .tabItem {
                    Label("Search", systemImage: "magnifyingglass")
                }

            JourneyPlannerScreen()
                .tabItem {
                    Label("Plan", systemImage: "arrow.triangle.swap")
                }

            LiveHubScreen()
                .tabItem {
                    Label("Live", systemImage: "dot.radiowaves.left.and.right")
                }
        }
        .tint(VoyneloColors.accent) // pragma: allowlist secret
        .modifier(TabBarChrome())
    }
}

/// Tab bar: system Liquid Glass on iOS 26+; ultra-thin material on earlier OS.
private struct TabBarChrome: ViewModifier {
    @Environment(\.accessibilityReduceTransparency) private var reduceTransparency

    func body(content: Content) -> some View {
        #if compiler(>=6.2)
        if #available(iOS 26, *) {
            // System TabView chrome adopts Liquid Glass; avoid stacking a second material.
            if reduceTransparency {
                content
                    .toolbarBackground(Color(uiColor: .secondarySystemBackground), for: .tabBar)
                    .toolbarBackground(.visible, for: .tabBar)
            } else {
                content
                    .toolbarBackground(.automatic, for: .tabBar)
            }
        } else {
            legacyTabBar(content)
        }
        #else
        legacyTabBar(content)
        #endif
    }

    @ViewBuilder
    private func legacyTabBar(_ content: Content) -> some View {
        if reduceTransparency {
            content
                .toolbarBackground(Color(uiColor: .secondarySystemBackground), for: .tabBar)
                .toolbarBackground(.visible, for: .tabBar)
        } else {
            content
                .toolbarBackground(.ultraThinMaterial, for: .tabBar)
                .toolbarBackground(.visible, for: .tabBar)
        }
    }
}
