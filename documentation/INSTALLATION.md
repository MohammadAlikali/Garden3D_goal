# Installing & Building Life Garden

## Android Device Installation
1. Open the project in **Android Studio** (Meerkat or newer).
2. Connect an Android 7.0+ (API 24+) device with USB debugging enabled, or start an Android Emulator.
3. Click **Run** (`app`), or build the APK from the terminal:
   - **Windows:** `gradlew.bat assembleDebug`
   - **Linux / macOS:** `./gradlew assembleDebug` (or `gradle assembleDebug` in container environments)
4. Output APK location: `app/build/outputs/apk/debug/app-debug.apk`.
5. Release App Bundle (AAB): `gradlew.bat bundleRelease` -> `app/build/outputs/bundle/release/app-release.aab`.

## Requirements
- **Minimum SDK:** 24 (Android 7.0)
- **Target / Compile SDK:** 36
- **Account / API Keys:** None required. 100% offline.
