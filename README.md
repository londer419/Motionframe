# MotionFrame

MotionFrame is a cross-platform photo-to-cinematic-video editor.

## Project status
**Foundation / implementation in progress. Not a release build.** A successful CI compile does not certify export parity, MP4 encoding, or Moto G42 compatibility.

## Modules
- `android/`: Kotlin + Jetpack Compose Android application.
- `web/`: React + TypeScript browser client.
- `.github/workflows/android.yml`: Android CI build and APK artifact upload.

## Build Android locally
Install JDK 17 and Android SDK, then run:
```bash
cd android
gradle assembleDebug
```
APK output: `android/app/build/outputs/apk/debug/app-debug.apk`.

## Release quality gates
Verify on physical Android 13 hardware, including Moto G42: multi-photo selection and ordering; per-photo durations; preview/export frame parity; horizontal-only movement; no uncovered pixels; MP4 H.264 playback and gallery save; long projects, cancellation, memory pressure and lifecycle interruptions. Do not treat a CI build as proof of device-level behavior.
