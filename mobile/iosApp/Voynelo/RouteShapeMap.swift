import CoreLocation
import MapKit
import SwiftUI

/// Draws only published GTFS shape points and stop coordinates. Missing coordinates are omitted.
struct RouteShapeMap: View {
    let shape: [RouteShapePoint]
    let stops: [RouteStopCall]
    var color: String? = nil

    @State private var position: MapCameraPosition = .automatic

    private var shapeCoordinates: [CLLocationCoordinate2D] {
        shape.compactMap { point in
            guard point.lat.isFinite, point.lon.isFinite,
                  (-90.0 ... 90.0).contains(point.lat), (-180.0 ... 180.0).contains(point.lon)
            else {
                return nil
            }
            return CLLocationCoordinate2D(latitude: point.lat, longitude: point.lon)
        }
    }

    var body: some View {
        Map(position: $position) {
            if shapeCoordinates.count >= 2 {
                MapPolyline(coordinates: shapeCoordinates)
                    .stroke(publishedRouteColor(color) ?? Color.secondary, lineWidth: 4)
            }
            ForEach(Array(stops.enumerated()), id: \.offset) { _, stop in
                if let lat = stop.lat, let lon = stop.lon, lat.isFinite, lon.isFinite,
                   (-90.0 ... 90.0).contains(lat), (-180.0 ... 180.0).contains(lon)
                {
                    Marker(stop.name, coordinate: CLLocationCoordinate2D(latitude: lat, longitude: lon))
                }
            }
        }
        .mapStyle(.standard(elevation: .flat, pointsOfInterest: .excludingAll, showsTraffic: false)) // pragma: allowlist secret
        .mapControls {
            MapCompass()
            MapScaleView()
        }
        .accessibilityLabel(L10n.t("map_route_shape_a11y"))
        .onAppear { frameCamera() }
        .onChange(of: shapeCoordinates.count) { _, _ in
            frameCamera()
        }
    }

    private func frameCamera() {
        let coords = shapeCoordinates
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
