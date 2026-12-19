import CoreLocation
import MapKit
import SwiftUI

/// Draws only OTP-published leg geometry. Missing geometry is omitted; the map
/// never invents a straight line between the leg endpoints.
struct JourneyItineraryMap: View {
    let itinerary: JourneyItinerary

    @State private var position: MapCameraPosition = .automatic

    private var stopMarkers: [(id: String, name: String, coordinate: CLLocationCoordinate2D)] {
        var markers: [(id: String, name: String, coordinate: CLLocationCoordinate2D)] = []
        var seen = Set<String>()
        for leg in itinerary.legs {
            if let coordinate = publishedStopCoordinate(leg.fromLat, leg.fromLon) {
                let name = leg.fromName?.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty == false // pragma: allowlist secret
                    ? (leg.fromName ?? "Stop")
                    : (leg.fromStopId ?? "Stop")
                let id = "\(name)-\(coordinate.0)-\(coordinate.1)"
                if seen.insert(id).inserted {
                    markers.append((id, name, CLLocationCoordinate2D(latitude: coordinate.0, longitude: coordinate.1)))
                }
            }
            for stop in leg.intermediateStops ?? [] {
                if let coordinate = publishedStopCoordinate(stop.lat, stop.lon) {
                    let id = "\(stop.name)-\(coordinate.0)-\(coordinate.1)"
                    if seen.insert(id).inserted {
                        markers.append((id, stop.name, CLLocationCoordinate2D(latitude: coordinate.0, longitude: coordinate.1)))
                    }
                }
            }
            if let coordinate = publishedStopCoordinate(leg.toLat, leg.toLon) {
                let name = leg.toName?.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty == false // pragma: allowlist secret
                    ? (leg.toName ?? "Stop")
                    : (leg.toStopId ?? "Stop")
                let id = "\(name)-\(coordinate.0)-\(coordinate.1)"
                if seen.insert(id).inserted {
                    markers.append((id, name, CLLocationCoordinate2D(latitude: coordinate.0, longitude: coordinate.1)))
                }
            }
        }
        return markers
    }

    private var drawableLegs: [(id: String, coordinates: [CLLocationCoordinate2D], walk: Bool, color: String?)] {
        itinerary.legs.compactMap { leg in
            let coordinates = leg.publishedGeometry.compactMap { point -> CLLocationCoordinate2D? in
                guard point.lat.isFinite, point.lon.isFinite,
                      (-90.0 ... 90.0).contains(point.lat), (-180.0 ... 180.0).contains(point.lon)
                else {
                    return nil
                }
                return CLLocationCoordinate2D(latitude: point.lat, longitude: point.lon)
            }
            guard coordinates.count >= 2 else { return nil }
            return (leg.id, coordinates, leg.mode.uppercased() == "WALK", leg.color)
        }
    }

    var body: some View {
        Map(position: $position) {
            ForEach(drawableLegs, id: \.id) { leg in
                MapPolyline(coordinates: leg.coordinates)
                    .stroke(leg.walk ? Color.secondary : (publishedRouteColor(leg.color) ?? Color.secondary), lineWidth: 4)
            }
            ForEach(stopMarkers, id: \.id) { marker in
                Marker(marker.name, coordinate: marker.coordinate)
            }
        }
        .mapStyle(.standard(elevation: .flat, pointsOfInterest: .excludingAll, showsTraffic: false)) // pragma: allowlist secret
        .mapControls {
            MapCompass()
            MapScaleView()
        }
        .accessibilityLabel(L10n.t("map_journey_geometry_a11y"))
        .onAppear { frameCamera() }
        .onChange(of: drawableLegs.count) { _, _ in
            frameCamera()
        }
    }

    private func frameCamera() {
        let coords = drawableLegs.flatMap(\.coordinates) + stopMarkers.map(\.coordinate)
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
