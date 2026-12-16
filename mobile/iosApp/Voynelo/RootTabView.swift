import SwiftUI

struct RootTabView: View {
    var body: some View {
        TabView {
            NearbyStopsScreen()
                .tabItem {
                    Label("Nearby", systemImage: "mappin.and.ellipse")
                }

            SearchScreen()
                .tabItem {
                    Label("Search", systemImage: "magnifyingglass")
                }

            JourneyPlannerScreen()
                .tabItem {
                    Label("Planner", systemImage: "arrow.triangle.swap")
                }

            FavouritesScreen()
                .tabItem {
                    Label("Favourites", systemImage: "star")
                }

            LiveHubScreen()
                .tabItem {
                    Label("Live", systemImage: "location.viewfinder")
                }

            CoverageScreen()
                .tabItem {
                    Label("Coverage", systemImage: "globe.europe.africa")
                }
        }
        .tint(VoyneloColors.accent) // pragma: allowlist secret
        .toolbarBackground(.ultraThinMaterial, for: .tabBar)
        .toolbarBackground(.visible, for: .tabBar)
    }
}
