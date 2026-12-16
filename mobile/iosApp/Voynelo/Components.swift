import SwiftUI

struct LoadingView: View {
    let message: String
    var body: some View {
        VStack(spacing: 16) {
            ProgressView()
                .accessibilityHidden(true)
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
                .multilineTextAlignment(.center)
                .accessibilityAddTraits(.isHeader)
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
            VStack(spacing: 12) {
                Text(title)
                    .font(.title3.weight(.semibold))
                    .multilineTextAlignment(.center)
                    .accessibilityAddTraits(.isHeader)
                Text(message)
                    .font(.body)
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(.center)
            }
            .accessibilityElement(children: .combine)
            Button("Retry", action: retry)
                .buttonStyle(.borderedProminent)
                .tint(VoyneloColors.accent) // pragma: allowlist secret
                .foregroundStyle(VoyneloColors.onAccent) // pragma: allowlist secret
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
        let colors = VoyneloColors.freshnessColors(freshness) // pragma: allowlist secret
        Text(freshness.displayLabel)
            .font(.caption2.weight(.semibold))
            .padding(.horizontal, 8)
            .padding(.vertical, 3)
            .background(colors.fill)
            .foregroundStyle(colors.text)
            .clipShape(RoundedRectangle(cornerRadius: 4, style: .continuous))
            .fixedSize()
            .accessibilityLabel("Freshness: \(freshness.displayLabel)")
    }
}

struct StaleBannerView: View {
    let freshness: ObservationFreshness
    var body: some View {
        if freshness.isStaleOrCancelled {
            let colors = VoyneloColors.freshnessColors(freshness) // pragma: allowlist secret
            let message = freshness == .cancelled
                ? "Board marked CANCELLED by the feed. Do not treat times as live."
                : "Board freshness is STALE. Times may be outdated; no live ETA invented."
            Text(message)
                .font(.footnote.weight(.medium))
                .foregroundStyle(colors.text)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(10)
                .background(colors.fill)
                .accessibilityLabel("Warning: \(message)")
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
