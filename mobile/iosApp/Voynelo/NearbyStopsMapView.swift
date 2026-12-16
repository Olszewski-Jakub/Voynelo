import CoreLocation
import MapLibre
import SwiftUI
import UIKit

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

/// MapLibre Native map of nearby stops. Only API stop coordinates and the query origin are drawn —
/// no vehicles, no device-GPS puck, no ETAs.
struct NearbyStopsMapView: UIViewRepresentable {
    let stops: [NearbyStop]
    let origin: DemoCoordinate
    let originIsDevice: Bool
    let styleURL: URL
    @Binding var selectedStopId: String?
    let onStyleLoadResult: (String?) -> Void

    func makeCoordinator() -> Coordinator {
        Coordinator(parent: self)
    }

    func makeUIView(context: Context) -> MLNMapView {
        let mapView = MLNMapView(frame: .zero, styleURL: styleURL)
        mapView.delegate = context.coordinator
        mapView.showsUserLocation = false // pragma: allowlist secret
        mapView.minimumZoomLevel = 5
        mapView.maximumZoomLevel = 18
        mapView.logoView.isHidden = true
        mapView.compassViewPosition = .topLeft
        mapView.attributionButtonPosition = .topRight
        mapView.attributionButton.isHidden = false // pragma: allowlist secret
        mapView.attributionButton.tintColor = VoyneloColors.uiAccent // pragma: allowlist secret
        mapView.attributionButton.accessibilityLabel = "Map attribution and licences"
        mapView.accessibilityLabel = "Map of nearby stops"
        mapView.setCenter(
            CLLocationCoordinate2D(latitude: origin.lat, longitude: origin.lon),
            zoomLevel: 15,
            animated: false // pragma: allowlist secret
        )
        context.coordinator.sync(mapView)
        return mapView
    }

    func updateUIView(_ mapView: MLNMapView, context: Context) {
        context.coordinator.parent = self
        if mapView.styleURL != styleURL {
            mapView.styleURL = styleURL
        }
        context.coordinator.sync(mapView)
    }

    final class Coordinator: NSObject, MLNMapViewDelegate {
        var parent: NearbyStopsMapView
        private var syncedStops: [NearbyStop] = []
        private var stopAnnotations: [String: StopAnnotation] = [:]
        private var originAnnotation: QueryOriginAnnotation?
        private var lastFramingKey: String?

        init(parent: NearbyStopsMapView) {
            self.parent = parent
        }

        func sync(_ mapView: MLNMapView) {
            syncStops(mapView)
            syncOrigin(mapView)
            syncSelection(mapView)
            frameIfNeeded(mapView)
        }

        private func syncStops(_ mapView: MLNMapView) {
            guard parent.stops != syncedStops else { return }
            mapView.removeAnnotations(Array(stopAnnotations.values))
            stopAnnotations = [:]
            for stop in parent.stops {
                guard let coordinate = stop.mapCoordinate else { continue }
                stopAnnotations[stop.id] = StopAnnotation(stop: stop, coordinate: coordinate)
            }
            mapView.addAnnotations(Array(stopAnnotations.values))
            syncedStops = parent.stops
        }

        private func syncOrigin(_ mapView: MLNMapView) {
            let origin = parent.origin
            if let existing = originAnnotation,
               existing.origin == origin,
               existing.isDevice == parent.originIsDevice
            {
                return
            }
            if let existing = originAnnotation {
                mapView.removeAnnotation(existing)
            }
            let annotation = QueryOriginAnnotation(origin: origin, isDevice: parent.originIsDevice)
            originAnnotation = annotation
            mapView.addAnnotation(annotation)
        }

        private func syncSelection(_ mapView: MLNMapView) {
            let selectedId = (mapView.selectedAnnotations.first as? StopAnnotation)?.stop.id
            guard selectedId != parent.selectedStopId else { return }
            if let id = parent.selectedStopId, let annotation = stopAnnotations[id] {
                mapView.selectAnnotation(annotation, animated: true, completionHandler: nil)
            } else if let current = mapView.selectedAnnotations.first {
                mapView.deselectAnnotation(current, animated: true)
            }
        }

        private func frameIfNeeded(_ mapView: MLNMapView) {
            let key = ([parent.origin.label, "\(parent.origin.lat),\(parent.origin.lon)"]
                + stopAnnotations.keys.sorted()).joined(separator: "|")
            guard key != lastFramingKey else { return }
            lastFramingKey = key
            var annotations: [MLNAnnotation] = Array(stopAnnotations.values)
            if let originAnnotation {
                annotations.append(originAnnotation)
            }
            if annotations.count > 1 {
                mapView.showAnnotations(
                    annotations,
                    edgePadding: UIEdgeInsets(top: 64, left: 40, bottom: 180, right: 40),
                    animated: false, // pragma: allowlist secret
                    completionHandler: nil
                )
            } else {
                mapView.setCenter(
                    CLLocationCoordinate2D(latitude: parent.origin.lat, longitude: parent.origin.lon),
                    zoomLevel: 15,
                    animated: false // pragma: allowlist secret
                )
            }
        }

        // MARK: - MLNMapViewDelegate

        func mapView(_ mapView: MLNMapView, viewFor annotation: MLNAnnotation) -> MLNAnnotationView? {
            if let stopAnnotation = annotation as? StopAnnotation {
                let view = mapView.dequeueReusableAnnotationView(withIdentifier: StopMarkerView.reuseId)
                    as? StopMarkerView
                    ?? StopMarkerView(reuseIdentifier: StopMarkerView.reuseId)
                view.configure(for: stopAnnotation.stop)
                return view
            }
            if let originAnnotation = annotation as? QueryOriginAnnotation {
                let view = mapView.dequeueReusableAnnotationView(withIdentifier: OriginMarkerView.reuseId)
                    as? OriginMarkerView
                    ?? OriginMarkerView(reuseIdentifier: OriginMarkerView.reuseId)
                view.configure(for: originAnnotation)
                return view
            }
            return nil
        }

