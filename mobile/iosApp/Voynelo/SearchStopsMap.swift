import CoreLocation
import MapKit
import SwiftUI

struct SearchStopMarker: Identifiable {
    let id: String
    let name: String
    let coordinate: CLLocationCoordinate2D
}

/// Builds search markers only from published stop coordinates.
/// Missing or invalid coordinates stay off the map. The map never invents a location.
func searchStopMarkers(_ stops: [SearchStopHit]) -> [SearchStopMarker] {
    stops.compactMap { stop in
        guard let coordinate = publishedStopCoordinate(stop.lat, stop.lon) else { return nil }
        let id = stop.id.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !id.isEmpty else { return nil }
        return SearchStopMarker(
            id: id,
            name: stop.name,
            coordinate: CLLocationCoordinate2D(latitude: coordinate.0, longitude: coordinate.1)
        )
    }
}

struct SearchStopsMap: View {
    let markers: [SearchStopMarker]
    @Binding var selectedStopId: String?

    @State private var position: MapCameraPosition = .automatic

    var body: some View {
        Map(position: $position, selection: $selectedStopId) {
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
        .accessibilityLabel(L10n.format("search_map_a11y", markers.count))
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
