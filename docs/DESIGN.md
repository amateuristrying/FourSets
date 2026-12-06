# FourSets — native iOS design foundation

Branch: `iOS-FourSets`  
Established: 5 October 2026  
Status: all three native SwiftUI introduction screens implemented on 8 October 2026 in `foursets-ios/`; the main-app migration is planned below.

## 1. Direction

Build FourSets as a native Swift/SwiftUI application with the visual identity of [the live FourSets website](https://foursets.pages.dev/). The website defines the brand; the existing React Native app defines the starting onboarding flow and data requirements.

**Dark appearance: the website's near-black background and lime identity. Light appearance: a white background with black as the secondary brand colour, used for text, icons, primary actions and selected controls.** Follow the phone's system appearance automatically, including changes while the app is open. Both appearances are first-class designs.

The product should feel precise, athletic and measured: bold typography, clear numbers, restrained surfaces and purposeful movement. Carry forward the site's dot-matrix athlete motif and “Movement, measured.” language. Keep task screens clear and quick to use.

## 2. Review baseline

### Live website

Reviewed the rendered landing page, its Vision, Mission, Transformations and Downloads content, and computed CSS tokens. The site is a marketing page; its source is not present in this repository.

| Observed website token | Value | Role |
| --- | --- | --- |
| `--ground` | `#050505` | Main background |
| `--ground-lift` | `#0A0B08` | Lifted background |
| `--ink` | `#E8FF6B` | Lime brand ink |
| `--ink-pale` | `#F2FFA8` | Pale lime |
| `--ink-80`, `--ink-55`, `--ink-38`, `--ink-22` | Lime at 80%, 55%, 38%, 22% | Text and decorative hierarchy |
| `--hair`, `--hair-soft` | Lime at 14%, 7% | Subtle rules |
| Display type | Archivo / Archivo Variable | Bold sans-serif headings |
| Detail type | Azeret Mono / Azeret Mono Variable | Labels, metadata and metrics |

Other defining elements: a geometric FourSets wordmark, circular dot-matrix athletes, generous negative space, numbered sections, fine dividers and movement metrics. Download links currently point to `#`; the site is not evidence of a released native app. Its transformation figures are labelled illustrative and must not become user results in the app.

### Existing application

The original review covered an Expo / React Native / TypeScript onboarding prototype, with 12 screen files including the splash. A standalone SwiftUI application has since been added in `foursets-ios/FourSets.xcodeproj`; the prototype remains available as the migration reference.

| Source | Existing behaviour | Native direction |
| --- | --- | --- |
| `App.tsx`, `types.ts` | Screen switching, shared in-memory onboarding data, defaults, timed splash and fade transitions | Typed navigation and one shared Swift onboarding model |
| `WelcomeScreen.tsx`, `SplashScreen.tsx` | Illustrated welcome, start/sign-in actions, fading text logo | Theme-aware launch and branded welcome |
| `NameScreen.tsx` | Name, sex selection and avatar assignment | Native text entry and accessible selection controls |
| `ProfileScreen.tsx` | Date of birth, age calculation, custom date spinners | Native date picker and calendar-valid dates |
| `BodyScreen.tsx` | Height, weight and diet choices | Numeric measurements with explicit units and native input |
| `BmiScreen.tsx` | Calculated BMI, scale, category text, insight cards and explanation modal | Metric card, labelled scale and native information sheet |
| `PhysiqueScreen.tsx` | Three illustrated body-type choices | Accessible selection cards with meaningful labels |
| `GoalScreen.tsx` | Four goal choices | Reusable selection cards |
| `TrainingScreen.tsx` | Duration, days per week and gym access | Native pickers, stepper and toggle |
| `SummaryScreen.tsx` | Summary of entered profile details | Review screen with editable sections |
| `SignupScreen.tsx`, `SigninScreen.tsx` | Email/phone/password UI, local OTP UI and success alerts | Authentication UI with real loading, error and success states when a service exists |
| `components/WebMobileWrapper.tsx` | Desktop phone frame, mock status bar, fixed safe-area offsets | Actual device safe areas and system chrome |

The current palette is cream `#FAF6F0`, olive `#4E5836`, black and warm grey, with Playfair Display and Inter fonts. That palette is superseded for the native iOS design by this document.

Completion limits: onboarding values live in React state; sign-in/sign-up success is simulated, OTP delivery/verification is absent and Google buttons have no authentication handler. The summary claims a generated plan but only displays profile data. There is no implemented workout dashboard, plan generator, movement sensing, workout logging, account backend or persistent profile in the reviewed application source. Website product claims are future scope, not completed app features.

## 3. Appearance and semantic colour tokens

Use named, adaptive colour assets rather than scattered hex literals. The first three website colours below are observed brand values; the remaining application tokens and all light values are design decisions established here.

| Token | Dark | Light | Usage |
| --- | --- | --- | --- |
| `background` | `#050505` | `#FFFFFF` | Full-screen base, launch background |
| `surface` | `#0A0B08` | `#F5F5F5` | Cards and grouped fields |
| `surfaceRaised` | `#191B14` | `#FFFFFF` | Sheets and elevated content |
| `brandInk` | `#E8FF6B` | `#000000` | Wordmark, branded headings, key metrics |
| `textPrimary` | `#F5F5F0` | `#000000` | Body text, input values and labels |
| `textSecondary` | `#B7B9AD` | `#595959` | Supporting text |
| `textMuted` | `#94978B` | `#666666` | Captions and placeholders; never a substitute for labels |
| `actionFill` | `#E8FF6B` | `#000000` | Primary button and filled selection |
| `actionForeground` | `#050505` | `#FFFFFF` | Text/icon on primary action or filled selection |
| `actionPressed` | `#D4EB5C` | `#262626` | Pressed primary action |
| `actionDisabled` | `#2A2D22` | `#E5E5E5` | Disabled control fill |
| `onDisabled` | `#94978B` | `#666666` | Disabled control label |
| `selectionSurface` | `#222817` | `#EEEEEE` | Subtle selected card background |
| `controlBorder` | `#777B6A` | `#808080` | Visible unselected input/control boundary |
| `focusRing` | `#E8FF6B` | `#000000` | Focus and selected-card outline |
| `separator` | `#282B20` | `#E0E0E0` | Decorative dividers, not essential control boundaries |
| `brandAccent` | `#E8FF6B` | `#E8FF6B` | Dot artwork and small optional brand accents |
| `onBrandAccent` | `#050505` | `#050505` | Text on a lime accent panel |
| `error` | `#FF9A94` | `#B42318` | Error label/icon |
| `success` | `#A9D989` | `#276238` | Confirmed success label/icon |
| `warning` | `#F3CC77` | `#7A4B00` | Warning label/icon |
| `info` | `#A8CAFF` | `#245BA8` | Informational label/icon |

### Application rules

- Dark mode preserves the site's near-black and lime pairing. Use lime for identity, active controls and key numbers; neutral light text keeps longer reading comfortable.
- Light mode is predominantly white and black. Primary buttons are black with white labels. Lime is optional decoration or a contained accent with black text; never use lime text, a lime-only icon or a lime-only control boundary on white.
- “Black as secondary colour” means the second principal brand colour after the white background. It does not mean rendering secondary body text at full black; supporting text uses the greys above.
- Essential borders use `controlBorder`; the website's faint lime hairlines are appropriate only for decoration. Do not copy its lowest text opacities onto interactive app labels.
- Selected cards use an outline plus a checkmark and accessible selected state. Filled segments use `actionFill` and `actionForeground`. Colour alone must not communicate selection, errors or chart categories.
- Semantic status colours are limited to actual status information. Pair them with a symbol and clear text. Brand lime is not a universal success signal.
- Native sheets, menus, keyboard appearance, navigation bars, status-bar content and launch screen must agree with the active theme. Avoid a white flash when opening in dark mode.
- Use theme-specific artwork or template rendering where appropriate. Do not invert photographs or blindly tint every existing raster illustration.

## 4. Type, spacing and imagery

Use the site's geometric wordmark. The native app now includes its geometry ported from the website, the website's sampled runner data, and licensed Archivo regular/italic variable fonts. Do not approximate the wordmark with the prototype's Playfair Display text.

Use the iOS system sans-serif for functional UI and monospaced digits for measurements. Archivo may be introduced for prominent branded headings once its asset and licence are available. This preserves the site's bold sans-serif direction while supporting native text behaviour. Playfair Display is not the new iOS heading style.

| Role | Starting size | Treatment |
| --- | --- | --- |
| Welcome headline | 36–44 pt | Bold, short, scales to available space |
| Screen title | 28–34 pt | Bold, typically leading aligned |
| Section heading | 20–22 pt | Semibold |
| Body / input / action | 17 pt | Regular body, semibold action |
| Supporting text | 15 pt | Regular |
| Caption / step label | 13 pt | Medium; monospaced where useful |
| Main measurement | 40–56 pt | Bold, monospaced digits |

These are base sizes, not fixed ceilings. Support Dynamic Type, wrapping and larger accessibility sizes. Decorative metadata may use uppercase; instructions and buttons use sentence case.

Use a spacing scale of 4, 8, 12, 16, 24, 32 and 48 pt. Start with 24 pt horizontal margins, reducing to 16 pt when space is tight. Buttons are at least 52 pt tall and every interactive target at least 44 × 44 pt. Start with 14 pt control corners and 20 pt card corners. Prefer quiet surface contrast and fine rules over heavy shadows.

Dot-matrix athletes are the preferred welcome/empty-state illustration direction: lime on dark, black on white. Keep essential text separate from the art. Existing avatars and body illustrations are candidate assets, pending visual review on both backgrounds; their presence in the repository does not make them final native artwork.

## 5. Native screens and interaction

Preserve the current flow initially:

Welcome → Name / sex → Date of birth → Body / diet → BMI → Physique → Goal → Training preferences → Summary → Sign up. Sign in remains accessible from Welcome, with links between the authentication screens.

Use a native navigation stack with back-swipe support. Welcome and authentication are outside the questionnaire progress count; the seven questionnaire screens from Name through Training show consistent “Step n of 7” progress, and Summary is the review destination. BMI remains in this sequence for initial parity even though it displays a result.

Each questionnaire screen has a native back affordance, title, brief explanation, content and one primary action. Place the footer relative to the real safe area. Allow vertical scrolling when text grows or the keyboard appears. Remove the desktop device frame, mock notch, fixed status-bar offsets, absolute illustration positioning and global `0.82` scaling approach.

Use native date pickers, measurement entry, pickers/steppers and toggles with explicit labels. Preserve values on back navigation. Let users edit summary sections and return to their review without losing later answers. Store measurements numerically with units and format them for display, rather than storing height as a display string.

Authentication forms need persistent field labels, appropriate keyboards, password visibility controls and autofill. Treat verification as a service-backed flow; do not carry forward the mock success alerts as real account creation. Loading indicators belong inside the initiating action, prevent duplicate submission and retain entered values after recoverable errors.

BMI is a calculated measurement screen, not proof of body composition or plan generation. Review its inherited explanatory copy before shipping. Summary should say the profile is ready; only state that a plan has been generated after an actual plan exists.

## 6. Motion and feedback

Movement should reinforce cause and effect. Use native navigation and sheet transitions as the baseline; the timing below applies to custom component motion.

| Interaction | Intended motion | Target timing |
| --- | --- | --- |
| Button press | Subtle fill change and optional scale to 0.98, then release | 100–150 ms |
| Card selection | Checkmark appears, border/fill changes with a restrained spring | 180–250 ms |
| Step progress | Progress indicator moves to the new step | 200–250 ms |
| Metric change | Short numeric transition; maintain stable alignment | 180–250 ms |
| Welcome artwork | Reference runner, terrain and cloud loop while screen 1 is visible; pause offscreen | 720 ms source stride; 30 fps canvas |
| Second introduction artwork | Particle cheetah sampled only from the supplied MP4; trailing streaks and scrolling ground | 1,500 ms source gallop; 30 fps canvas |
| Final introduction artwork | Back-view particle athlete raises and lowers beneath a fixed bar; hands stay attached and the full motion fits the screen | 3,600 ms controlled pull-up; 30 fps canvas |
| Validation message | Inline appearance without displacing focused input unnecessarily | 150–200 ms |

Use light selection haptics for deliberate discrete changes and a success haptic only for a confirmed completed action. Avoid haptics on every keystroke or every animation frame.

Respect Reduce Motion: remove scaling, particle assembly and travel effects, using immediate updates or short fades. Decorative animation must not delay the primary action, loop throughout form entry or continue offscreen/in the background. Remove the prototype's mandatory two-second splash waits. The system launch screen is static; optional welcome animation begins after the app is usable.

## 7. Swift implementation handoff

This document establishes design only. Future implementation should proceed in this order:

1. Create the native SwiftUI project and adaptive colour asset catalogue. Build previews in both appearances before porting screens.
2. Establish shared typography, spacing and motion constants, button styles, fields, selection cards, metric cards and an onboarding screen container.
3. Port `OnboardingData` into a typed Swift model; centralise validation and derived values such as age and BMI. Review prototype defaults and boundary cases instead of silently treating defaults as user-confirmed answers.
4. Port the onboarding flow and review screen, replacing custom web-oriented layout and gestures with native equivalents.
5. Add authentic branding assets, then refine motion and haptics with accessibility alternatives.
6. Implement persistence and authentication as explicit functional work. Workout tracking, movement analysis and plan generation require separate product implementation.

Use adaptive named assets for app-owned colours and semantic system styling for native components. The default appearance is System. Per the 8 October references, a sun/moon control beside the wordmark toggles Light/Dark and persists that choice. Its context menu restores System. Apply the user's chosen appearance to the app, including native navigation and sheets.

## 8. Acceptance criteria for future UI work

- Every screen works in dark and light appearance, including sheets, loading, empty, error, selected, pressed and disabled states.
- Dark backgrounds match `#050505`; the brand lime matches `#E8FF6B`. Light screen backgrounds are white and primary actions/text are black.
- Theme changes preserve navigation position and entered data, without restarting onboarding.
- Normal text targets at least 4.5:1 contrast; large text and essential control graphics target at least 3:1. Check actual rendered colour pairs, including transparency and raised surfaces; decorative separators are not control boundaries.
- Layout remains usable on small and large iPhones, with the keyboard visible, at large Dynamic Type sizes and with VoiceOver.
- VoiceOver announces field labels, measurement units, selection states and progress. Decorative imagery is excluded from the reading order.
- Reduce Motion removes decorative travel/scale effects; forms and primary actions remain immediately usable.
- No prototype-only success claim, forced splash delay or mocked device chrome appears in the shipped native experience.

These are implementation acceptance criteria for the full migration. All three introduction screens now support both appearances, native animated heroes, theme persistence, accessible labels, fixed safe-area controls and scrollable content. The second screen follows the cheetah mockup, with “Build a stronger you in motion.” and the second dot active. Its motion comes only from the supplied `cheetah-running.mp4`. The final screen follows the pull-up reference, with “Every movement counts.”, a native articulated athlete and the third dot active in both themes. Next advances 1 → 2 → 3; native paging supports swiping back. Screen 3's Finish introduction arrow and all Skip actions lead to Home; introduction completion persists. The full questionnaire and authentication remain future work. See `foursets-ios/README.md` and `foursets-android/README.md` for build, validation and asset provenance.


## 9. Home screen — 11 October reference

The home screen keeps the same adaptive palette and wordmark. A sun/moon toggle
sits beside the logo and a circular Account control sits at the top right. The
main artwork is the supplied muscular 3D sculpt that rotates around its vertical
centre with a horizontal drag. Use a continuous, shaded surface with no detached particles;
keep the whole body visible above the bottom actions in both appearances.

The right edge has a compact line rail for Home, Timeline, Dashboard, Nutrition
and Socials. Touch proximity changes marker length and label position. A single
drag scrubs through destinations, with discrete accessible buttons as an
alternative. Its position must not shift when the selected destination changes.

Three circular bottom actions are Register a workout, Schedule a workout and
Learn. Registration is the filled primary circle; the others are quiet outlined
circles. Account is a local guest profile for now. The other destinations and
action sheets identify upcoming functionality without claiming completed work.

### Home model — 12 October update

Use the user-supplied `muscular_male_posed.glb` in place of the previous point-cloud
figure. Retain its muscular proportions and posed stance, fitting the complete
figure inside the viewport through every rotation. Use a solid lime-lit surface
on the dark background and a graphite surface on white. Preserve muscle relief
through normals, directional lighting and depth occlusion. Avoid floating points,
bloom and any particle treatment that breaks up the outer silhouette.

Keep the existing Home composition, header, Account control, right navigation
rail, gestures and bottom actions. Rotation stays native and responds directly
to dragging; rendering should stop when the figure is still. Reduce Motion removes
inertial easing. The original supplied file stays untouched; a mobile-optimized
mesh is bundled instead. Include the model creator's attribution in Account.
The source face is retained for this review pass pending the user's preference
between its original appearance and the earlier anonymous-face direction.


### Muscle interaction — 12 October update

The model is now the entry point for logging completed exercise. Keep the
existing solid lime/graphite material. Supported regions: chest, back, shoulders,
traps, biceps, triceps, forearms, quads, glutes, hamstrings and abs.

A tap resolves the frontmost visible 3D surface at its current rotation. Hold
that orientation while a fine connector grows from a small selection ring to a
rounded exercise panel. Choose the panel's upper or lower position to leave the
tapped region visible. Dim the rest of Home subtly; keep the model legible.
Use a 0.28-second entrance, a short fade on dismissal and restrained haptics.
Respect Reduce Motion, Dynamic Type, VoiceOver and keyboard avoidance.

The panel offers search and a scrollable exercise list for the selected muscle.
Choosing an exercise leads to a compact sets/reps/optional-kg form (seconds for
holds), then a saved confirmation with Add another and Undo. Register a workout
opens today's local log and earlier entries. Closing restores direct rotation.
The model's colours do not yet encode training status. Future green/red scoring
must be built on actual logged work and an explicit load/recovery model.


## Native personal screens · October 2026

Timeline, Dashboard, Nutrition and Socials now use native SwiftUI scrolling,
forms, date pickers, sheets and Swift Charts within the lime/black and black/white
palette. Keep the right-edge rail fixed while dragging; use compact numbered
markers on content pages. Keep full destination names available to VoiceOver.
Each new header and visible card reveals with a short, staggered rise and fade;
Reduce Motion bypasses the choreography. Offscreen content is lazy and reveals
when it enters view. Leave typography and system inputs free to grow with Dynamic Type.

Use real local data and honest empty states. Dashboard presents logged activity,
not inferred fitness or recovery. Apple Health values must show their period or
sample timestamp. The optional body map uses the same selectable 3D regions,
with relative seven-day set counts from red (none) to green (most); no-data bodies
retain the original material. Nutrition is a review-before-save photo/text journal;
Vision hints need confirmation and on-device language estimates must remain
editable. Socials is a private weekly recap with user-initiated native sharing.
