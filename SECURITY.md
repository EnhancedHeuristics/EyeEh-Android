# Security Policy

## Scope

We take the security of **EyeEh Android** and its supporting public endpoints seriously:

- **Android App:** `com.aistudio.eyeeh.krmxqv` (`adpaolucci/EyeEh-Android`) — local probe engine (`LocalProbeEngine`), offline Room cache, DataStore preferences, Canadian region check, WorkManager alerts, and `https://eyeeh.ca/?watch=...` deep link handling
- **Platform & Website (separate repo):** [`TitanHold/EyeEh`](https://github.com/TitanHold/EyeEh) — `https://eyeeh.ca`, `https://data.eyeeh.ca`, and `https://intake.eyeeh.ca`

## Reporting a Vulnerability

- **Primary (Preferred):** [GitHub Private Vulnerability Reporting](https://github.com/adpaolucci/EyeEh-Android/security/advisories/new) (for Android app issues) or [TitanHold/EyeEh Security Advisories](https://github.com/TitanHold/EyeEh/security/advisories/new) (for web, data-plane, or intake issues)
- **Secondary:** `security@titanhold.ca` — please include the app version (`versionName` / `versionCode`), commit hash, Android OS version, impact assessment, minimal reproduction steps, and any suggested fix.
- **Direct Messaging:** `+1 (437) 332-1211` via Telegram ([`TitanHoldCA`](https://t.me/TitanHoldCA)) or Signal.

## Response & Disclosure

- **Initial Acknowledgement Target:** Within **72 hours**.
- **Coordinated Disclosure:** Please allow reasonable time to investigate, remediate, and ship updates before public disclosure.
- **Secrets Hygiene:** Never include real API keys, keystores, personal data, or credentials in issues or pull requests.
