# Contributing to EyeEh-Android

Thank you for contributing to **EyeEh-Android** (`ca.eyeeh.app`). This repository uses **64-character SHA-256 Git object format** (`Git 2.41+`), BOM-free UTF-8 encoding, and Unix LF (`\n`) line endings (except `gradlew.bat`, which enforces CRLF via `.gitattributes`).

## Ground Rules

1. **Zero Trackers / Zero Location Permissions:** Do not add advertising SDKs, Firebase/Play Services analytics, or GPS/location permissions.
2. **HTTPS-Only & Strict Transport:** Keep `network_security_config.xml` `cleartextTrafficPermitted="false"`, keep explicit `ConnectionSpec` TLS 1.2/1.3 and `callTimeout` on `OkHttpClient` builders, and preserve Room DB backup exclusions.
3. **Dependency Hygiene:** Centralize all dependency versions in `gradle/libs.versions.toml` and never commit keystores, `local.properties`, or signing passwords.
4. **Cross-Org & Protected Title Rules:** Never introduce references to unrelated organizations, local user paths, or the legally protected title attributed to Andrew D. Paolucci.
5. **Security Disclosures:** Report vulnerabilities privately via [GitHub Private Vulnerability Reporting](https://github.com/EnhancedHeuristics/EyeEh-Android/security/advisories/new) or `security@enhancedheuristics.ca` (see [SECURITY.md](SECURITY.md)).

## Local Build & Verification

On Windows with Android Studio:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat :app:testDebugUnitTest --offline --no-daemon
```

On Linux / macOS:

```bash
./gradlew :app:testDebugUnitTest lintDebug
```
