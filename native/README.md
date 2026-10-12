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
the exact supporting copy and the second active progress dot. Screen 3 completes
the introduction with “Every movement counts.”, an articulated particle athlete
performing pull-ups, and the third active dot in both themes. All three pages use
the same adaptive header and controls. The normal layout uses actual iOS safe areas. Small screens and
large text can scroll the content while the top and bottom actions stay visible.

Appearance defaults to the device setting. Tap the sun/moon to switch and save
Light/Dark; touch and hold it to restore **Use device appearance**. Native
navigation and system chrome follow the choice. No onboarding state is reset.

Next advances through screens 1 → 2 → 3 with native horizontal paging; swipe right to
return. VoiceOver can adjust the progress indicator or use the later pages' Previous
introduction page action. Appearance changes preserve the current page.
Screen 3's Finish introduction arrow and every Skip control now open the native
Home screen. Completion persists across launches. The Account sheet can replay
all three introduction pages and stores an optional preferred name locally.
Authentication is intentionally a guest-only placeholder.

## Home screen

- The supplied muscular 3D sculpt rotates around its central vertical axis with a
  horizontal drag, eases on release, and faces forward on a double tap.
  VoiceOver users can adjust its angle or use the Face forward action.
- Compact right-edge navigation contains Home, Timeline, Dashboard, Nutrition
  and Socials. Tap an item or continuously slide through the rail to change
  sections, with animated markers and selection haptics. The rail's position
  stays fixed as pages change. This is a native SwiftUI interpretation of the
  supplied React Bits LineSidebar behavior; no React runtime was introduced.
- Register a workout opens the local workout log, including today's entries,
  earlier entries and an accessible menu for adding an exercise by muscle.
  Schedule a workout, Learn and the four other sections remain previews.
- Account opens a native guest sheet with a local name field, appearance picker
  and Replay introduction. There is no remote login or simulated authentication.
- Dark appearance uses brand lime on black; light uses black on white. The header
  retains the wordmark and persisted sun/moon toggle.
- The home figure is the supplied `muscular_male_posed.glb`, baked into a native
  Metal surface mesh. Its original muscular geometry, proportions and pose are
  retained. Dark mode uses lime studio lighting; light mode uses graphite.
  There are no scattered particles or loose edges around the figure.
- The solid surface writes depth, so hidden limbs and back surfaces stay hidden
  while turning. Geometry uploads once per view. Rendering is on demand during
  rotation, resizing and appearance changes; an idle Home uses no continuous
  render loop. Reduce Motion disables inertial rotation while retaining direct drag.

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
  static pose and stationary scenery. Theme changes preserve the motion clock.
- Screen 3's back-view athlete is drawn in native SwiftUI paths from the supplied
  reference: hair, back muscle contours, shorts, crossed feet and fine particles.
  A 3.6-second cosine cycle raises/lowers the body by 80 stage points. Two-bone
  inverse kinematics keeps both hands fixed to the bar and both arm lengths
  constant, with zero velocity at the top, bottom and loop seam. The entire
  360 × 550 stage scales uniformly to the available illustration area, keeping
  the full repetition above the floor even on small phones. `PullUpFrame(time:)`
  supports inspecting raised, midpoint and lowered poses without a running clock.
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

The native suite covers onboarding cycles and geometry, clock pause/resume,
appearance and asset decoding, the imported model's true depth and full Y
rotation, malformed/truncated geometry, mobile asset size, source attribution,
sidebar drag boundaries, and home/onboarding renders in light, dark, small-screen
and large-text layouts. XCUITest checks the introduction handoff, completion
persistence, replay, theme persistence, body rotation, continuous navigation
scrubbing, all destinations, all three actions and Account. Production Metal
snapshots cover front, quarter, side and back views. UIKit layout snapshots use
readbacks from those same Metal pipelines because `drawHierarchy` omits GPU layers.
Reviewed screenshots are in `previews/`. On 12 October 2026, the muscle-interaction
regression run passed 26 unit/render checks and four UI flows (30 tests total),
including visible rotation, all requested muscle regions, exercise logging and
relaunch persistence. Physical-device touch feel and haptics still need device review.

## Home model import

