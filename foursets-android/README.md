# FourSets · Android

A native Kotlin / Jetpack Compose port of the iOS app in `../foursets-ios/`. It needs
Android 8.0 (API 26) or later and OpenGL ES 3.0. There is no WebView, React Native or
cross-platform runtime.

## Build and run

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17   # any JDK 17
./gradlew :app:installDebug                     # on a connected device or emulator
./gradlew :app:testDebugUnitTest                # JVM unit tests
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest   # UI flow tests on one device
./gradlew :app:bundleRelease                    # shrunk release bundle (signing: docs/RELEASE.md)
```

Toolchain: AGP 9.5, Kotlin 2.4, Gradle 9.9, Compose BOM 2026.11, compileSdk 37.2,
targetSdk 36. The SDK path goes in `local.properties` (`sdk.dir=…`), which is not committed.

## What's ported

| iOS | Android |
| --- | --- |
| Three-page introduction, particle runner, cheetah and articulated pull-up athlete | `onboarding/` — same masks, decoder, stippling, IK and timings, drawn with `Canvas` + hardware `drawPoints` |
| Metal sculpt, depth-tested 1×1 GPU picking | `home/AnatomyView.kt` (GLES 3 on a `TextureView`, same shader maths) and `home/BodyModel.kt` (CPU ray-cast picking over the same mesh) |
| Muscle callout with connector, exercise picker, log, undo | `home/ExercisePicker.kt` |
| Right-edge line sidebar with scrubbing and haptics | `home/HomeScreen.kt` (`LineSidebar`) |
| Timeline, Dashboard (Swift Charts), Nutrition, Socials | `screens/` (Compose canvas charts) |
| Planner, Learn, Account, Workout log sheets | `screens/Sheets.kt` |
| HealthKit (read-only) | Health Connect (read-only): steps, active energy, heart rate, SpO₂, merged sleep |
| `PhotosPicker`, metadata-stripped JPEG | Android photo picker (no storage permission), downsampled to 1024 px and re-encoded |
| Foundation Models meal estimates (iOS 26+) | Not available yet: manual entry with an explanation |
| `ShareLink` recap | `ACTION_SEND` chooser with the same text |

Data is stored as JSON in the app's private files directory
(`foursets-workouts.json`, `foursets-personal.json`), written atomically. An unreadable file
is never overwritten. Settings use SharedPreferences with the same keys as iOS `@AppStorage`.

## Motion

`ui/Motion.kt` defines the motion language shared with iOS (`ScreenComponents.swift → Motion`):

- `Modifier.reveal(order)`: each card or headline line fades and rises 16 dp on a spring,
  staggered 55 ms per step. Introduction pages hold it until the page becomes current.
- `Motion.fadeThrough()`: section changes. The old content fades out in 160 ms; the new
  one fades in with a 0.985 → 1 settle.
- `fadeSlide(forward)`: steps inside sheets (browse → log → saved, Learn → detail).
- Introduction ↔ Home: a 560 ms dissolve with a slight zoom.
- Theme switches cross-fade every brand colour over 420 ms.
- Numbers roll between values, chart bars grow from the baseline, the check mark draws
  itself in, the connector line to a tapped muscle draws from the surface out to the panel.

All of it collapses to instant changes when the system's "Remove animations" is on.

## Tests

`app/src/test/.../PortTests.kt` (19 JVM tests) covers:

- particle decoding and frame timing on the real assets
- truncated-asset rejection
- pull-up limb lengths
- body-model validation and counts
- front-versus-back picking and projection round trips
- every muscle region being reachable on the mesh
- catalog search order
- store persistence, validation and corrupt-file safety
- insights maths
- sleep-interval merging

## Not yet verified

- Health Connect permission flow and readings on a physical device with a wearable.
- GPU frame times and thermals on low-end hardware. The emulator was used for development.
- On API 26–27 the photo picker path does not apply EXIF rotation, so some camera photos
  may appear rotated on those versions.

## Body definition and stage (6 December 2026)

The sculpt's surface definition is derived from the mesh at load time
(`BodyShading` in `BodyModel.swift` / `home/BodyShading.kt`). For each vertex, it measures
how far the neighbours rise above or fall below the tangent plane, at a fine and a broad
smoothing scale. Grooves and ridges are scaled separately. The shaders
(`AnatomyShaders.metal.txt` / `AnatomyView.kt`) then:

- darken the grooves between muscles and lift the ridges;
- use a wrapped key light, a fill light and a back rim light;
- dim the far side slightly and darken toward the feet;
- add a dark contour in light mode.

The baked asset is unchanged. `BodyStage` draws faint, widely spaced grid lines behind
the body. They are anchored to the floor, drift with the rotation and fade toward the
edges, and a soft contact shadow sits under the feet.
