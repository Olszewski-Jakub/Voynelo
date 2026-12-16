import SwiftUI

struct LoadingView: View {
    let message: String
    var body: some View {
        VStack(spacing: 16) {
            ProgressView()
                .accessibilityLabel("Loading")
            Text(message)
                .font(.body)
                .foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .accessibilityElement(children: .combine)
    }
}

struct EmptyStateView: View {
    let title: String
    let detail: String
    var body: some View {
        VStack(spacing: 8) {
            Text(title)
                .font(.title3.weight(.semibold))
            Text(detail)
                .font(.body)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
        }
        .padding()
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .accessibilityElement(children: .combine)
    }
}

struct ErrorStateView: View {
    var title: String = "Something went wrong"
    let message: String
    let retry: () -> Void
    var body: some View {
        VStack(spacing: 12) {
            Text(title).font(.title3.weight(.semibold))
            Text(message)
                .font(.body)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
            Button("Retry", action: retry)
                .buttonStyle(.borderedProminent)
                .tint(VoyneloColors.teal) // pragma: allowlist secret
                .accessibilityHint("Attempts to load the data again")
        }
        .padding()
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

struct OfflineStateView: View {
    let message: String
    let retry: () -> Void
    var body: some View {
        ErrorStateView(
            title: "Offline",
            message: message.isEmpty
                ? "Cannot reach the demo API. Check the base URL and network."
                : message,
            retry: retry
        )
    }
}

struct DemoBannerView: View {
    var body: some View {
        Text(ApiEnvironment.demoBanner)
            .font(.caption)
            .foregroundStyle(.secondary)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal)
            .padding(.vertical, 6)
            .background(VoyneloColors.bannerFill) // pragma: allowlist secret
            .accessibilityLabel(ApiEnvironment.demoBanner)
    }
}

struct FreshnessBadge: View {
    let freshness: ObservationFreshness

    var body: some View {
        Text(freshness.rawValue)
            .font(.caption2.weight(.semibold))
            .padding(.horizontal, 8)
            .padding(.vertical, 3)
            .background(background)
            .foregroundStyle(foreground)
            .clipShape(RoundedRectangle(cornerRadius: 4, style: .continuous))
            .accessibilityLabel(freshness.accessibilityLabel)
    }

    private var background: Color {
        switch freshness {
        case .scheduled: return Color.secondary.opacity(0.18)
        case .liveOperator, .predicted: return VoyneloColors.aqua.opacity(0.35) // pragma: allowlist secret
        case .stale: return Color.orange.opacity(0.28)
        case .cancelled: return Color.red.opacity(0.28)
        case .unknown: return Color.secondary.opacity(0.12)
        }
    }

    private var foreground: Color {
        switch freshness {
        case .cancelled: return .red
        case .stale: return .orange
        default: return .primary
        }
    }
}

struct StaleBannerView: View {
    let freshness: ObservationFreshness
    var body: some View {
        if freshness.isStaleOrCancelled {
            Text(
                freshness == .cancelled
                    ? "Board marked CANCELLED by the feed. Do not treat times as live."
                    : "Board freshness is STALE. Times may be outdated; no live ETA invented."
            )
            .font(.footnote.weight(.medium))
            .foregroundStyle(freshness == .cancelled ? Color.red : Color.orange)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(10)
            .background((freshness == .cancelled ? Color.red : Color.orange).opacity(0.12))
            .accessibilityLabel(
                freshness == .cancelled
                    ? "Cancelled board"
                    : "Stale board warning"
            )
        }
    }
}

struct DistanceLabel: View {
    let meters: Double
    var body: some View {
        Text(formatted)
            .font(.subheadline)
            .foregroundStyle(.secondary)
            .accessibilityLabel("Distance \(formatted)")
    }

    private var formatted: String {
        if meters < 1000 {
            return String(format: "%.0f m", meters)
        }
        return String(format: "%.1f km", meters / 1000)
    }
}
