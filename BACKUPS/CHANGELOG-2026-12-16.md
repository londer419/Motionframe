# MotionFrame — Development report
Date: 2026-12-16

## Implemented in this update
- Added a deterministic camera motion engine: 1.5× zoom, aspect-aware 9:16 crop, horizontal-only translation, smooth-step easing and alternating per-image direction.
- Combined portrait crop and pan into one Media3 matrix transformation so landscape photos pan across their full source width rather than a pre-cropped center strip.
- Added a portrait preview with asynchronous, sampled bitmap decoding.
- Added additive multi-photo selection, per-photo duration controls, reordering and removal on Android.
- Replaced the background-thread Transformer start with application-thread lifecycle handling.
- Added Media3 image frame rate configuration, 1080×1920 crop presentation and H.264 output configuration.
- Added export progress polling, cancellation, and background MediaStore copy/publication.
- Added a Web renderer using Mediabunny for H.264 MP4 generation from a 1080×1920 canvas.
- Added unit tests for motion easing, direction alternation and horizontal translation.
- Added Android and Web CI workflows and repaired the Android SDK setup approach.

## Verification status
- Source changes are committed to the GitHub repository.
- Web CI: typecheck and production build passed; GitHub Pages deployment completed successfully.
- Android CI: JVM tests for the latest preview viewport commit passed; APK assembly was still running when this report was updated.
- No physical Android device or Moto G42 export test was executed in this environment. Browser MP4 export was typechecked and built, but not exercised in a real browser session.
- Do not treat this report or a successful CI compile as release certification.

## Outstanding release gates
- Confirm Android compilation against the pinned Media3 1.5.1 dependency. An initial compile found a wrong Effects import; the package was corrected and a new CI run is required to confirm the fix.
- Confirm Web typecheck/build against Mediabunny 1.66.7.
- Inspect generated MP4 metadata and frame samples.
- Validate portrait output orientation and EXIF-rotated image parity.
- Exercise long exports, low-memory conditions, cancellation, low storage and app lifecycle interruption.
- Execute physical-device testing on Android 13 Moto G42.
- Verify MP4 export on each supported browser/encoder combination.
