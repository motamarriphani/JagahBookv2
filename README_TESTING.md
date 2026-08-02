# PinBook testing workflow

## Fast local checks

```powershell
./gradlew.bat testDebugUnitTest --console=plain
./gradlew.bat assembleDebug --console=plain
```

The unit suite covers coordinate formats, WhatsApp `geo:` payloads, address-vs-label classification, Room persistence/search, and external intent contracts.

## Device smoke test

With USB debugging enabled and an authorized device connected:

```powershell
./scripts/test-device-smoke.ps1
```

Use `-Serial <adb-serial>` when more than one device is connected, or `-SkipBuild` to reuse the current APK. The script installs the debug APK, sends a WhatsApp-style `ACTION_SEND` intent, and captures activity state, UI hierarchy, screenshot, installation output, and logcat under `test-results/device-smoke/`.

## Test matrix

| Area | Cases |
|---|---|
| Incoming location | WhatsApp `geo:`; whitespace; labeled `geo:`; Google Maps short URL; long URL; `query`, `@`, and `!3d/!4d` coordinates; malformed/empty text |
| Form semantics | No imported label; clean place-name suggestion; address-like text; manual label/address; save/update; parsing/loading/error states |
| Persistence | Insert, edit, delete, favorite, search, Room migration, missing coordinates |
| External apps | `ACTION_VIEW` with `geo:`; `ACTION_SEND text/plain` with a complete `geo:` payload; no-coordinate fallback |
| Device lifecycle | Cold launch, shared intent launch, relaunch, rotation/background resume, offline parsing |

## Third-party verification

PinBook's own contract is tested with intent assertions. Google Maps, WhatsApp, and Rapido are then checked on the physical device with the same payloads. A third-party app may still change its internal handling; captured intents and UI/logcat artifacts make that distinction visible.
