import CoreLocation
import MapKit
import SwiftUI

extension NearbyStop {
    /// Coordinate exactly as published by the API, or nil. Stops without one are never plotted.
    var mapCoordinate: CLLocationCoordinate2D? {
        guard let lat, let lon, lat.isFinite, lon.isFinite,
              (-90.0 ... 90.0).contains(lat), (-180.0 ... 180.0).contains(lon)
        else {
            return nil
        }
        return CLLocationCoordinate2D(latitude: lat, longitude: lon)
    }
}

/// Apple Maps (MapKit) view of nearby stops. Only API stop coordinates and the query origin are drawn —
/// no vehicles, no device-GPS puck, no invented ETAs.
struct NearbyStopsMapView: View {
    let stops: [NearbyStop]
    let origin: DemoCoordinate
    let originIsDevice: Bool
    @Binding var selectedStopId: String?

    @State private var position: MapCameraPosition = .automatic

    private var originCoordinate: CLLocationCoordinate2D {
        CLLocationCoordinate2D(latitude: origin.lat, longitude: origin.lon)
    }

    var body: some View {
        Map(position: $position, selection: $selectedStopId) {
            Annotation(
                originIsDevice ? "Your location" : "Query origin",
                coordinate: originCoordinate,
                anchor: .center
            ) {
                OriginMarker(isDevice: originIsDevice)
            }

            ForEach(stops) { stop in
                if let coordinate = stop.mapCoordinate {
                    Annotation(stop.name, coordinate: coordinate, anchor: .center) {
                        StopMarker(selected: selectedStopId == stop.id)
                    }
                    .tag(stop.id)
                }
            }
        }
        .mapStyle(.standard(elevation: .flat, pointsOfInterest: .excludingAll, showsTraffic: false)) // pragma: allowlist secret
        .mapControls {
            MapCompass()
            MapScaleView()
        }
        .accessibilityLabel("Map of nearby stops")
        .onAppear { frameCamera(animated: false) } // pragma: allowlist secret
        .onChange(of: framingKey) { _, _ in
            frameCamera(animated: true)
        }
    }

    private var framingKey: String {
        ([origin.label, "\(origin.lat),\(origin.lon)"] + stops.map(\.id).sorted())
            .joined(separator: "|")
    }

    private func frameCamera(animated: Bool) {
        var coords = stops.compactMap(\.mapCoordinate)
        coords.append(originCoordinate)
        guard !coords.isEmpty else { return }
        if coords.count == 1 {
            let region = MKCoordinateRegion(
                center: coords[0],
                span: MKCoordinateSpan(latitudeDelta: 0.012, longitudeDelta: 0.012)
            )
            withAnimation(animated ? .easeInOut(duration: 0.25) : nil) {
                position = .region(region)
            }
            return
        }
        var rect = MKMapRect.null
        for coordinate in coords {
            let point = MKMapPoint(coordinate)
            rect = rect.union(MKMapRect(origin: point, size: MKMapSize(width: 1, height: 1)))
        }
        withAnimation(animated ? .easeInOut(duration: 0.25) : nil) {
            position = .rect(rect.insetBy(dx: -rect.size.width * 0.35, dy: -rect.size.height * 0.35))
        }
    }
}

private struct StopMarker: View {
    let selected: Bool

    var body: some View {
        ZStack {
            Circle()
                .fill(VoyneloColors.onAccent) // pragma: allowlist secret
                .frame(width: selected ? 28 : 22, height: selected ? 28 : 22)
                .shadow(color: .black.opacity(0.25), radius: 2, y: 1)
            Circle()
                .fill(VoyneloColors.accent) // pragma: allowlist secret
                .frame(width: selected ? 18 : 14, height: selected ? 18 : 14)
        }
        .accessibilityHidden(true)
    }
}

private struct OriginMarker: View {
    let isDevice: Bool

    var body: some View {
        Image(systemName: isDevice ? "location.circle.fill" : "scope")
            .symbolRenderingMode(.hierarchical)
            .font(.system(size: 26, weight: .semibold))
            .foregroundStyle(VoyneloColors.accent) // pragma: allowlist secret
            .accessibilityHidden(true)
    }
}
