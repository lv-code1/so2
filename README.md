# SO2 Overlay

Fixed version with all 12 errors corrected.

## Fixes Applied

1. ✅ Foreground Service starts properly on Android 14 with mediaProjection type
2. ✅ MediaProjection permission requested before starting service
3. ✅ Crash after Start Overlay fixed (proper permission flow)
4. ✅ Floating menu with settings and switches added
5. ✅ Overlay touch handling fixed
6. ✅ ScreenAnalyzer connected to OverlayService
7. ✅ ESP receives enemy data from ScreenAnalyzer
8. ✅ Aimbot receives target coordinates from ScreenAnalyzer
9. ✅ OpenCV memory leaks fixed (reusable Mats, proper release)
10. ✅ Performance optimized (15fps analysis, frame skipping)
11. ✅ Full error logging added (Log.e/Log.i with TAG)
12. ✅ Stable signing key (release.keystore)

## Build

```bash
./gradlew build
```

For release builds, generate release.keystore:

```bash
keytool -genkey -v -keystore release.keystore -alias so2overlay -keyalg RSA -keysize 2048 -validity 10000
```

## Usage

1. Open app
2. Grant overlay permission
3. Enable accessibility service
4. Start overlay (screen capture permission will be requested)
5. Use floating menu to toggle ESP/Aimbot settings
