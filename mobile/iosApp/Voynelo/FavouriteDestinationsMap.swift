import CoreLocation
import MapKit
import SwiftUI

struct FavouriteDestinationMarker: Identifiable {
    let id: String
    let stopId: String?
    let name: String
    let coordinate: CLLocationCoordinate2D
}

/// Builds destination markers only from stored destination coordinates.
/// Missing or invalid coordinates stay off the map. The map never invents a location.
func favouriteDestinationMarkers(_ destinations: [DeviceFavouritesStore.FavouriteDestination]) -> [FavouriteDestinationMarker] {
    destinations.compactMap { destination in
        guard let coordinate = publishedStopCoordinate(destination.lat, destination.lon) else { return nil }
        let id = destination.id.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !id.isEmpty else { return nil }
        let stopId = destination.stopId?.trimmingCharacters(in: .whitespacesAndNewlines)
        return FavouriteDestinationMarker(
            id: "dest:\(id)",
            stopId: (stopId?.isEmpty == false) ? stopId : nil, // pragma: allowlist secret
            name: destination.name,
            coordinate: CLLocationCoordinate2D(latitude: coordinate.0, longitude: coordinate.1)
        )
    }
}

/// Builds map markers for favourite stops from published stop coordinates and for
/// destinations from the coordinates saved with the destination.
/// A stop whose detail has not loaded, or whose published coordinates are missing
/// or invalid, stays off the map. The map never invents a location.
func favouriteMapMarkers(
    stops: [DeviceFavouritesStore.FavouriteStop],
    destinations: [DeviceFavouritesStore.FavouriteDestination],
    stopCoordinates: [String: (Double, Double)]
) -> [FavouriteDestinationMarker] {
    let stopMarkers = stops.compactMap { stop -> FavouriteDestinationMarker? in
        let stopId = stop.id.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !stopId.isEmpty, let stored = stopCoordinates[stopId] else { return nil }
        guard let coordinate = publishedStopCoordinate(stored.0, stored.1) else { return nil }
        return FavouriteDestinationMarker(
            id: "stop:\(stopId)",
            stopId: stopId,
            name: stop.name,
            coordinate: CLLocationCoordinate2D(latitude: coordinate.0, longitude: coordinate.1)
        )
    }
    return stopMarkers + favouriteDestinationMarkers(destinations)
}

struct FavouriteDestinationsMap: View {
    let markers: [FavouriteDestinationMarker]
    @Binding var selectedDestinationId: String?

    @State private var position: MapCameraPosition = .automatic

    var body: some View {
        Map(position: $position, selection: $selectedDestinationId) {
            ForEach(markers) { marker in
                Marker(marker.name, coordinate: marker.coordinate)
                    .tag(marker.id)
            }
        }
        .mapStyle(.standard(elevation: .flat, pointsOfInterest: .excludingAll, showsTraffic: false)) // pragma: allowlist secret
        .mapControls {
            MapCompass()
            MapScaleView()
        }
        .frame(height: 220)
        .accessibilityLabel(L10n.format("favourites_map_a11y", markers.count))
        .onAppear { frameCamera() }
        .onChange(of: markers.count) { _, _ in
            frameCamera()
        }
    }

    private func frameCamera() {
        let coords = markers.map(\.coordinate)
        guard !coords.isEmpty else { return }
        if coords.count == 1 {
            position = .region(
                MKCoordinateRegion(
                    center: coords[0],
                    span: MKCoordinateSpan(latitudeDelta: 0.012, longitudeDelta: 0.012)
                )
            )
            return
        }
        var rect = MKMapRect.null
        for coordinate in coords {
            let point = MKMapPoint(coordinate)
            rect = rect.union(MKMapRect(origin: point, size: MKMapSize(width: 1, height: 1)))
        }
        position = .rect(rect.insetBy(dx: -rect.size.width * 0.35, dy: -rect.size.height * 0.35))
    }
}
