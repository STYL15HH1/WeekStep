# Building WeekStep

Use JDK 17, Android SDK platform 35, build tools 35.0.0 and platform tools. Set JAVA_HOME and ANDROID_HOME or configure the SDK in Android Studio. The project targets API 35 and requires API 26 (Android 8.0) or later.

Run these from the project root. On Windows substitute gradlew.bat for ./gradlew.

```sh
python scripts/verify-resources.py
./gradlew test lintDebug lintRelease assembleDebug assembleRelease
```

The Gradle 8.11.1 wrapper verifies its distribution checksum. Dependency repositories are Google and Maven Central, with the plugin portal for plugins. Debug builds use a local development certificate. The release task produces a minified unsigned APK under app/build/outputs/apk/release. Maintainer signing happens offline outside the source tree. No signing material is needed for CI.

## Instrumentation

Use a **disposable emulator only**. Some tests clear the application database. Never run these tests against an installation containing personal data. Use API 35, English, 864×1854 px at 360 dpi (384×824 dp), default font size and no physical BLE device. Run `./gradlew connectedDebugAndroidTest`. Tests exercise simulated telemetry and controls. Screen fixtures use synthetic activities.

## Installation

Download the APK and SHA256SUMS.txt from the same GitHub Release. Run `sha256sum -c SHA256SUMS.txt` or compare `Get-FileHash .\WeekStep-1.2.0.apk -Algorithm SHA256` with that file. Android SDK users can also run `apksigner verify --verbose --print-certs WeekStep-1.2.0.apk`.

A debug beta uses a different signing certificate. Export a JSON backup from beta08 and verify a readable copy outside app storage before uninstalling. Older betas may need to update to beta08 first. Install the public APK, restore the backup and reselect the treadmill. Uninstalling removes local records. Future official updates must use the same release certificate.
