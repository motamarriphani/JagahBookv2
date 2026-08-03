# PinBook Development Log

This file records the repository review, fixes, local toolchain setup, validation, and publishing work completed during the PinBook maintenance session.

## Repository review

- Reviewed the Android/Compose/Room architecture, navigation, shared-link handling, persistence, tests, build configuration, and documentation.
- Identified dead-end manual entry, destructive Room migration behavior, unreliable share routing, unbounded URL resolution, broken template tests, missing reproducible Gradle tooling, and a missing debug signing key.

## Application fixes

- Added manual address and optional Google Maps link fields to the save/edit flow.
- Generated a Google Maps search URI when saving an address without a link.
- Moved shared-intent navigation to the app level so links received while viewing other screens are handled immediately.
- Restricted remote link expansion to HTTPS Google Maps hosts and bounded redirect count/timeouts.
- Added loading and missing-location states to the detail screen.
- Replaced destructive Room fallback migration with an explicit non-destructive migration path.
- Replaced placeholder tests with location metadata, Room persistence/search, and favorite-state coverage.
- Removed unused generator/AI dependencies and stale AI Studio documentation.
- Normalized project naming to `PinBook` and removed mojibake UI characters.

## Build and test setup

- Added `gradlew`, `gradlew.bat`, and the Gradle wrapper JAR/properties.
- Updated the wrapper to Gradle 9.3.1 because AGP 9.1.1 requires that minimum version.
- Installed user-local Temurin JDK 17.0.20.
- Installed Google Android CLI and user-local Android SDK tooling.
- Installed Android Platform Tools 37.0.0 (ADB), Android platform 36/36.1, and Build Tools 36.0.0.
- Configured persistent user environment variables: `JAVA_HOME`, `ANDROID_HOME`, `ANDROID_SDK_ROOT`, and PATH entries for Java, ADB, and Android CLI.
- Set Robolectric tests to API 35, which is supported by the configured Robolectric version.

## Validation

- `testDebugUnitTest` passed successfully.
- `assembleDebug` passed successfully.
- Generated APK: `app/build/outputs/apk/debug/app-debug.apk`.
- Gradle emitted non-blocking SDK XML/deprecation warnings; no build or test failures remained.

## Physical device validation

- Authorized a OnePlus 7T over USB debugging through ADB.
- Existing differently signed package `com.aistudio.pinbook.kxmt` was removed because Android rejected an in-place update with the new debug signing key.
- Installed the newly built debug APK successfully.
- Launched `com.aistudio.pinbook.kxmt/com.example.MainActivity` successfully on the device.

## GitHub publishing

- Branch: `codex/fix-pinbook-reliability`
- Initial fix commit: `a602f39`
- Follow-up build/test commit: `8e5dd21`
- Draft pull request: https://github.com/motamarriphani/JagahBookv2/pull/1

## Notes

- Android Studio was not required for this workflow; the user-local JDK, Android CLI, SDK, Gradle wrapper, and ADB setup were sufficient to build, test, install, and launch the app.
- `local.properties` remains machine-local and is not committed.

## 2026-08-02 follow-up: WhatsApp and Rapido compatibility

- Restored coordinate-based `geo:` intents for the Open With chooser so Rapido can populate a destination while Google Maps continues to resolve the same coordinates.
- Changed shared `geo:` parsing to ignore the raw URI as a label, tolerate surrounding whitespace, and leave the label empty when no meaningful place name is supplied.
- Kept reverse-geocoded address and city data separate from the user-defined label.
- Added a Robolectric regression test for the WhatsApp `geo:` payload shape.
- Rebuilt, ran unit tests, installed the debug APK, and verified the live shared form on the USB-connected OnePlus 7T; the label is empty, the `geo:` URI is retained, and the address is populated.
- Updated the Share action to send the complete coordinate `geo:` URI as `EXTRA_TEXT` and the user label as `EXTRA_TITLE`, matching the payload Rapido can consume.
- Added a regression test ensuring coordinate shares are not prefixed with human-readable text.
- Prevented address-like Google Maps share text from being auto-filled into the user label; it remains in the Address field instead.

## 2026-08-02 test workflow

- Added deterministic coordinate-format and external-intent contract tests.
- Added `README_TESTING.md` with the local, UI, intent, persistence, lifecycle, and third-party test matrix.
- Added `scripts/test-device-smoke.ps1` for build/install, WhatsApp-style intent launch, UI hierarchy, screenshot, activity, and logcat capture through ADB without desktop UI automation.
- Ran the complete unit/build suite successfully and ran the ADB smoke script successfully on the OnePlus 7T; artifacts were written to the ignored `test-results/device-smoke/` directory.
