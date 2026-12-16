# MotionFrame

MotionFrame is a cross-platform photo-to-cinematic-video editor.

## Project status
**Early development / not a release build.** The current Android application has a native photo-selection and slideshow-export foundation. The web client has photo sequencing and an experimental canvas preview. Cinematic pan parity and final MP4 export are not complete.

## Modules
- `android/`: Kotlin Android application using Media3 Transformer.
- `web/`: React + TypeScript + Vite browser client.
- `.github/workflows/android.yml`: Android CI build and APK artifact upload.

## Build Android
Install JDK 17 and Android SDK, then run:
```bash
cd android
gradle assembleDebug
```
APK output: `android/app/build/outputs/apk/debug/app-debug.apk`.

## Release quality gates
Verify on physical Android 13 hardware, including Moto G42: multiple photo selection and ordering; per-photo durations; preview/export frame parity; strictly horizontal camera movement; edge coverage; MP4 H.264 playback and gallery save; long projects, cancellation, memory pressure and lifecycle interruptions. A CI compile is not proof of device-level behavior.
