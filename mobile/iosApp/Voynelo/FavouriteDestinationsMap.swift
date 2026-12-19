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
            id: id,
            stopId: (stopId?.isEmpty == false) ? stopId : nil, // pragma: allowlist secret
            name: destination.name,
            coordinate: CLLocationCoordinate2D(latitude: coordinate.0, longitude: coordinate.1)
        )
    }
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
