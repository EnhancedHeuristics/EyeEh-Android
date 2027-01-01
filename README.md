# EyeEh Android

> [!NOTE]
> **Status: Release Candidate (`v1.0.1`, `ca.eyeeh.app`).** `EnhancedHeuristics/EyeEh-Android` is the official companion Android application for [EyeEh](https://eyeeh.ca) ([`EnhancedHeuristics/EyeEh`](https://github.com/EnhancedHeuristics/EyeEh)), prepared for Google Play release.

**EyeEh Android** (`ca.eyeeh.app`) brings independent Canadian business service status monitoring, ISP BGP/DNSSEC telemetry, breach advisories, sector editions, and **on-device diagnostic probes** directly to Android phones and tablets — with **zero user accounts**, **zero tracking cookies**, **zero advertising SDKs**, and **zero GPS/location permissions**.

- **Website:** [https://eyeeh.ca](https://eyeeh.ca)
- **Privacy Policy (Website & App):** [https://eyeeh.ca/privacy/](https://eyeeh.ca/privacy/) · [`PRIVACY.md`](PRIVACY.md)
- **Main Platform Repository:** [EnhancedHeuristics/EyeEh](https://github.com/EnhancedHeuristics/EyeEh)
- **Security Policy:** [`SECURITY.md`](SECURITY.md)
- **Play Store Release Guide:** [`docs/play-store-release.md`](docs/play-store-release.md)

## Key Features

- **Live Canadian Service Status:** Tracks the 33 monitored Canadian business services from `https://data.eyeeh.ca/v1/status.json` with 24h/90d history, incidents, vendor advisories, pinned watchlists, offline Room cache, and a clearly labeled bundled regional-preview fallback if accessed outside Canada or offline on first launch.
- **Canadian Sector Editions & Knowledgebase:** Browse all 10 Canadian industry sector editions, all 13 provinces and territories, regulated-industry IT playbooks, Canadian business registries, and funding reference datasets.
- **Canadian Network & `.ca` DNSSEC Health:** View 40+ ISP & backbone ASN telemetry (RIPEstat, RIPE Atlas, Georgia Tech IODA, PeeringDB), IXPs, and `.ca` DNSSEC status.
- **Physical Infrastructure Atlas:** Explore Canadian data centres, carrier hotels, submarine/long-haul fibre, satellite/ground stations, and provincial/territorial power-grid profiles.
- **Entity Impact & Legal Intelligence Hub:** Browse Canadian entity impact metadata and court/tribunal/CanLII/LEGISinfo metadata-only feeds (zero full-text judgment mirroring).
- **Canadian Breaches & Cyber Advisories:** Search and filter Canadian breach records, ransomware claims, CCCS/OPC/OIPC alerts, and CISA KEV items.
- **Native On-Device Probe Lab:** Execute real **System DNS**, **DoH DNSSEC** (`cloudflare-dns.com` / fallback `dns.google`), **3-sample TCP RTT**, and **HTTPS/TLS/OIDC** probes directly from your device and compare local reachability against EyeEh's backend snapshot.
- **Optional Local Outage Alerts:** Periodic background checks via Android `WorkManager` (15m, 30m, 1h, or 6h intervals) with optional watchlist-only filtering and local Android notifications — no push server or FCM token required.
- **BYOS Custom Endpoint Support:** Point the app to a self-hosted EyeEh-compatible HTTPS fork base URL in Settings.
- **Deep Link Watchlist Import:** Opens root-scoped `https://eyeeh.ca/?watch=...` links directly to import pinned service watchlists (`android:autoVerify="true"`, scoped strictly to `android:path="/"` so `/privacy/` and other web pages always open in the browser).
- **Bilingual & Accessible UI:** Complete **English (CA)** / **Français (CA)** localization (including Android 13+ system per-app language config), Material 3 **System / Light / Dark** themes, monochrome Material You themed icon, and UTC/local time display toggle.

## Technical Overview

| Property | Value |
| :--- | :--- |
| Application ID / Namespace | `ca.eyeeh.app` |
| Current Release | `1.0.1` (`versionCode = 2`) |
| Android SDK | `minSdk = 24`, `compileSdk = 37.2`, `targetSdk = 37` |
| Language & UI | Kotlin `2.4.21`, Jetpack Compose (BOM `2026.12.00`), Material 3 |
| Local Storage | Room (`eyeeh_local.db`, excluded from cloud backup), Jetpack DataStore (`eyeeh_prefs`) |
| Networking & Background | OkHttp `5.5.1` (HTTPS-only via `network_security_config.xml`), WorkManager `2.12.0`, Kotlinx Serialization JSON `1.13.0` |
| Images | Coil Compose `2.7.0` |
| Release Optimization | R8 minification + resource shrinking + full native debug symbols (`mapping.txt` & symbols for Play Console) |
| Privacy & Ads SDKs | **None** (zero Firebase, zero Play Services, zero analytics/crash SDKs, zero ad SDKs) |
| Git Format | **64-character SHA-256 Git object format** (`Git 2.41+`) |

## Permissions & Privacy Summary

EyeEh Android collects and shares **zero personal user data**. See [`PRIVACY.md`](PRIVACY.md) or [https://eyeeh.ca/privacy/](https://eyeeh.ca/privacy/) for full details.

| Permission | Type | Purpose |
| :--- | :--- | :--- |
| `INTERNET` | Install-time | Fetches public read-only HTTPS JSON/SVG feeds and executes user-initiated HTTPS/DNS/DoH/OIDC/TCP probes. |
| `ACCESS_NETWORK_STATE` | Install-time | Detects online/offline, Wi-Fi/cellular/VPN, and metered status locally to label probes and avoid unnecessary checks. |
| `POST_NOTIFICATIONS` | Optional runtime (Android 13+) | Requested only if you opt in to background service outage alerts in Settings. |

- **No GPS / location permissions.** The optional, dismissible outside-Canada notice uses a zero-permission Cloudflare edge trace (`eyeeh.ca/cdn-cgi/trace`, fallback `1.1.1.1/cdn-cgi/trace`) plus local telephony ISO/locale/timezone signals evaluated purely in memory on-device. Automated Google Play / test-lab environments are automatically exempted, and the notice can be disabled in Settings.
- **On-device deletion:** Clear cached feeds or local probe history in **Settings → Storage**, clear app storage in Android Settings, or uninstall the app.

## Building & Testing Locally

1. **Prerequisites:** JDK 21+ and Android SDK Platform 37 (`platforms;android-37.0`, `build-tools;37.0.0`). On Windows with Android Studio installed, set `$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'` and `$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"`.
2. **Run unit & Robolectric tests:**
   ```bash
   ./gradlew testDebugUnitTest
   ```
3. **Run Android Lint:**
   ```bash
   ./gradlew lintDebug
   ```
4. **Build debug APK:**
   ```bash
   ./gradlew assembleDebug
   ```
5. **Build signed Google Play App Bundle (`.aab`):**
   Set signing credentials via environment variables (`EYEEH_KEYSTORE_PATH`, `EYEEH_STORE_PASSWORD`, `EYEEH_KEY_ALIAS`, `EYEEH_KEY_PASSWORD`) or in untracked `local.properties` (`signing.storeFile`, `signing.storePassword`, `signing.keyAlias`, `signing.keyPassword`), then run:
   ```bash
   ./gradlew bundleRelease
   ```
   Output bundle: `app/build/outputs/bundle/release/app-release.aab` (with R8 `mapping.txt` under `app/build/outputs/mapping/release/`). Never commit keystores or `local.properties`.

## Kotlin, Android & CI Quality Standards

- **Dependency Management & Verification:** Centralize all plugin and library versions in [`gradle/libs.versions.toml`](gradle/libs.versions.toml), keep `dependenciesInfo { includeInApk = false; includeInBundle = true }`, and adopt Gradle dependency checksum verification (`gradle/verification-metadata.xml`).
- **R8 Full Mode & Release Shrinking:** Keep `isMinifyEnabled = true` and `isShrinkResources = true` on release builds with explicit `proguard-rules.pro` rules (`SourceFile`, `LineNumberTable`, and `kotlinx.serialization` serializers) and upload `app/build/outputs/mapping/release/mapping.txt` from CI.
- **Android Lint & Kotlin Static Analysis:** Maintain `lint { checkReleaseBuilds = true; abortOnError = true }` and progress toward `warningsAsErrors = true` (with explicit baseline entries only for vetted third-party noise); adopt **Detekt** (complexity, coroutine, and bug-pattern rules) and **ktlint** (deterministic formatting) in Gradle/CI.
- **Testing & Hygiene:** Run unit and Robolectric suites (`./gradlew testDebugUnitTest`), Android Lint (`./gradlew lintDebug`), and release assembly (`./gradlew assembleRelease bundleRelease`) on every PR, expand Jetpack Compose UI tests, and enforce repository hygiene checks (App Links root path `/`, `network_security_config`, valid bootstrap JSON, zero committed keystores).
- **GitHub Actions Security (`zizmor`):** Pin all workflow actions to full 40-char commit SHAs with `permissions: contents: read` and `persist-credentials: false`, retain CodeQL (`java-kotlin` + `actions`), and audit `.github/workflows/*.yml` with `zizmor`.

## Independence & Non-Affiliation

EyeEh is an independent status and observability project operated by **Enhanced Heuristics** (Andrew Paolucci, Canada). It is **not** affiliated with, endorsed by, sponsored by, or acting on behalf of the Government of Canada, any provincial or territorial government, CIRA, OPC, CAI Québec, IPC Ontario, OIPC Alberta/BC, CCCS, any bank or payment processor (Interac, Moneris), or any monitored vendor, carrier, or ISP. This app does not process financial, banking, or official government transactions.

## Contact & Security

- **Privacy Policy:** [https://eyeeh.ca/privacy/](https://eyeeh.ca/privacy/)
- **Security Advisories:** [GitHub Private Vulnerability Reporting](https://github.com/EnhancedHeuristics/EyeEh-Android/security/advisories/new) or `security@enhancedheuristics.ca` (see [`SECURITY.md`](SECURITY.md))
- **Direct Messaging:** `+1 (437) 332-1211` (Signal / Telegram)

## License

Licensed under the [Apache License, Version 2.0](LICENSE) — Copyright 2026-2027 Andrew D. Paolucci / EnhancedHeuristics.ca. See [`NOTICE`](NOTICE).
