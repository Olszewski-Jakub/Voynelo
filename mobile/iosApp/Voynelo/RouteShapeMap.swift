import CoreLocation
import MapKit
import SwiftUI

/// Draws only published GTFS shape points and stop coordinates. Missing coordinates are omitted.
struct RouteShapeMap: View {
    let shape: [RouteShapePoint]
    let stops: [RouteStopCall]
    var color: String? = nil
    var serviceDate: String? = nil

    @State private var position: MapCameraPosition = .automatic
    @State private var selectedStopKey: String?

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

    private var mappedStops: [(key: String, stop: RouteStopCall, coordinate: CLLocationCoordinate2D)] {
        stops.enumerated().compactMap { index, stop in
            guard let lat = stop.lat, let lon = stop.lon, lat.isFinite, lon.isFinite,
                  (-90.0 ... 90.0).contains(lat), (-180.0 ... 180.0).contains(lon)
            else {
                return nil
            }
            return ("\(index)-\(stop.stopSequence)-\(stop.id)", stop, CLLocationCoordinate2D(latitude: lat, longitude: lon))
        }
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Map(position: $position, selection: $selectedStopKey) {
                if shapeCoordinates.count >= 2 {
                    MapPolyline(coordinates: shapeCoordinates)
                        .stroke(publishedRouteColor(color) ?? Color.secondary, lineWidth: 4)
                }
                ForEach(mappedStops, id: \.key) { item in
                    Marker(item.stop.name, coordinate: item.coordinate)
                        .tag(item.key)
                }
            }
        .mapStyle(.standard(elevation: .flat, pointsOfInterest: .excludingAll, showsTraffic: false)) // pragma: allowlist secret
            .mapControls {
                MapCompass()
                MapScaleView()
            }
            .frame(height: 220)
            .accessibilityLabel(L10n.t("map_route_shape_a11y"))
            .onAppear { frameCamera() }
            .onChange(of: shapeCoordinates.count) { _, _ in
                frameCamera()
            }
            if let selected = mappedStops.first(where: { $0.key == selectedStopKey }) {
                VStack(alignment: .leading, spacing: 8) {
                    Text(selected.stop.name)
                        .font(.headline)
                    let stopId = selected.stop.id.trimmingCharacters(in: .whitespacesAndNewlines)
                    if !stopId.isEmpty {
                        NavigationLink {
                            StopDetailScreen(stopId: stopId, stopName: selected.stop.name, serviceDate: serviceDate)
                        } label: {
                            Text(L10n.t("map_open_stop"))
                        }
                    }
                    Button(L10n.t("action_close")) {
                        selectedStopKey = nil
                    }
                }
                .padding(.horizontal, 4)
            }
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
