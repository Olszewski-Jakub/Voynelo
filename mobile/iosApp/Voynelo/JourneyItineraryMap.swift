import CoreLocation
import MapKit
import SwiftUI

/// A published planner stop marker. The open id is the canonical schedule stop id.
/// A blank canonical id stays on the marker and leaves the open action absent.
struct JourneyStopMarker: Identifiable {
    let id: String
    let stopId: String?
    let name: String
    let coordinate: CLLocationCoordinate2D
    let serviceDate: String?
}

/// Builds stop markers only from published schedule coordinates and canonical stop ids.
/// OTP stop ids are not used as destinations. Missing coordinates are omitted.
func journeyStopMarkers(_ itinerary: JourneyItinerary) -> [JourneyStopMarker] {
    var markers: [JourneyStopMarker] = []
    var seen = Set<String>()

    func add(stopId: String?, name: String?, fallbackName: String?, lat: Double?, lon: Double?, serviceDate: String?) {
        guard let coordinate = publishedStopCoordinate(lat, lon) else { return }
        let canonical = stopId?.trimmingCharacters(in: .whitespacesAndNewlines)
        let openId = (canonical?.isEmpty == false) ? canonical : nil // pragma: allowlist secret
        let trimmedName = name?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        let trimmedFallback = fallbackName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        let label = !trimmedName.isEmpty ? trimmedName : (!trimmedFallback.isEmpty ? trimmedFallback : "Stop")
        let key = openId ?? "\(label)-\(coordinate.0)-\(coordinate.1)"
        guard seen.insert(key).inserted else { return }
        let date = serviceDate?.trimmingCharacters(in: .whitespacesAndNewlines)
        markers.append(
            JourneyStopMarker(
                id: key,
                stopId: openId,
                name: label,
                coordinate: CLLocationCoordinate2D(latitude: coordinate.0, longitude: coordinate.1),
                serviceDate: (date?.isEmpty == false) ? date : nil // pragma: allowlist secret
            )
        )
    }

    for leg in itinerary.legs {
        let serviceDate = publishedPlannerMarkerDate(leg)
        add(stopId: leg.fromCanonicalStopId, name: leg.fromName, fallbackName: leg.fromStopId, lat: leg.fromLat, lon: leg.fromLon, serviceDate: serviceDate)
        for stop in leg.intermediateStops ?? [] {
            add(stopId: stop.id, name: stop.name, fallbackName: nil, lat: stop.lat, lon: stop.lon, serviceDate: serviceDate)
        }
        add(stopId: leg.toCanonicalStopId, name: leg.toName, fallbackName: leg.toStopId, lat: leg.toLat, lon: leg.toLon, serviceDate: serviceDate)
    }
    return markers
}


/// Published leg service date, or the leg start date in the published timezone.
/// A missing date and start leave the open on the current board.
func publishedPlannerMarkerDate(_ leg: JourneyLeg) -> String? {
    let published = leg.serviceDate?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    if !published.isEmpty { return published }
    guard let start = leg.startTime, let instant = ISO8601DateFormatter().date(from: start) else { return nil }
    let formatter = DateFormatter()
    formatter.calendar = Calendar(identifier: .gregorian)
    formatter.locale = Locale(identifier: "en_US_POSIX")
    formatter.timeZone = TimeZone(identifier: plannerDisplayTimeZone(leg.timeZone)) ?? .gmt
    formatter.dateFormat = "yyyy-MM-dd"
    return formatter.string(from: instant)
}

/// Draws only OTP-published leg geometry. Missing geometry is omitted; the map
/// never invents a straight line between the leg endpoints.
struct JourneyItineraryMap: View {
    let itinerary: JourneyItinerary

    @State private var position: MapCameraPosition = .automatic
    @State private var selectedStopKey: String?

    private var stopMarkers: [JourneyStopMarker] {
        journeyStopMarkers(itinerary)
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
        VStack(alignment: .leading, spacing: 8) {
            Map(position: $position, selection: $selectedStopKey) {
                ForEach(drawableLegs, id: \.id) { leg in
                    MapPolyline(coordinates: leg.coordinates)
                        .stroke(leg.walk ? Color.secondary : (publishedRouteColor(leg.color) ?? Color.secondary), lineWidth: 4)
                }
                ForEach(stopMarkers) { marker in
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
            .accessibilityLabel(L10n.t("map_journey_geometry_a11y"))
            .onAppear { frameCamera() }
            .onChange(of: drawableLegs.count) { _, _ in
                frameCamera()
            }
            if let selected = stopMarkers.first(where: { $0.id == selectedStopKey }) {
                VStack(alignment: .leading, spacing: 8) {
                    Text(selected.name)
                        .font(.headline)
                    if let stopId = selected.stopId {
                        NavigationLink {
                            StopDetailScreen(stopId: stopId, stopName: selected.name, serviceDate: selected.serviceDate)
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
