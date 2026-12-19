# CivicOS — Android launcher starter

Target device profile: Nakamichi NAM5240, landscape 1280×720, Android 13+.

## Included
- Landscape Android app shell using a local WebView dashboard.
- Swipe left/right page gesture, swipe down customization, swipe up app drawer, long-press customization.
- Accent colour, dashboard background presets and brightness appearance control.
- System media-volume slider via Android `AudioManager`.
- Google Maps handoff via navigation intent (opens the installed Google Maps app).
- YouTube, YouTube Music, Spotify and Android Settings launch handoffs.
- Responsive dashboard with Civic-inspired animated vehicle illustration.

## Important limitations in this starter
- The map panel is a visual placeholder; tapping it launches Google Maps. A real embedded live map requires Google Maps SDK/API key and network/location permissions.
- Music source buttons launch the selected app. The launcher does not scrape or embed YouTube playback.
- The car is a stylized vector illustration, not a photorealistic 3D model. A proper 3D model can be added later (GLB + SceneView/Filament).
- Gesture recognition is a first-pass implementation and should be tuned on the actual touchscreen.

## Build the APK
Open this folder in Android Studio (Giraffe or newer), allow Gradle sync, install Android SDK Platform 35 and Build Tools, then choose:
**Build → Build Bundle(s) / APK(s) → Build APK(s)**

The debug APK will be at:
`app/build/outputs/apk/debug/app-debug.apk`

For a release APK, configure signing in Android Studio and build a signed APK.

## Device validation
Install the debug APK on the NAM5240 and test:
1. Screen fit / overscan at 1280×720.
2. Volume slider and physical steering-wheel volume controls.
3. Google Maps installed package and navigation handoff.
4. Exact package names for YouTube / YouTube Music / Spotify on the head unit.
5. Startup behavior and default launcher selection.

## v1.1 changes
- Fixed: all app buttons said "App not installed" on Android 11+ (missing `<queries>` package-visibility declaration).
- Fixed: Maps button used an empty navigation intent; it now launches Google Maps directly (geo fallback, no crash).
- Fixed: Bluetooth button opened generic Settings; it now opens Bluetooth settings.
- New: real app drawer (Apps button / swipe up) with icons, launches any installed app.
- New: play/pause, next, previous buttons control the active media app.
- New: volume slider stays in sync with steering-wheel volume buttons.
- New: can be set as the Home app; launcher icon; system bars re-hide after returning from other apps; date in header.
- Target SDK set to 33 (Android 13) for best head-unit compatibility.

## Easiest build (no Android Studio)
Upload this folder's contents to a new GitHub repo -> Actions tab -> "Build CivicOS APK" -> download the `CivicOS-APK` artifact.
Or locally with JDK 17 + Android SDK 35: `./gradlew assembleDebug`.
