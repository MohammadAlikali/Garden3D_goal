# Life Garden — Asset & 3D Rendering Guide

## Chosen 3D Renderer: OpenGL ES 3.0 (`GLSurfaceView`)
- Implemented natively in `com.example.garden3d` (`GardenMeshBuilder.kt`, `GardenGLRenderer.kt`, `GardenGLSurfaceView.kt`) with an interactive 2D Canvas fallback (`Garden2DFallbackCanvas.kt`).
- Selected for universal Android device support (API 24+), zero external `.so` bloat, deterministic lifecycle handling (`onPause`/`onResume`), and full offline determinism.

## Bundled Assets
- **Fonts:** `Fraunces`, `Plus Jakarta Sans`, and `Vazirmatn` bundled locally in `app/src/main/res/font/`.
- **Illustrations & Launcher Icon:** Bundled in `app/src/main/res/drawable/` and `app/src/main/res/mipmap-*/`.
- **3D Meshes & Audio:** Generated procedurally in memory with zero external copyrighted binaries. See `assets/ASSET_LICENSES.md` for full details.