Source: the user-supplied `/Users/uniprocenergies/Downloads/muscular_male_posed.glb`.
Its embedded metadata credits **“Muscular male posed” by codenamexero**, licensed
under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), and links to the
[original model](https://sketchfab.com/3d-models/muscular-male-posed-130857abee1447b8b5f4ecb417fbf23f).
Attribution and modification details are bundled in `Home-Model-Credits.txt` and
available under Account → Model credits. The original GLB remains unchanged.

The source has 1,260,474 vertices and 2,320,064 triangles. The offline importer
bakes its scene transforms, welds exporter-created primitive seams, simplifies
with quadratic error metrics, computes angle-weighted normals and smooths their shading across shared edges
without changing the sculpt, normalizes height and grounds the pose. The app
loads 90,188 vertices and 179,989 triangles in a
4.32 MB `Resources/home-body.bin`, replacing the old particle assets. No original
65 MB GLB, external importer or third-party library is loaded by the app.
`Resources/home-body-source.json` records the source SHA-256, author, license,
transforms and counts. `Models/muscular-male.optimized.glb` is a portable copy of
the optimized geometry outside the app bundle. The supplied face is currently
retained for review; it has no photographic texture or added glowing eyes.

Regenerate with Python, numpy and `fast-simplification==0.1.13` installed in a
build environment:

```sh
python3 native/scripts/import-home-model.py /Users/uniprocenergies/Downloads/muscular_male_posed.glb
```

`BodyModel.swift` validates the packed surface. `AnatomyMetalView.swift` and
`AnatomyShaders.metal.txt` render it with native Metal. The shader source is
compiled once per process and cached, so the optional Xcode command-line Metal
compiler is not required. All model assets work offline. The material retains
the solid anatomy without a particle overlay. Physical-iPhone frame-time and
thermal profiling remain release checks; simulator GPU timings are not device
performance measurements.

To regenerate the cheetah mask (requires ffmpeg and Python Pillow):

```sh
python3 native/scripts/make-cheetah.py /Users/uniprocenergies/Downloads/cheetah-running.mp4
```

To regenerate the code-drawn app icon from the repository root:

```sh
swift native/scripts/make-app-icon.swift
```

## Muscle selection and exercise logging

Tap chest, back, shoulders, traps, biceps, triceps, forearms, quads, glutes,
hamstrings or abs on the rotating sculpt. A small ring and animated 0.8-point
connector attach the selected surface to a floating exercise panel. The panel
chooses the space above or below the tap, supports scrolling and search, and
adapts to light/dark appearance. Tap outside or use Close to return to rotation.
The hint below the body also opens an accessible muscle menu; VoiceOver exposes
muscle actions on the figure. Reduce Motion removes the entrance/exit animation
and rotation inertia.

`AnatomyMetalView.swift` performs a depth-tested 1 × 1 GPU picking pass only on
input. `AnatomyShaders.metal.txt` shares the exact visible camera/geometry and
returns the nearest surface's model-space position. `MuscleRegion.swift` maps
that position into zones calibrated to this supplied pose, including the depth
change of the leg set behind the other. These are approximate training regions,
not a medically segmented mesh. An overlapping arm blocks the torso behind it;
head, hands, lower legs and empty space do not open unrelated muscle panels.
There are no invisible front-facing hit rectangles. The picked presentation yaw
is frozen while the panel is open; a subsequent drag still turns the full model.

`ExerciseCatalog.swift` contains 42 bundled exercises with stable IDs, muscle
associations and equipment. Search matches exercise names and equipment within
the selected region. `ExercisePickerView.swift` handles browsing, sets/reps,
optional kg, timed holds, confirmation and undo. Every log entry applies the
same reps/time and weight to its sets; add separate entries for varying sets.
This starter catalog has no external exercise feed or coaching prescriptions.

`WorkoutStore.swift` atomically saves entries to the app's Documents directory
as `foursets-workouts.json`. Entries include date, exercise, selected muscle,
sets, reps or duration, and optional weight. Saving errors are shown without a
false confirmation; unreadable logs are preserved. This is local guest data,
without cloud sync. Body colours remain unchanged; recovery/training-load
scoring and the future green/red view have not been implemented.

Interaction tests cover actual GPU hits for all 11 regions at two viewport sizes,
quarter turns, rear occlusion, background misses, catalog filters, persistence,
undo and failed writes. UI tests exercise real rotation followed by back/glute/
hamstring taps, search and keyboard handoff, logging and relaunch, theme changes,
accessible muscle selection and the original onboarding/navigation flows.
