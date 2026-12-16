# Voynelo iOS <!-- pragma: allowlist secret -->

Native SwiftUI application (`com.sethlen.voynelo`). <!-- pragma: allowlist secret -->

## Implemented on this branch

- SwiftUI app entry, navigation stack, coverage screen
- Light/dark semantic colours (teal / aqua)
- Loading / empty / error components
- Shared KMP framework wiring (`VoyneloShared`) via macOS CI <!-- pragma: allowlist secret -->

## Verified

- **Linux:** NOT RUN (no Xcode)
- **macOS GitHub Actions:** see `.github/workflows/ios.yml` and `docs/PROGRESS.md` (T0-IOS)

## Local (macOS)

```bash
cd mobile
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64
# Stage framework where Xcode FRAMEWORK_SEARCH_PATHS looks:
mkdir -p shared/build/xcode-frameworks/Debug/iphonesimulator
FRAMEWORK=VoyneloShared.framework # pragma: allowlist secret
cp -R "shared/build/bin/iosSimulatorArm64/debugFramework/${FRAMEWORK}" \
  shared/build/xcode-frameworks/Debug/iphonesimulator/
# Generate Xcode project if needed:
# brew install xcodegen && cd iosApp && xcodegen generate
open iosApp/Voynelo.xcodeproj <!-- pragma: allowlist secret -->
```

Simulator API base URL defaults to `http://127.0.0.1:8080`. <!-- pragma: allowlist secret -->
