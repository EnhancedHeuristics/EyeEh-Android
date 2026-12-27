# EyeEh Android

> [!WARNING]
> **Status: Pre-Release (v3.0, Active Development).** `EyeEh-Android` is the companion Android application for [EyeEh](https://eyeeh.ca) ([`TitanHold/EyeEh`](https://github.com/TitanHold/EyeEh)), prepared for Google Play release.

**EyeEh Android** (`com.aistudio.eyeeh.krmxqv`) brings independent Canadian business service status monitoring, ISP BGP/DNSSEC telemetry, breach advisories, sector editions, and **on-device diagnostic probes** directly to Android phones and tablets — with **zero user accounts**, **zero tracking cookies**, **zero advertising SDKs**, and **zero GPS/location permissions**.

- **Website:** [https://eyeeh.ca](https://eyeeh.ca)
- **Privacy Policy (Website & App):** [https://eyeeh.ca/privacy/](https://eyeeh.ca/privacy/) · [`PRIVACY.md`](PRIVACY.md)
- **Main Platform Repository:** [TitanHold/EyeEh](https://github.com/TitanHold/EyeEh)
- **Security Policy:** [`SECURITY.md`](SECURITY.md)
- **Play Store Release Guide:** [`docs/play-store-release.md`](docs/play-store-release.md)

## Key Features

- **Live Canadian Service Status:** Tracks the 33 monitored Canadian business services from `https://data.eyeeh.ca/v1/status.json` with 24h/90d history, incidents, vendor advisories, pinned watchlists, and offline Room cache.
- **Canadian Sector Editions & Knowledgebase:** Browse all 10 Canadian industry sector editions, regulated-industry IT playbooks, Canadian business registries, and funding reference datasets.
- **Canadian Network & `.ca` DNSSEC Health:** View ISP & backbone ASN telemetry (RIPEstat, RIPE Atlas, Georgia Tech IODA, PeeringDB), IXPs, and `.ca` DNSSEC status.
- **Physical Infrastructure Atlas:** Explore Canadian data centres, carrier hotels, submarine/long-haul fibre, satellite/ground stations, and provincial/territorial power-grid profiles.
- **Entity Impact & Legal Intelligence Hub:** Browse Canadian entity impact metadata and court/tribunal/CanLII/LEGISinfo metadata-only feeds (zero full-text judgment mirroring).
- **Canadian Breaches & Cyber Advisories:** Search and filter Canadian breach records, ransomware claims, CCCS/OPC/OIPC alerts, and CISA KEV items.
- **Native On-Device Probe Lab:** Execute real **System DNS**, **DoH DNSSEC** (`cloudflare-dns.com` / fallback `dns.google`), **3-sample TCP RTT**, and **HTTPS/TLS/OIDC** probes directly from your device and compare local reachability against EyeEh's backend snapshot.
- **Optional Local Outage Alerts:** Periodic background checks via Android `WorkManager` (15m, 30m, 1h, or 6h intervals) with optional watchlist-only filtering and local Android notifications — no push server or FCM token required.
- **BYOS Custom Endpoint Support:** Point the app to a self-hosted EyeEh-compatible fork base URL in Settings.
- **Deep Link Watchlist Import:** Opens `https://eyeeh.ca/?watch=...` links directly to import pinned service watchlists (with `android:autoVerify="true"`).
- **Bilingual & Accessible UI:** Complete **English (CA)** / **Français (CA)** localization, Material 3 **System / Light / Dark** themes, and UTC/local time display toggle.

## Technical Overview

| Property | Value |
| :--- | :--- |
| Application ID | `com.aistudio.eyeeh.krmxqv` |
| Current Version | `3.0` (`versionCode = 3`) |
| Android SDK | `minSdk = 24`, `targetSdk = 37` |
| Language & UI | Kotlin `2.4.21`, Jetpack Compose (BOM `2026.06.01`), Material 3 |
| Local Storage | Room (`eyeeh_local.db`), Jetpack DataStore (`eyeeh_prefs`) |
| Networking & Background | OkHttp `4.10.0`, WorkManager `2.10.1`, Kotlinx Serialization JSON `1.8.1` |
| Images | Coil Compose `2.7.0` |
| Privacy & Ads SDKs | **None** (Firebase, Play Services Location, Camera, and Credentials dependencies are unused/commented out) |

## Permissions & Privacy Summary

EyeEh Android collects and shares **zero personal user data**. See [`PRIVACY.md`](PRIVACY.md) or [https://eyeeh.ca/privacy/](https://eyeeh.ca/privacy/) for full details.

| Permission | Type | Purpose |
| :--- | :--- | :--- |
| `INTERNET` | Install-time | Fetches public read-only JSON/SVG feeds and executes user-initiated HTTPS/DNS/DoH/OIDC/TCP probes. |
| `ACCESS_NETWORK_STATE` | Install-time | Detects online/offline, Wi-Fi/cellular/VPN, and metered status locally to label probes and avoid unnecessary checks. |
| `POST_NOTIFICATIONS` | Optional runtime (Android 13+) | Requested only if you opt in to background service outage alerts in Settings. |

- **No GPS / location permissions.** The optional, dismissible outside-Canada notice uses a zero-permission Cloudflare edge trace (`eyeeh.ca/cdn-cgi/trace`, fallback `1.1.1.1/cdn-cgi/trace`) plus local telephony ISO/locale/timezone signals evaluated purely in memory on-device. Automated Google Play / test-lab environments are automatically exempted, and the notice can be disabled in Settings.
- **On-device deletion:** Clear cached feeds or local probe history in **Settings → Storage**, clear app storage in Android Settings, or uninstall the app.

## Building & Testing Locally

1. **Prerequisites:** Android Studio (with JDK 11+ / Android SDK API 37).
2. **Environment configuration:** `.env.example` provides a placeholder template for the Secrets Gradle plugin. No API keys are required to build or run the app (the `GEMINI_API_KEY` line is commented out by default).
3. **Build debug APK:**
   ```bash
   ./gradlew assembleDebug
   ```
4. **Run unit tests (including Robolectric):**
   ```bash
   ./gradlew testDebugUnitTest
   ```
5. **Release signing:** Release builds read `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` from the environment (defaulting to `my-upload-key.jks` with alias `upload`). Keep keystores and `.env` files out of version control.

## Independence & Non-Affiliation

EyeEh is an independent status and observability project operated by **TitanHold** (Andrew Paolucci, Canada). It is **not** affiliated with, endorsed by, sponsored by, or acting on behalf of the Government of Canada, any provincial or territorial government, CIRA, OPC, CAI Québec, IPC Ontario, OIPC Alberta/BC, CCCS, any bank or payment processor (Interac, Moneris), or any monitored vendor, carrier, or ISP. This app does not process financial, banking, or official government transactions.

## Contact & Security

- **Privacy Policy:** [https://eyeeh.ca/privacy/](https://eyeeh.ca/privacy/)
- **Security Advisories:** [GitHub Private Vulnerability Reporting](https://github.com/adpaolucci/EyeEh-Android/security/advisories/new) or `security@titanhold.ca` (see [`SECURITY.md`](SECURITY.md))
- **Direct Messaging:** `+1 (437) 332-1211` via Telegram ([`TitanHoldCA`](https://t.me/TitanHoldCA)) or Signal

## License

Licensed under the [Apache License, Version 2.0](LICENSE) — Copyright 2026 Andrew D. Paolucci / TitanHold.ca. See [`NOTICE`](NOTICE).
