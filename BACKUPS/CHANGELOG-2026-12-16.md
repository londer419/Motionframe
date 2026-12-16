# MotionFrame — Development report
Date: 2026-12-16

## Implemented in this update
- Added a deterministic camera motion engine: 1.5× zoom, horizontal-only translation, smooth-step easing and alternating per-image direction.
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
- No successful build result for these latest commits has yet been confirmed in this report.
- No physical Android device, Moto G42, or browser export test was executed in this environment.
- Do not treat this report or a successful CI compile as release certification.

## Outstanding release gates
- Confirm Android compilation against the pinned Media3 1.5.1 dependency.
- Confirm Web typecheck/build against Mediabunny 1.66.7.
- Inspect generated MP4 metadata and frame samples.
- Validate portrait output orientation and EXIF-rotated image parity.
- Exercise long exports, low-memory conditions, cancellation, low storage and app lifecycle interruption.
- Execute physical-device testing on Android 13 Moto G42.
- Verify MP4 export on each supported browser/encoder combination.
