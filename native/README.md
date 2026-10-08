# FourSets · native iOS

Open `FourSets.xcodeproj`, choose the **FourSets** scheme and an iPhone simulator,
then Run. This is a standalone Swift / SwiftUI app, targeting iOS 17 or later.
It has no Expo, JavaScript runtime, web view or third-party runtime dependencies.
The existing Expo prototype remains at the repository root for later migration.

## Implemented

Onboarding screen 1 follows the supplied light/dark references: geometric
wordmark, sun/moon toggle, particle runner, pixel cloud, moving ground, four-line
Archivo headline, supporting copy, three-dot progress indicator and circular
Next control. Screen 2 adds the supplied “Build a stronger you in motion.”
composition, a fine-particle cheetah gallop, trailing speed streaks, moving ground,
the exact supporting copy and the second active progress dot. Both pages use
the same adaptive header and controls. The normal layout uses actual iOS safe areas. Small screens and
large text can scroll the content while the top and bottom actions stay visible.

Appearance defaults to the device setting. Tap the sun/moon to switch and save
Light/Dark; touch and hold it to restore **Use device appearance**. Native
navigation and system chrome follow the choice. No onboarding state is reset.

Next on screen 1 opens screen 2 with native horizontal paging; swipe right to
return. VoiceOver can adjust the progress indicator or use screen 2's Previous
introduction page action. Appearance changes preserve the current page.
Screen 2's Next and both Skip controls open the existing minimal name-entry
destination, whose Back action restores the page you left. This is a handoff for
future onboarding work, not the full questionnaire. Page 3 and authentication
remain unimplemented; the third dot reserves the next designed intro page.

## Motion and assets

- `Resources/runner.bin` and `runner.json` are copied byte-for-byte from
  `/Users/uniprocenergies/FourSets-website/src/assets/`. They are the live hero's
  sampled 144 × 144, 24-frame, 720 ms stride. The native decoder uses the same
  zero-run format, and Canvas draws the same twelve opacity groups of particles.
- The cloud outline, moving ground pattern and geometric wordmark are ported
  from the website's `runnerLandscape.ts` and `wordmark.ts` into native paths.
- `Resources/cheetah.bin` and `cheetah.json` are sampled **only** from the supplied
  `cheetah-running.mp4`. The 720 × 720, 30 fps source contains nine distinct poses,
  each held for five frames. Frame 45 repeats frame 0: the bundled cycle keeps
  frames 0, 5, …, 40 for exactly 1,500 ms, with no duplicate closing pose. Its
  rectangular 224 × 134 mask is 57 KB compressed. A fixed crop preserves the
  source's suspension, leg extension, spine flexion and tail movement. Canvas
  applies stable particle texture and the selected theme, without video playback.
  The metadata records the source SHA-256 and crop. The MP4 is not bundled.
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

Nine native tests cover both source cycles, every cheetah pose, loop boundaries,
corrupted data, clock pause/resume, responsive animal placement, appearance
selection and bundled fonts/colours. The render test hosts both real SwiftUI
views in UIKit for light, dark, small-screen and large
text snapshots; it writes PNGs into the test app's Documents/OnboardingPreviews
and attaches them to the Xcode test result. Reviewed copies are in `previews/`.
These are content renders, without simulated status bars or device frames.
The additional XCUITest taps Next/Skip, switches dark to light, swipes back,
checks the profile handoff and return, and verifies appearance after relaunch.
Its `screen-2-device-*` attachments include the real simulator safe areas and
system status bar. Build and all ten tests passed on iPhone 17 Pro / iOS 26.5.

To regenerate the cheetah mask (requires ffmpeg and Python Pillow):

```sh
python3 native/scripts/make-cheetah.py /Users/uniprocenergies/Downloads/cheetah-running.mp4
```

To regenerate the code-drawn app icon from the repository root:

```sh
swift native/scripts/make-app-icon.swift
```
