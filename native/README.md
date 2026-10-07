# FourSets · native iOS

Open `FourSets.xcodeproj`, choose the **FourSets** scheme and an iPhone simulator,
then Run. This is a standalone Swift / SwiftUI app, targeting iOS 17 or later.
It has no Expo, JavaScript runtime, web view or third-party runtime dependencies.
The existing Expo prototype remains at the repository root for later migration.

## Implemented

Onboarding screen 1 follows the supplied light/dark references: geometric
wordmark, sun/moon toggle, particle runner, pixel cloud, moving ground, four-line
Archivo headline, supporting copy, three-dot progress indicator and circular
Next control. The normal layout uses actual iOS safe areas. Small screens and
large text can scroll the content while the top and bottom actions stay visible.

Appearance defaults to the device setting. Tap the sun/moon to switch and save
Light/Dark; touch and hold it to restore **Use device appearance**. Native
navigation and system chrome follow the choice. No onboarding state is reset.

`OnboardingScreenOne` accepts independent `onContinue` and `onSkip` closures.
The starter app connects both to a minimal native name-entry destination with
working back navigation and local name storage. This is a handoff for future
onboarding work, not the full questionnaire. Pages 2/3 and authentication are
not implemented in this change; the three-dot indicator follows the reference.

## Motion and assets

- `Resources/runner.bin` and `runner.json` are copied byte-for-byte from
  `/Users/uniprocenergies/FourSets-website/src/assets/`. They are the live hero's
  sampled 144 × 144, 24-frame, 720 ms stride. The native decoder uses the same
  zero-run format, and Canvas draws the same twelve opacity groups of particles.
- The cloud outline, moving ground pattern and geometric wordmark are ported
  from the website's `runnerLandscape.ts` and `wordmark.ts` into native paths.
- Paths are prepared once and reused. The timeline is capped at 30 updates per
  second; it pauses offscreen and in the background. Reduce Motion shows one
  grounded pose and stationary scenery. Theme changes preserve the motion clock.
- Archivo's regular/italic variable TTFs are from Google Fonts' `ofl/archivo`
  directory; the OFL licence is included. All assets are bundled for offline use.
- App-owned colours are adaptive assets. Dark: `#050505` / `#E8FF6B`.
  Light: white / black. The source references are the 8 October mockups and
  [foursets.pages.dev](https://foursets.pages.dev/).

## Checks

```sh
xcodebuild -project native/FourSets.xcodeproj -scheme FourSets \
  -destination 'platform=iOS Simulator,name=iPhone 17 Pro' \
  -derivedDataPath /tmp/foursets-native-derived CODE_SIGNING_ALLOWED=NO test
```

Run from the repository root. On a physical device, select your development team
in Xcode's Signing & Capabilities settings.

Native tests cover source timing, corrupted data, clock pause/resume, responsive
runner placement, appearance selection and bundled fonts/colours. The render
test hosts the real SwiftUI view in UIKit for light, dark, small-screen and large
text snapshots; it writes PNGs into the test app's Documents/OnboardingPreviews
and attaches them to the Xcode test result. Reviewed copies are in `previews/`.
These are content renders, without simulated status bars or device frames.

Direct simulator tapping was unavailable because computer-use permission was
not enabled; callback wiring and theme persistence still need a manual tap pass.

To regenerate the code-drawn app icon from the repository root:

```sh
swift native/scripts/make-app-icon.swift
```
