import SwiftUI

struct RootTabView: View {
    var body: some View {
        TabView {
            NearbyStopsScreen()
                .tabItem {
                    Label("Nearby", systemImage: "mappin.and.ellipse")
                }
                .accessibilityLabel("Nearby stops")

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
                .accessibilityLabel("Live vehicles and service alerts")

            CoverageScreen()
                .tabItem {
                    Label("Coverage", systemImage: "globe.europe.africa")
                }
        }
        .tint(VoyneloColors.teal) // pragma: allowlist secret
    }
}
