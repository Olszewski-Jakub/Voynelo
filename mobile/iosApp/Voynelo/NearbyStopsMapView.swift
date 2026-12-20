import CoreLocation
import MapKit
import SwiftUI
#if canImport(Darwin)
import Darwin
#endif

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

struct NearbyVehicleMarker: Identifiable, Equatable, Sendable {
    let id: String
    let label: String
    let lat: Double
    let lon: Double
    let routeId: String?
    var routeShortName: String? = nil
    var tripId: String? = nil

    var coordinate: CLLocationCoordinate2D {
        CLLocationCoordinate2D(latitude: lat, longitude: lon)
    }
}

enum NearbyVehiclesPhase: Equatable {
    case notRequested
    case loading
    case shown(markers: [NearbyVehicleMarker], feedLabel: String, sourceTimestamp: String?)
    case withheld(String)
    case unavailable(offline: Bool)
}

enum NearbyVehicleHonesty {
    static func phase(
        response: BboxVehiclePositionsResponse,
        stopProviderIds: [String],
        centerLat: Double,
        centerLon: Double,
        radiusM: Int,
        viewport: MKCoordinateRegion? = nil
    ) -> NearbyVehiclesPhase {
        let operators = Array(Set(stopProviderIds.filter { !ScheduleHonesty.looksSyntheticProvider($0) }))
        if operators.count == 1 {
            let operatorId = operators[0]
            if !response.feeds.contains(where: { $0.providerId == operatorId }) {
                return .withheld(L10n.format("vehicles_operator_withheld", operatorId))
            }
        }
        if response.freshness.uppercased() == "STALE" {
            return .withheld(L10n.t("vehicles_stale_withheld"))
        }
        let scoped: [BboxVehiclePosition]
        if operators.count == 1 {
            scoped = response.vehicles.filter { $0.providerId == operators[0] }
        } else {
            scoped = response.vehicles
        }
        let markers = scoped.compactMap { vehicle -> NearbyVehicleMarker? in
            guard vehicle.lat.isFinite, vehicle.lon.isFinite,
                  (-90.0 ... 90.0).contains(vehicle.lat),
                  (-180.0 ... 180.0).contains(vehicle.lon),
                  vehicle.freshness.uppercased() == "LIVE_OPERATOR",
                  vehicleIsInsideViewport(
                    vehicle.lat,
                    vehicle.lon,
                    centerLat: centerLat,
                    centerLon: centerLon,
                    radiusM: radiusM,
                    viewport: viewport
                  )
            else {
                return nil
            }
            return NearbyVehicleMarker(
                id: vehicle.entityId,
                label: vehicle.vehicleLabel ?? vehicle.vehicleId ?? vehicle.entityId,
                lat: vehicle.lat,
                lon: vehicle.lon,
                routeId: vehicle.routeId,
                routeShortName: vehicle.routeShortName,
                tripId: vehicle.tripId
            )
        }
        if markers.isEmpty {
            let reason =
                viewport == nil
                    ? L10n.format("vehicles_none_radius", radiusM)
                    : L10n.t("vehicles_none_viewport")
            return .withheld(reason)
        }
        let lead = response.feeds.first
        let synthetic = lead.map { ScheduleHonesty.looksSyntheticProvider($0.providerId) } ?? false // pragma: allowlist secret
        let feedLabel =
            synthetic
            ? L10n.t("vehicles_synthetic_label")
            : (lead.map { L10n.format("vehicles_provider_positions", $0.providerId) } ?? L10n.t("vehicles_viewport_label"))
        return .shown(
            markers: markers,
            feedLabel: feedLabel,
            sourceTimestamp: lead?.sourceTimestamp
        )
    }

    static func filter(_ markers: [NearbyVehicleMarker], routeId: String?) -> [NearbyVehicleMarker] {
        let selected = routeId?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        guard !selected.isEmpty else { return markers }
        return markers.filter { marker in
            let markerRoute = marker.routeId?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
            return !markerRoute.isEmpty &&
                (markerRoute == selected || markerRoute.hasSuffix(selected) || selected.hasSuffix(markerRoute))
        }
    }

