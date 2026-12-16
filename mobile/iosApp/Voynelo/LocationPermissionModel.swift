import CoreLocation
import Foundation

/// Optional one-shot device location for the Nearby query origin. Permission is requested only
/// after the user taps "Use my location"; denial or failure keeps the synthetic demo origin.
/// The fix is held in memory for the nearby query only — never stored or logged as history.
final class LocationPermissionModel: NSObject, ObservableObject, CLLocationManagerDelegate {
    enum Status: Equatable {
        case notRequested
        case requesting
        case locating
        case located(DemoCoordinate, horizontalAccuracyM: Double)
        case denied
        case restricted
        case failed(String)
    }

    @Published private(set) var status: Status = .notRequested

    private let manager = CLLocationManager()

    override init() {
        super.init()
        manager.delegate = self
        manager.desiredAccuracy = kCLLocationAccuracyHundredMeters
    }

    var deviceOrigin: DemoCoordinate? {
        if case .located(let coordinate, _) = status {
            return coordinate
        }
        return nil
    }

    var isBusy: Bool {
        status == .requesting || status == .locating
    }

    func requestOneShotLocation() {
        switch manager.authorizationStatus {
        case .notDetermined:
            status = .requesting
            manager.requestWhenInUseAuthorization()
        case .authorizedWhenInUse, .authorizedAlways:
            status = .locating
            manager.requestLocation()
        case .denied:
            status = .denied
        case .restricted:
            status = .restricted
        @unknown default:
            status = .failed("Unknown location authorisation state.")
        }
    }

    func useDemoOrigin() {
        status = .notRequested
    }

    // MARK: - CLLocationManagerDelegate

    func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        // Also fires when the delegate is assigned; only act on an explicit user request.
        guard status == .requesting else { return }
        switch manager.authorizationStatus {
        case .authorizedWhenInUse, .authorizedAlways:
            status = .locating
            manager.requestLocation()
        case .denied:
            status = .denied
        case .restricted:
            status = .restricted
        case .notDetermined:
            break
        @unknown default:
            status = .failed("Unknown location authorisation state.")
        }
    }

    func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard status == .locating, let fix = locations.last else { return }
        let coordinate = fix.coordinate
        guard CLLocationCoordinate2DIsValid(coordinate),
              coordinate.latitude.isFinite,
              coordinate.longitude.isFinite,
              fix.horizontalAccuracy >= 0
        else {
            status = .failed("The device returned no valid location fix.")
            return
        }
        let accuracy = fix.horizontalAccuracy
        status = .located(
            DemoCoordinate(
                lat: coordinate.latitude,
                lon: coordinate.longitude,
                label: String(format: "Your location (device, ±%.0f m)", accuracy)
            ),
            horizontalAccuracyM: accuracy
        )
    }

    func locationManager(_ manager: CLLocationManager, didFailWithError error: Error) {
        if let clError = error as? CLError, clError.code == .denied {
            status = .denied
            return
        }
        guard status == .locating else { return }
        status = .failed(error.localizedDescription)
    }
}
