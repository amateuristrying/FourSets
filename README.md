# FourSets

*Movement, measured.* FourSets is a fitness journal built around a rotatable 3D body:
tap the muscle you trained, log sets, reps and weight, and follow your week across a
timeline, dashboard, nutrition log and shareable recap. Both apps are native and
offline-first, with all data kept on the device.

## Repository layout

| Folder | What it is |
| --- | --- |
| [`foursets-ios/`](foursets-ios/README.md) | Native iOS app: Swift, SwiftUI, Metal, HealthKit. iOS 17+. |
| [`foursets-android/`](foursets-android/README.md) | Native Android app: Kotlin, Jetpack Compose, OpenGL ES 3, Health Connect. Android 8.0+ (API 26). |
| [`foursets-prototype/`](foursets-prototype/) | The original Expo / React Native onboarding prototype, kept for reference. |
| [`tools/`](tools/make-app-icon.py) | Shared tooling, such as the app icon generator for both platforms. |
| [`docs/`](docs/) | [Design system](docs/DESIGN.md), [privacy policy draft](docs/PRIVACY.md) and [release checklist](docs/RELEASE.md). |

## Shared between the two apps

- **Brand.** Dark: lime `#E8FF6B` on `#050505`. Light: black on white. Archivo for
  headlines, monospace for eyebrows. The geometric wordmark is drawn as native vectors.
- **Motion.** One language on both platforms. Pages and sections dissolve between each
  other (a fast fade-out, then a fade-in with a slight settle); cards and headlines
  fade and rise into place in a short stagger; steps inside sheets drift in the
  direction of travel. Nothing appears or disappears with a hard cut. Reduce Motion on
  iOS and "Remove animations" on Android show everything at once.
- **Assets.** The same bytes are bundled in both apps: the particle runner and cheetah
  masks (`runner.bin`, `cheetah.bin`), the baked 3D body (`home-body.bin`, FSB3 format)
  and the Archivo fonts. The iOS copies in `foursets-ios/FourSets/Resources/` are the
  source; Android's are in `foursets-android/app/src/main/assets/`.
- **Logic.** Muscle-region thresholds, the 42-exercise catalog, validation ranges and
  the 7/30-day insights match line for line. Each app has its own test suite for them.

## Build

```bash
open foursets-ios/FourSets.xcodeproj
```

```bash
cd foursets-android && ./gradlew :app:installDebug
```

The Android build needs JDK 17 (`JAVA_HOME`) and the Android SDK (`local.properties`
or `ANDROID_HOME`). See each app's README for tests and asset regeneration.
