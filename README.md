# NetToggle

Quick Settings tiles for toggling network features on Android:

- **5G** — switches preferred network mode between 4G and 5G
- **Mobile data** — enables/disables mobile data
- **SIM 1 / SIM 2** — enables/disables individual SIM slots

## How it works

- Tiles are `TileService` implementations registered in `AndroidManifest.xml`.
- Toggles run shell commands via Shizuku (`RishHelper`) so they work without root on supported devices.
- SIM state is read fast in-process via `SubscriptionManager` (`SimHelper`), then applied through `service call isub`.
- Background work runs on a single-thread executor (`TileExecutor`).

## Build

Open in Android Studio and build the `app` module. Package id: `com.antidev.fivegtile`.

### CI (GitHub Actions)

Push to `main`/`master` triggers `.github/workflows/build.yml`, which builds a debug APK and uploads it as an artifact.

### Release signing (permanent key)

Generate a keystore once and keep it safe:

```
keytool -genkeypair -v -keystore nettoggle.jks -alias nettoggle -keyalg RSA -keysize 2048 -validity 10000
```

Add these GitHub repository secrets: `KEYSTORE_BASE64` (base64 of the jks), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Then extend the workflow with a release job that decodes the keystore and runs `./gradlew assembleRelease`.

### Versioning

Bump `versionCode`/`versionName` in `app/build.gradle` for each release. Tag releases as `v<versionName>` (e.g. `v1.4`).

> Note: this project was reconstructed from a decompiled APK. The original signing key is not available, so a new build must be signed with your own key (uninstall any prior version first).

## Permissions

- `READ_PHONE_STATE`, Shizuku API permissions, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `SYSTEM_ALERT_WINDOW`.