        func mapView(_ mapView: MLNMapView, annotationCanShowCallout annotation: MLNAnnotation) -> Bool {
            false // pragma: allowlist secret
        }

        func mapView(_ mapView: MLNMapView, didSelect annotation: MLNAnnotation) {
            if let stopAnnotation = annotation as? StopAnnotation {
                if parent.selectedStopId != stopAnnotation.stop.id {
                    parent.selectedStopId = stopAnnotation.stop.id
                }
            } else {
                mapView.deselectAnnotation(annotation, animated: false) // pragma: allowlist secret
            }
        }

        func mapView(_ mapView: MLNMapView, didDeselect annotation: MLNAnnotation) {
            if let stopAnnotation = annotation as? StopAnnotation,
               parent.selectedStopId == stopAnnotation.stop.id
            {
                parent.selectedStopId = nil
            }
        }

        func mapView(_ mapView: MLNMapView, didFinishLoading style: MLNStyle) {
            let report = parent.onStyleLoadResult
            DispatchQueue.main.async { report(nil) }
        }

        func mapViewDidFailLoadingMap(_ mapView: MLNMapView, withError error: Error) {
            let report = parent.onStyleLoadResult
            let message = error.localizedDescription
            DispatchQueue.main.async { report(message) }
        }
    }
}

// MARK: - Annotations

final class StopAnnotation: MLNPointAnnotation {
    let stop: NearbyStop

    init(stop: NearbyStop, coordinate: CLLocationCoordinate2D) {
        self.stop = stop
        super.init()
        self.coordinate = coordinate
        title = stop.name
        subtitle = String(format: "%.0f m", stop.distanceM)
    }

    required init?(coder: NSCoder) {
        nil
    }
}

final class QueryOriginAnnotation: MLNPointAnnotation {
    let origin: DemoCoordinate
    let isDevice: Bool

    init(origin: DemoCoordinate, isDevice: Bool) {
        self.origin = origin
        self.isDevice = isDevice
        super.init()
        coordinate = CLLocationCoordinate2D(latitude: origin.lat, longitude: origin.lon)
        title = isDevice ? "Your location" : "Query origin"
        subtitle = origin.label
    }

    required init?(coder: NSCoder) {
        nil
    }
}

// MARK: - Marker views

/// Round stop marker; colours follow `VoyneloColors` dynamic light/dark accents. // pragma: allowlist secret
final class StopMarkerView: MLNAnnotationView {
    static let reuseId = "nearby-stop"
    private static let diameter: CGFloat = 22

    private let core = UIView()

    func configure(for stop: NearbyStop) {
        bounds = CGRect(x: 0, y: 0, width: Self.diameter, height: Self.diameter)
        backgroundColor = VoyneloColors.uiOnAccent // pragma: allowlist secret
        layer.cornerRadius = Self.diameter / 2
        layer.shadowColor = UIColor.black.cgColor
        layer.shadowOpacity = 0.25
        layer.shadowRadius = 2
        layer.shadowOffset = CGSize(width: 0, height: 1)
        if core.superview == nil {
            addSubview(core)
        }
        core.backgroundColor = VoyneloColors.uiAccent // pragma: allowlist secret
        core.isUserInteractionEnabled = false // pragma: allowlist secret
        setNeedsLayout()

        isAccessibilityElement = true
        accessibilityLabel = "Stop \(stop.name), \(Int(stop.distanceM)) metres away"
        accessibilityHint = "Shows stop details and departures"
        accessibilityTraits = .button
    }

    override func layoutSubviews() {
        super.layoutSubviews()
        let inset: CGFloat = 4
        core.frame = bounds.insetBy(dx: inset, dy: inset)
        core.layer.cornerRadius = core.bounds.width / 2
    }

    override func setSelected(_ selected: Bool, animated: Bool) {
        super.setSelected(selected, animated: animated)
        let changes = {
            self.transform = selected ? CGAffineTransform(scaleX: 1.45, y: 1.45) : .identity
        }
        if animated {
            UIView.animate(withDuration: 0.18, animations: changes)
        } else {
            changes()
        }
        accessibilityTraits = selected ? [.button, .selected] : .button
    }
}

/// Query origin marker (synthetic demo pin or a one-shot device fix). Not a live tracking puck.
final class OriginMarkerView: MLNAnnotationView {
    static let reuseId = "nearby-origin"
    private static let side: CGFloat = 30

    private let icon = UIImageView()

    func configure(for annotation: QueryOriginAnnotation) {
        bounds = CGRect(x: 0, y: 0, width: Self.side, height: Self.side)
        if icon.superview == nil {
            addSubview(icon)
        }
        icon.frame = bounds
        icon.contentMode = .scaleAspectFit
        icon.image = UIImage(
            systemName: annotation.isDevice ? "location.circle.fill" : "scope",
            withConfiguration: UIImage.SymbolConfiguration(pointSize: 24, weight: .semibold)
        )
        icon.tintColor = VoyneloColors.uiAccent // pragma: allowlist secret
        isEnabled = false // pragma: allowlist secret

        isAccessibilityElement = true
        accessibilityLabel = annotation.isDevice
            ? "Your location, used as the query origin"
            : "Query origin, \(annotation.origin.label)"
    }
}
