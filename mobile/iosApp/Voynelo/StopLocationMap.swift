import CoreLocation
import MapKit
import SwiftUI

/// Draws one marker only when the published stop coordinates are finite and in range.
/// Missing or invalid coordinates draw nothing. The map never invents a location.
struct StopLocationMap: View {
    let name: String
    let lat: Double?
    let lon: Double?

    @State private var position: MapCameraPosition = .automatic

    var body: some View {
        if let coordinate = publishedStopCoordinate(lat, lon) {
            Map(position: $position) {
                Marker(name, coordinate: CLLocationCoordinate2D(latitude: coordinate.0, longitude: coordinate.1))
            }
            .mapStyle(.standard(elevation: .flat, pointsOfInterest: .excludingAll, showsTraffic: false)) // pragma: allowlist secret
            .mapControls {
                MapCompass()
                MapScaleView()
            }
            .frame(height: 180)
            .accessibilityLabel(L10n.t("map_stop_location_a11y"))
            .onAppear {
                position = .region(
                    MKCoordinateRegion(
                        center: CLLocationCoordinate2D(latitude: coordinate.0, longitude: coordinate.1),
                        span: MKCoordinateSpan(latitudeDelta: 0.012, longitudeDelta: 0.012)
                    )
                )
            }
        }
    }
}
