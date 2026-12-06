# Release checklist

Status as of 6 December 2026. Items marked ✅ are done in the repository. The rest need
your accounts or a decision, so they can't be done from here.

## Both apps

- ✅ Native builds: Swift/SwiftUI (iOS) and Kotlin/Compose (Android). They have the same
  features, with the same data rules and the same motion.
- ✅ Privacy policy draft: [`PRIVACY.md`](PRIVACY.md).
  - [ ] Fill in the date and contact, review it, and host it at a public URL.
- [ ] Test on physical devices:
  - health data with a real watch or band (Apple Health; Health Connect);
  - Apple Intelligence meal estimates on a supported iPhone;
  - haptics;
  - 3D frame rate and heat on an older phone.
- [ ] Store listing: screenshots, description, support URL, age rating.

## iOS (`foursets-ios/`)

- ✅ Privacy manifest: `FourSets/PrivacyInfo.xcprivacy`. No tracking and no collected data.
  The one required-reason API is UserDefaults (CA92.1).
- ✅ HealthKit entitlement and the purpose string for reading health data.
- ✅ The full test suite runs with normal simulator signing. The health-permission test
  needs the HealthKit entitlement, so don't pass `CODE_SIGNING_ALLOWED=NO`.
- [ ] Choose your **Development Team** in Xcode → FourSets target → Signing & Capabilities.
  Then turn on HealthKit for the App ID.
- [ ] Confirm the bundle identifier. It's currently `com.foursets.native`.
- [ ] App Store Connect privacy answers: **Data Not Collected**, which matches the manifest.
  Provide the privacy policy URL.
- [ ] Archive (Product → Archive) and upload.

## Android (`foursets-android/`)

- ✅ R8 code and resource shrinking for release: about 7 MB, down from 27 MB for debug.
  The shrunk build was checked on the emulator, including saving and reloading data.
- ✅ Release signing reads `keystore.properties`. That file isn't committed.
- ✅ Health Connect permissions, the rationale screen and the Android 14+ permission-usage
  entry point.
- ✅ Automated UI tests (`app/src/androidTest`):
  - first launch in light mode and the two-page intro handoff;
  - the saved theme choice;
  - every section in the navigation rail;
  - logging a workout and relaunching;
  - saving a meal.
- [ ] Create an upload key. You set the passwords at its prompt; keep the file and
  passwords safe, because losing them blocks future updates:

  ```bash
  keytool -genkeypair -v -keystore ~/foursets-upload.jks -alias foursets-upload -keyalg RSA -keysize 4096 -validity 10000
  ```

  Then create `foursets-android/keystore.properties`:

  ```properties
  storeFile=/Users/you/foursets-upload.jks
  storePassword=…
  keyAlias=foursets-upload
  keyPassword=…
  ```

- [ ] Build the bundle:

  ```bash
  cd foursets-android && ./gradlew :app:bundleRelease
  ```

  Upload `app/build/outputs/bundle/release/app-release.aab` and enrol in Play App Signing.
- [ ] Play Console:
  - complete the **Health Connect declaration**: read-only steps, active calories, heart
    rate, oxygen saturation and sleep, with the reason "show on the user's dashboard";
  - complete the **Data safety** form: no data collected or shared;
  - add the privacy policy URL.
- [ ] Confirm the application ID. It's currently `com.foursets.app`.

## Known limits (not blockers)

- No accounts, cloud sync or backup across devices. Data stays on one device.
- Workout reminders aren't built yet.
- The prototype's profile questions (body stats, goals, training plan) aren't in the native
  apps yet.
- On Android 8.0–8.1, a camera photo picked for a meal may appear rotated.
