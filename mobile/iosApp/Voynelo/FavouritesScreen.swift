import SwiftUI

struct FavouritesScreen: View {
    @State private var store = DeviceFavouritesStore.shared

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                DemoBannerView()
                if store.isEmpty {
                    EmptyStateView(
                        title: "No favourites yet",
                        detail: "Star a stop, route, or destination. Favourites are stored on this device only and survive app restarts."
                    )
                } else {
                    List {
                        Section {
                            Text("Saved on this device only — never synced to a server.")
                                .font(.caption)
                                .foregroundStyle(.secondary)
                                .accessibilityLabel("Favourites are local only and never synced to a server")
                        }
                        if !store.stops.isEmpty {
                            Section("Stops") {
                                ForEach(Array(store.stops.enumerated()), id: \.element.id) { index, stop in
                                    stopRow(stop: stop, index: index)
                                }
                            }
                        }
                        if !store.routes.isEmpty {
                            Section("Routes") {
                                ForEach(Array(store.routes.enumerated()), id: \.element.id) { index, route in
                                    routeRow(route: route, index: index)
                                }
                            }
                        }
                        if !store.destinations.isEmpty {
                            Section("Destinations") {
                                ForEach(Array(store.destinations.enumerated()), id: \.element.id) { index, destination in
                                    destinationRow(destination: destination, index: index)
                                }
                            }
                        }
                    }
                    .listStyle(.plain)
                }
            }
            .navigationTitle("Favourites")
        }
    }

    @ViewBuilder
    private func stopRow(stop: DeviceFavouritesStore.FavouriteStop, index: Int) -> some View {
        HStack(spacing: 8) {
            NavigationLink {
                StopDetailScreen(stopId: stop.id, stopName: stop.name)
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
            .accessibilityHint("Opens stop details. Swipe actions include Remove.")

            reorderControls(
                canMoveUp: index > 0,
                canMoveDown: index < store.stops.count - 1,
                name: stop.name,
                onMoveUp: { store.moveStop(id: stop.id, delta: -1) },
                onMoveDown: { store.moveStop(id: stop.id, delta: 1) }
            )
        }
        .padding(.vertical, 4)
        .voyneloGlass(in: RoundedRectangle(cornerRadius: 12, style: .continuous)) // pragma: allowlist secret
        .listRowInsets(EdgeInsets(top: 6, leading: 12, bottom: 6, trailing: 12))
        .listRowSeparator(.hidden)
        .listRowBackground(Color.clear)
        .swipeActions(edge: .trailing, allowsFullSwipe: true) {
            Button(role: .destructive) {
                store.remove(id: stop.id)
            } label: {
                Label("Remove", systemImage: "trash")
            }
        }
    }

    @ViewBuilder
    private func routeRow(route: DeviceFavouritesStore.FavouriteRoute, index: Int) -> some View {
        HStack(spacing: 8) {
            NavigationLink {
                RouteDetailScreen(routeId: route.id, titleHint: route.displayName)
            } label: {
                VStack(alignment: .leading, spacing: 2) {
                    Text(route.displayName).font(.headline)
                    Text(route.id)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                }
            }
            .accessibilityLabel("Favourite route \(route.displayName)")
            .accessibilityHint("Opens route detail. Swipe actions include Remove.")

            reorderControls(
                canMoveUp: index > 0,
                canMoveDown: index < store.routes.count - 1,
                name: route.displayName,
                onMoveUp: { store.moveRoute(id: route.id, delta: -1) },
                onMoveDown: { store.moveRoute(id: route.id, delta: 1) }
            )
        }
        .padding(.vertical, 4)
        .voyneloGlass(in: RoundedRectangle(cornerRadius: 12, style: .continuous)) // pragma: allowlist secret
        .listRowInsets(EdgeInsets(top: 6, leading: 12, bottom: 6, trailing: 12))
        .listRowSeparator(.hidden)
        .listRowBackground(Color.clear)
        .swipeActions(edge: .trailing, allowsFullSwipe: true) {
            Button(role: .destructive) {
                store.removeRoute(id: route.id)
            } label: {
                Label("Remove", systemImage: "trash")
            }
        }
    }

    @ViewBuilder
    private func destinationRow(destination: DeviceFavouritesStore.FavouriteDestination, index: Int) -> some View {
        HStack(spacing: 8) {
            if let stopId = destination.stopId, !stopId.isEmpty {
                NavigationLink {
                    StopDetailScreen(stopId: stopId, stopName: destination.name)
                } label: {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(destination.name).font(.headline)
                        Text(stopId)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                            .lineLimit(1)
                    }
                }
                .accessibilityLabel("Favourite destination \(destination.name)")
                .accessibilityHint("Opens stop details. Swipe actions include Remove.")
            } else {
                VStack(alignment: .leading, spacing: 2) {
                    Text(destination.name).font(.headline)
                    Text(destination.id)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                }
                .accessibilityLabel("Favourite destination \(destination.name)")
            }

            reorderControls(
                canMoveUp: index > 0,
                canMoveDown: index < store.destinations.count - 1,
                name: destination.name,
                onMoveUp: { store.moveDestination(id: destination.id, delta: -1) },
                onMoveDown: { store.moveDestination(id: destination.id, delta: 1) }
            )
        }
        .padding(.vertical, 4)
        .voyneloGlass(in: RoundedRectangle(cornerRadius: 12, style: .continuous)) // pragma: allowlist secret
        .listRowInsets(EdgeInsets(top: 6, leading: 12, bottom: 6, trailing: 12))
        .listRowSeparator(.hidden)
        .listRowBackground(Color.clear)
        .swipeActions(edge: .trailing, allowsFullSwipe: true) {
            Button(role: .destructive) {
                store.removeDestination(id: destination.id)
            } label: {
                Label("Remove", systemImage: "trash")
            }
        }
    }

    private func reorderControls(
        canMoveUp: Bool,
        canMoveDown: Bool,
        name: String,
        onMoveUp: @escaping () -> Void,
        onMoveDown: @escaping () -> Void
    ) -> some View {
        HStack(spacing: 0) {
            if canMoveUp {
                Button(action: onMoveUp) {
                    Image(systemName: "chevron.up")
                        .font(.body.weight(.semibold))
                        .frame(width: 36, height: 36)
                }
                .buttonStyle(.borderless)
                .accessibilityLabel("Move \(name) up")
            }
            if canMoveDown {
                Button(action: onMoveDown) {
                    Image(systemName: "chevron.down")
                        .font(.body.weight(.semibold))
                        .frame(width: 36, height: 36)
                }
                .buttonStyle(.borderless)
                .accessibilityLabel("Move \(name) down")
            }
        }
        .foregroundStyle(.secondary)
    }
}
