import SwiftUI

struct FavouritesScreen: View {
    @State private var store = DeviceFavouritesStore.shared

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                DemoBannerView()
                if store.stops.isEmpty {
                    EmptyStateView(
                        title: "No favourites yet",
                        detail: "Star a stop from Nearby or Search. Favourites are stored on this device only and survive app restarts."
                    )
                } else {
                    List(store.stops) { stop in
                        NavigationLink {
                            StopDeparturesScreen(stopId: stop.id, stopName: stop.name)
                        } label: {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(stop.name).font(.headline)
                                Text(stop.id)
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                                    .lineLimit(1)
                            }
                        }
                        .accessibilityLabel("Favourite stop \(stop.name)")
                        .accessibilityHint("Opens departures. Swipe actions include Remove.")
                        .swipeActions(edge: .trailing, allowsFullSwipe: true) {
                            Button(role: .destructive) {
                                store.remove(id: stop.id)
                            } label: {
                                Label("Remove", systemImage: "trash")
                            }
                        }
                    }
                    .listStyle(.plain)
                }
            }
            .navigationTitle("Favourites")
        }
    }
}
