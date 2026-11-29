# Life Garden — Asset Licenses & Provenance

All bundled assets in **Life Garden** are stored locally inside the Android project with zero runtime network downloads.

| Asset Name | Creator | Source | Local Filename | License | Attribution Requirements | Modifications Made |
|---|---|---|---|---|---|---|
| Fraunces Font | Undercase Type | Google Fonts (via `font-util`) | `app/src/main/res/font/fraunces.ttf` | SIL Open Font License 1.1 | None required for app embedding | Installed locally as static `.ttf` |
| Plus Jakarta Sans Font | Tokotype | Google Fonts (via `font-util`) | `app/src/main/res/font/plus_jakarta_sans.ttf` | SIL Open Font License 1.1 | None required for app embedding | Installed locally as static `.ttf` |
| Vazirmatn Font | Saber Rastikerdar | Google Fonts (via `font-util`) | `app/src/main/res/font/vazirmatn.ttf` | SIL Open Font License 1.1 | None required for app embedding | Installed locally as static `.ttf` |
| App Launcher Emblem | Project Generated Artwork | AI Studio `generate_image` | `app/src/main/res/drawable/life_garden_icon_1795902201713.jpg` + `mipmap-*/ic_launcher*.png` | Project-owned generated asset | None | Centered in 66dp adaptive safe zone & masked for round mipmaps |
| Onboarding Sanctuary Illustration | Project Generated Artwork | AI Studio `generate_image` | `app/src/main/res/drawable/img_onboarding_sanctuary_1795902214292.jpg` | Project-owned generated asset | None | Used in onboarding hero banner |
| Journal Header Illustration | Project Generated Artwork | AI Studio `generate_image` | `app/src/main/res/drawable/img_journal_header_1795902215720.jpg` | Project-owned generated asset | None | Used in Journal screen header |
| 3D Valley, Trees (8 Species × 7 Stages), Flora & Wildlife Meshes | Life Garden Engineering Team | Procedural Kotlin Geometry (`GardenMeshBuilder.kt`) | `app/src/main/java/com/example/garden3d/GardenMeshBuilder.kt` | Project Source License | None | N/A (generated procedurally in memory; no external proprietary `.glb` models needed) |
| Nature Soundscape Audio | Life Garden Engineering Team | Procedural Offline Synthesis (`NatureSoundEngine.kt`) | `app/src/main/java/com/example/core/NatureSoundEngine.kt` | Project Source License | None | Synthesized in real time via Android `AudioTrack` |

## Honest Note on External 3D / Audio Packs
No external copyrighted 3D `.glb`/`.gltf` or `.mp3`/`.wav` files from third-party websites are bundled because external network downloads were avoided to guarantee 100% offline determinism, compact APK size, and verifiable licensing. All 3D botanical species, valley terrain, water, rocks, wildflowers, and articulated wildlife (songbirds, butterflies, pond fish) are built as real 3D triangle meshes in `GardenMeshBuilder.kt` and rendered via native OpenGL ES 3.0 (`GardenGLRenderer.kt`).