    private static func vehicleIsInsideViewport(
        _ lat: Double,
        _ lon: Double,
        centerLat: Double,
        centerLon: Double,
        radiusM: Int,
        viewport: MKCoordinateRegion?
    ) -> Bool {
        if let viewport {
            let halfLat = viewport.span.latitudeDelta / 2
            let halfLon = viewport.span.longitudeDelta / 2
            let minLat = viewport.center.latitude - halfLat
            let maxLat = viewport.center.latitude + halfLat
            let minLon = viewport.center.longitude - halfLon
            let maxLon = viewport.center.longitude + halfLon
            return (minLat ... maxLat).contains(lat) && (minLon ... maxLon).contains(lon)
        }
        return distanceMetres(centerLat, centerLon, lat, lon) <= Double(radiusM)
    }

    private static func distanceMetres(
        _ lat1: Double,
        _ lon1: Double,
        _ lat2: Double,
        _ lon2: Double
    ) -> Double {
        let earth = 6_371_008.8
        let dLat = (lat2 - lat1) * .pi / 180.0
        let dLon = (lon2 - lon1) * .pi / 180.0
        let a =
            sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1 * .pi / 180.0) * cos(lat2 * .pi / 180.0) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * earth * asin(min(1, sqrt(a)))
    }
}

/// Apple Maps (MapKit) view of nearby stops. Only API stop coordinates, the query origin,
/// and fresh GPS vehicle markers are drawn. Missing GPS means no vehicle marker.
struct NearbyStopsMapView: View {
    let stops: [NearbyStop]
    let vehicles: [NearbyVehicleMarker]
    let origin: DemoCoordinate
    let originIsDevice: Bool
    @Binding var selectedStopId: String?
    @Binding var selectedVehicleId: String?
    var onVisibleRegion: ((MKCoordinateRegion) -> Void)? = nil

    @State private var position: MapCameraPosition = .automatic

    private var originCoordinate: CLLocationCoordinate2D {
        CLLocationCoordinate2D(latitude: origin.lat, longitude: origin.lon)
    }

    private var mapSelection: Binding<String?> {
        Binding(
            get: {
                if let vehicleId = selectedVehicleId {
                    return "vehicle:\(vehicleId)"
                }
                return selectedStopId
            },
            set: { value in
                if let value, value.hasPrefix("vehicle:") {
                    selectedVehicleId = String(value.dropFirst("vehicle:".count))
                    selectedStopId = nil
                } else {
                    selectedStopId = value
                    selectedVehicleId = nil
                }
            }
        )
    }

    var body: some View {
        Map(position: $position, selection: mapSelection) {
            Annotation(
                originIsDevice ? L10n.t("map_your_location") : L10n.t("map_query_origin"),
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

            ForEach(vehicles) { vehicle in
                Annotation(vehicle.label, coordinate: vehicle.coordinate, anchor: .center) {
                    VehicleMapMarker()
                }
                .tag("vehicle:\(vehicle.id)")
            }
        }
        .mapStyle(.standard(elevation: .flat, pointsOfInterest: .excludingAll, showsTraffic: false)) // pragma: allowlist secret
        .mapControls {
            MapCompass()
            MapScaleView()
        }
        .accessibilityLabel(L10n.t("map_nearby_a11y"))
        .onAppear { frameCamera(animated: false) } // pragma: allowlist secret
        .onChange(of: framingKey) { _, _ in
            frameCamera(animated: true)
        }
        .onMapCameraChange(frequency: .onEnd) { context in
            onVisibleRegion?(context.region)
        }
    }

    private var framingKey: String {
        // Vehicle ids stay out of the framing key so a viewport refetch does not undo a pan.
        ([origin.label, "\(origin.lat),\(origin.lon)"] + stops.map(\.id).sorted())
            .joined(separator: "|")
    }

    private func frameCamera(animated: Bool) {
        var coords = stops.compactMap(\.mapCoordinate)
        coords.append(contentsOf: vehicles.map(\.coordinate))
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

private struct VehicleMapMarker: View {
    var body: some View {
        Image(systemName: "bus.fill")
            .font(.system(size: 14, weight: .semibold))
            .foregroundStyle(VoyneloColors.onAccent) // pragma: allowlist secret
            .padding(6)
            .background(VoyneloColors.accent, in: Circle()) // pragma: allowlist secret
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
