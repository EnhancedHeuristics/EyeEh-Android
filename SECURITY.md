# Security Policy

## Scope

We take the security of **EyeEh Android** and its supporting public endpoints seriously:

- **Android App:** `ca.eyeeh.app` ([`EnhancedHeuristics/EyeEh-Android`](https://github.com/EnhancedHeuristics/EyeEh-Android)) — local probe engine (`LocalProbeEngine`), HTTPS-only `SafeUriOpener`, `network_security_config.xml`, bounded response readers, offline Room cache, DataStore preferences, Canadian region check, WorkManager alerts, and root-scoped `https://eyeeh.ca/?watch=...` deep link handling
- **Platform & Website (separate repo):** [`EnhancedHeuristics/EyeEh`](https://github.com/EnhancedHeuristics/EyeEh) — `https://eyeeh.ca`, `https://data.eyeeh.ca`, and `https://intake.eyeeh.ca`

## Security Hardening Controls

- **HTTPS-only transport:** `network_security_config.xml` sets `cleartextTrafficPermitted="false"` across all HTTP clients and trusts only system certificate authorities.
- **Strict URI validation:** Outbound links parsed from remote JSON feeds are validated to `https://` with non-empty hostnames via `SafeUriOpener` before invoking `ACTION_VIEW` intents (blocking `intent:`, `javascript:`, `file:`, `content:`, and `tel:` injection).
- **Bounded response reads:** All API, DoH, probe, and edge-trace HTTP responses enforce hard byte caps in streaming readers to prevent memory exhaustion.
- **Privacy-minimized backups:** Local Room cache and probe history (`eyeeh_local.db`) are excluded from Android cloud backup and device transfer (`backup_rules.xml` and `data_extraction_rules.xml`).
- **R8 release optimization & reproducible APK metadata:** Release builds enable R8 code shrinking, resource shrinking, full native debug symbols for Play Console crash analysis, and omit Google Play's encrypted dependency block from standalone APKs (`includeInApk = false`).

## Reporting a Vulnerability

- **Primary (Preferred):** [GitHub Private Vulnerability Reporting](https://github.com/EnhancedHeuristics/EyeEh-Android/security/advisories/new) (for Android app issues) or [EnhancedHeuristics/EyeEh Security Advisories](https://github.com/EnhancedHeuristics/EyeEh/security/advisories/new) (for web, data-plane, or intake issues)
- **Secondary:** `security@enhancedheuristics.ca` — please include the app version (`versionName` / `versionCode`), commit hash, Android OS version, impact assessment, minimal reproduction steps, and any suggested fix.
- **Direct Messaging:** `+1 (437) 332-1211` via Telegram ([`TitanHoldCA`](https://t.me/TitanHoldCA)) or Signal.

## Response & Disclosure

- **Initial Acknowledgement Target:** Within **72 hours**.
- **Coordinated Disclosure:** Please allow reasonable time to investigate, remediate, and ship updates before public disclosure.
- **Secrets Hygiene:** Never include keystores (`.jks`, `.keystore`, `.p12`), signing passwords, personal data, or credentials in issues or pull requests.
