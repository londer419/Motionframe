# MotionFrame

MotionFrame converts a sequence of photographs into a vertical cinematic MP4 with an automatic horizontal camera pan.

## Current implementation

**Development build — not yet release-certified.**

### Android
- Kotlin application with multi-document photo selection.
- Additive photo selection, per-photo duration (1–15 seconds), reordering and removal.
- Animated portrait preview with 1.5× crop zoom, eased horizontal pan and alternating direction.
- Media3 Transformer pipeline configured for 1080×1920 crop presentation, 30 FPS image inputs and H.264 MP4 output.
- Progress polling, export cancellation, and publication to Movies/MotionFrame using MediaStore.
- Minimum Android API 29; Android 13 is supported by the target configuration.

### Web
- React + TypeScript application.
- Multi-photo selection, per-photo duration, ordering and animated 9:16 preview.
- Local MP4 export using Mediabunny CanvasSource and browser H.264/WebCodecs support.
- Browser/device compatibility depends on available WebCodecs AVC encoders.

## Build Android

Install JDK 17 and Android SDK Platform 35 / Build Tools 35.0.0:

```bash
cd android
gradle testDebugUnitTest
gradle assembleDebug
```

APK: `android/app/build/outputs/apk/debug/app-debug.apk`.

## Build Web

```bash
cd web
npm install
npm run typecheck
npm run build
```

## Motion specification

- Output canvas: 1080 × 1920.
- Frame rate: 30 FPS.
- Video codec: H.264/AVC.
- Zoom: 1.5× (50% enlargement).
- Horizontal-only pan with smooth-step easing.
- First direction is randomized per project; subsequent photographs alternate direction.
- Images are cropped to fill the portrait frame; no stretching is applied.

The Android preview and export use the same timing/easing/direction rules. The Web renderer implements the same framing model independently.

## Release acceptance gates

A CI build alone is not proof of runtime correctness. Before a production release, complete:
1. Build and test both Android and Web pipelines.
2. Verify generated MP4 metadata (1080×1920 display aspect, 30 FPS, H.264, durations).
3. Compare preview and exported frames for portrait, landscape, EXIF-rotated, transparent and very high-resolution photos.
4. Run export stress tests with large sequences, cancellation, low storage and lifecycle interruptions.
5. Test installation, selection, preview, export and gallery playback on physical Android 13 hardware, specifically Moto G42.
6. Test MP4 export on supported desktop and mobile browsers; report unsupported encoder environments clearly.

No claim of complete device-level validation is made until these gates pass.
