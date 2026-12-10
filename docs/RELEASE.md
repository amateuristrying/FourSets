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

## Android: direct download from the website

FourSets is also offered as an APK on https://foursets.pages.dev, outside Google Play.

- ✅ Release key: `~/.foursets-signing/foursets-release.jks` (alias `foursets`, passwords in
  `README-PASSWORDS.txt` next to it). SHA-256
  `64:AB:7C:27:D6:2B:B2:D3:D6:F1:76:2D:51:AE:74:3A:04:4A:96:0D:6F:88:E4:CD:AD:D1:D6:B9:93:67:DC:41`.
  **Back this folder up.** Without it, website users can't update without uninstalling.
- ✅ CI: `.github/workflows/android-release.yml` restores the key from the
  `FOURSETS_KEYSTORE_BASE64`, `FOURSETS_KEYSTORE_PASSWORD`, `FOURSETS_KEY_ALIAS` and
  `FOURSETS_KEY_PASSWORD` secrets, runs the unit tests, builds a signed APK, checks the
  certificate and publishes it as the latest GitHub release.
- To ship an update, tag a commit and push the tag:

  ```bash
  git tag android-v1.0.1 && git push origin refs/tags/android-v1.0.1
  ```

  The website links to `releases/latest/download/foursets-android.apk`, so it serves the new
  version automatically.
- When you move to Google Play, choose **Use my own app signing key** with this key (or
  people who installed from the website will need to uninstall first), and add the Play
  fingerprint to the website's `assetlinks.json`.

## Known limits (not blockers)

- No accounts, cloud sync or backup across devices. Data stays on one device.
- Workout reminders aren't built yet.
- The prototype's profile questions (body stats, goals, training plan) aren't in the native
  apps yet.
- On Android 8.0–8.1, a camera photo picked for a meal may appear rotated.
