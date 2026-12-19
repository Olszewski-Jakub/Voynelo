import Foundation
import SwiftUI

enum L10n {
    static func t(_ key: String) -> String {
        NSLocalizedString(key, comment: "")
    }

    static func format(_ key: String, _ args: CVarArg...) -> String {
        String(format: t(key), arguments: args)
    }
}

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
    var title: String = L10n.t("state_error_title")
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
            Button(L10n.t("action_retry"), action: retry)
                .buttonStyle(.borderedProminent)
                .tint(VoyneloColors.accent) // pragma: allowlist secret
                .foregroundStyle(VoyneloColors.onAccent) // pragma: allowlist secret
                .accessibilityHint(L10n.t("state_retry_hint"))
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
            title: L10n.t("state_offline_title"),
            message: message.isEmpty
                ? L10n.t("state_offline_body")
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
            .accessibilityLabel(String(format: L10n.t("freshness_accessibility"), freshness.displayLabel))
    }
}

struct StaleBannerView: View {
    let freshness: ObservationFreshness
    var body: some View {
        if freshness.isStaleOrCancelled {
            let colors = VoyneloColors.freshnessColors(freshness) // pragma: allowlist secret
            let message = freshness == .cancelled
                ? L10n.t("banner_cancelled")
                : L10n.t("banner_stale_board")
            Text(message)
                .font(.footnote.weight(.medium))
                .foregroundStyle(colors.text)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(10)
                .background(colors.fill)
                .accessibilityLabel(L10n.format("warning_prefix", message))
        }
    }
}

/// Matches Android `OfflineBanner` for schedule CACHE / schedule-cache STALE surfaces.
struct OfflineBannerView: View {
    var message: String =
        L10n.t("state_offline_banner")

    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        let fill = colorScheme == .dark
            ? Color(red: 0x60 / 255, green: 0x14 / 255, blue: 0x10 / 255)
            : Color(red: 0xF9 / 255, green: 0xDE / 255, blue: 0xDC / 255)
        let text = colorScheme == .dark
            ? Color(red: 0xF9 / 255, green: 0xDE / 255, blue: 0xDC / 255)
            : Color(red: 0x8C / 255, green: 0x1D / 255, blue: 0x18 / 255)
        Text(message)
            .font(.footnote.weight(.medium))
            .foregroundStyle(text)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(10)
            .background(fill)
            .accessibilityLabel(message)
            .accessibilityAddTraits(.isStaticText)
    }
}

/// Renders SharedSdk `ScheduleDataSource` honesty banners (CACHE / STALE). NETWORK is silent.
struct ScheduleProvenanceBannerView: View {
    let source: ScheduleProvenance
    let surface: Surface

    enum Surface {
        case nearby
        case departures
    }

    var body: some View {
        switch source {
        case .stale:
            OfflineBannerView(message: staleMessage)
        case .cache:
            OfflineBannerView(message: cacheMessage)
        case .network:
            EmptyView()
        }
    }

    private var staleMessage: String {
        switch surface {
        case .nearby:
            return L10n.t("nearby_cache_stale")
        case .departures:
            return L10n.t("departures_cache_stale")
        }
    }

    private var cacheMessage: String {
        switch surface {
        case .nearby:
            return L10n.t("nearby_cache_shown")
        case .departures:
            return L10n.t("departures_cache_shown")
        }
    }
}

struct DistanceLabel: View {
    let meters: Double
    var body: some View {
        Text(formatted)
            .font(.subheadline)
            .foregroundStyle(.secondary)
            .accessibilityLabel(L10n.format("distance_a11y", formatted))
    }

    private var formatted: String {
        if meters < 1000 {
            return String(format: "%.0f m", meters)
        }
        return String(format: "%.1f km", meters / 1000)
    }
}
