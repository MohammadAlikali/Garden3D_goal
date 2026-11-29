# Life Garden — Architecture & Installation Guide

## Platform & SDK Compatibility
- **Minimum SDK:** Android 7.0 (API 24)
- **Target / Compile SDK:** Android 16 (API 36)
- **Language & UI:** Kotlin + Jetpack Compose + Material 3
- **Persistence:** Room Database (SQLite) + Jetpack DataStore Preferences
- **3D Rendering Engine:** Native OpenGL ES 3.0 (`GLSurfaceView` + `GardenGLRenderer` + `GardenMeshBuilder`), chosen over external WebView/Three.js or large native C++ bundles for universal Android compatibility, zero runtime network dependency, deterministic lifecycle handling (`onPause`/`onResume`), and automatic fallback to an interactive 2D Compose `Canvas` (`Garden2DFallbackCanvas`) on devices without OpenGL ES 3.0.

## Build & Run (Android Studio / Windows / Linux / macOS)
1. Open the root folder in **Android Studio** (Meerkat or newer with JDK 17/21 and Android SDK 36).
2. Let Gradle sync complete (no API keys or cloud accounts are required).
3. Select a physical Android device or Android Emulator (API 24+) and click **Run**, or build via CLI:
   - Windows: `gradlew.bat assembleDebug`
   - Linux/macOS: `gradle assembleDebug` (or `./gradlew assembleDebug`)
   - Release App Bundle: `gradle bundleRelease`
4. Run local unit & Robolectric tests:
   - `gradle :app:testDebugUnitTest`

## Offline Guarantee
All features—goals, tasks, planner, calendar (Gregorian & Solar Hijri), Time Machine, habits, focus timer, journal, statistics, 3D/2D garden, nature soundscape, and JSON/CSV backup & restore via Android Storage Access Framework—work 100% offline with zero network permissions or cloud accounts.
