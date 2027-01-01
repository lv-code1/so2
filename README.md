# SO2 Overlay

ESP + Aimbot overlay for Standoff 2 (no root required)

## Fixed Issues

- ✅ Gradle Wrapper complete — gradlew, gradlew.bat, gradle-wrapper.jar (43KB)
- ✅ AndroidManifest icon fixed — uses @android:drawable/ic_dialog_info
- ✅ GitHub Actions — uses gradle/actions/setup-gradle@v3, no wrapper download needed
- ✅ Release signing — debug keystore auto-generated, signingConfigs in build.gradle
- ✅ Build order — Debug APK built and uploaded first, then Release
- ✅ OpenCV — official org.opencv:opencv:4.10.0 from Maven Central
- ✅ Caching — single mechanism via gradle/actions/setup-gradle

## Features

- **ESP** — see enemies through walls (boxes, lines, health bars)
- **Aimbot** — auto-aim at nearest enemy in FOV
- **No root** — uses overlay permission + accessibility service
- **Google login works** — doesn't modify game APK

## Build

### GitHub Actions (Recommended)

1. Fork this repo
2. Go to Actions → Build SO2 Overlay → Run workflow
3. Download APK from artifacts

### Local

```bash
# Generate debug keystore (first time only)
keytool -genkey -v -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"

# Build
./gradlew assembleDebug
```

## Usage

1. Install APK
2. Open app, grant overlay permission
3. Enable accessibility service
4. Tap "Start Overlay"
5. Launch Standoff 2

## Settings

Adjust in code:
- `enemyColorLower/Upper` — HSV color range for enemy detection
- `aimFov` — aimbot field of view
- `aimSpeed` — aimbot speed (lower = more legit)

## Dependencies

- OpenCV: `org.opencv:opencv:4.10.0` (official, Maven Central)
- Android SDK 34
- Kotlin 1.9.0
- Gradle 8.5

## Warning

- Use at your own risk
- Anti-cheat may detect
- Use alt account, not main
