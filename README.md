# PinBook

PinBook is a native Android app for saving, searching, sharing, and opening locations.

## Run locally

**Prerequisites:** [Android Studio](https://developer.android.com/studio) with JDK 17 or newer.


1. Open this directory in Android Studio.
2. Allow the Gradle project to sync.
3. Run the `app` configuration on an emulator or physical device.

To run local unit tests from a terminal:

```powershell
.\gradlew.bat testDebugUnitTest
```

The debug build uses Android's standard debug keystore. Release builds require
`KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` to be configured.
