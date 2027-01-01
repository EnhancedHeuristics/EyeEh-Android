# Multi-Frontier Public-Readiness & Security Audit — `EyeEh-Android`

| Field | Value |
| --- | --- |
| **Repository** | `EnhancedHeuristics/EyeEh-Android` (`ca.eyeeh.app`) |
| **Visibility & License** | Public · Apache License 2.0 |
| **Audit Date** | `2027-01-01` |
| **Baseline SHA-256 OID** | `1cc5ccc422af35eac176a5f9281ac0e8961c216d9933651984f33b5a187b5746` |
| **Participating Models** | `stream-carbon` (Security/CI/Segregation), `stream-neon` (Architecture/Tests/Contracts), `stream-hydrogen` (Public Visibility/Docs/Wikis), `stream-helium` (Hygiene/Legal/Attribution/Release-Readiness) |
| **Scope** | Repository + companion wiki `wikis/EyeEh-Android.wiki` |

---

## 1. Per-Model Findings & Remediation Status

### 1.1 `stream-carbon` — Security, Hardening, Org Segregation & CI/Workflows

| ID | Severity | Location | Finding | Status |
| --- | :---: | --- | --- | --- |
| `CARBON-AND-01` | P1 | `NOTICE:4`, `docs/play-store-release.md:204`, `PRIVACY.md:66`, `README.md:94`, `SECURITY.md:22`, `app/src/main/assets/bootstrap/*.json`, `wikis/EyeEh-Android.wiki` | Public `<legacy-org>` attribution, `<legacy-handle>` Telegram links, `sourceapp=eyeeh-<legacy-org>` in offline bootstrap snapshots, and `O=<legacy-org>` DN in wiki runbook. | **FIXED** — Updated `NOTICE:4` and French Play Store copy to `Enhanced Heuristics`, replaced `<legacy-handle>` with `+1 (437) 332-1211 (Signal / Telegram)`, updated bootstrap JSONs to `eyeeh-enhancedheuristics`, and scrubbed `wikis/EyeEh-Android.wiki` (`O=Enhanced Heuristics`, `enhancedheuristics.ca`). |
| `CARBON-AND-02` | P2 | `gradle/wrapper/gradle-wrapper.properties` | Missing `distributionSha256Sum` for `gradle-9.9.4-bin.zip`. | **DEFERRED** — Cached `gradle-9.9.4-bin.zip` was already extracted and removed from `$USERPROFILE\.gradle\wrapper\dists` (only `.lck`/`.ok` remain); in offline Phase 2 we never fabricate checksums. Fetch official `.sha256` from `services.gradle.org` when online. |
| `CARBON-AND-03` | P3 | `EyeEhApiClient.kt:29-35`, `LocalProbeEngine.kt:51-56`, `CanadianRegionChecker.kt:51`, `data_extraction_rules.xml` | `OkHttpClient` builders lacked aggregate `.callTimeout(30s)` and explicit TLS 1.2/1.3 `ConnectionSpec`; DataStore backup exclusion optional. | **FIXED** — Added `.callTimeout(30, TimeUnit.SECONDS)` and `ConnectionSpec.MODERN_TLS` (`TLS_1_3`, `TLS_1_2`) to all three `OkHttpClient.Builder()` sites. **DEFERRED:** Optional DataStore cloud-backup exclusion review. |

### 1.2 `stream-neon` — Architecture, Tests, Validators & Cross-Repo Contracts

| ID | Severity | Location | Finding | Status |
| --- | :---: | --- | --- | --- |
| `NEON-P1-05` | P1 | `gradle/verification-metadata.xml`, `gradle/wrapper/gradle-wrapper.properties` | Missing Gradle dependency checksum metadata and wrapper checksum pin. | **FIXED (partial)** — Generated `gradle/verification-metadata.xml` offline via `.\gradlew.bat :app:testDebugUnitTest --write-verification-metadata sha256 --offline --no-daemon` (3,656 lines, LF-normalized) and re-verified build/tests pass with verification enabled. Wrapper `distributionSha256Sum` **DEFERRED** (cached ZIP absent offline). |
| `NEON-P2-09` | P2 | `NOTICE:4`, `docs/play-store-release.md:204`, `bootstrap/*.json`, `PRIVACY.md:66`, `README.md:94`, `SECURITY.md:22` | Legacy `<legacy-org>` attribution, `eyeeh-<legacy-org>`, and `<legacy-handle>`. | **FIXED** — All updated to `Enhanced Heuristics`, `eyeeh-enhancedheuristics`, and `+1 (437) 332-1211 (Signal / Telegram)`. |
| `NEON-P3-11` | P3 | `app/build.gradle.kts:106`, `AdvisoriesAndSettingsScreens.kt`, `README.md` | `warningsAsErrors = false`, 1,417-LOC Compose file, and unset Windows CLI `JAVA_HOME`/`ANDROID_HOME` docs. | **FIXED (docs)** — Documented Windows Android Studio JBR `JAVA_HOME` and `ANDROID_HOME` in `README.md` and `CONTRIBUTING.md`. **DEFERRED:** File split and lint `warningsAsErrors`. |

### 1.3 `stream-hydrogen` — Public Visibility, Docs, Onboarding, Branding & Wiki

| ID | Severity | Location | Finding | Status |
| --- | :---: | --- | --- | --- |
| `HYD-P0-01` | P0 | `NOTICE:4`, `docs/play-store-release.md:204` | Legal `NOTICE` and Play Store French description named `<legacy-org>`. | **FIXED** — Updated both to `Enhanced Heuristics`. |
| `HYD-P1-01` | P1 | Repo root | Missing `CONTRIBUTING.md`. | **FIXED** — Added `CONTRIBUTING.md` covering zero-tracker policy, HTTPS/TLS rules, `libs.versions.toml`, and Windows/Linux test commands. |
| `HYD-P2-01` | P2 | `README.md:94`, `SECURITY.md:22`, `PRIVACY.md:66`, `output/play-store-release-v1.0.0/RELEASE-SUMMARY.txt:22` | `<legacy-handle>` Telegram branding in docs; local path in gitignored `output/`. | **FIXED (tracked)** — Scrubbed `<legacy-handle>` from all tracked docs. `output/` is verified **gitignored** (0 tracked files in Git). |
| `HYD-P2-02` | P2 | `README.md:4`, `PRIVACY.md:4` | Internal migration parenthetical referencing `adpaolucci/EyeEh-Android`; upstream privacy page previously showed `<legacy-org>`. | **FIXED** — Removed internal migration parenthetical; upstream `EyeEh/site/privacy/index.html` fixed in lockstep. |
| `HYD-WIKI-01` | P0/P1 | `wikis/EyeEh-Android.wiki/*.md` | `_Footer.md` linked `https://<legacy-domain>`; runbook used `O=<legacy-org>`; `Home.md` and security doc referenced `<legacy-handle>`. | **FIXED** — Updated all 4 wiki pages (`_Footer.md`, `Home.md`, `Play-Store-Release-and-Signing-Runbook.md`, `Security-Network-Config-and-Privacy.md`). |

### 1.4 `stream-helium` — File Hygiene, Legal, Attribution & Release-Readiness

| ID | Severity | Location | Finding | Status |
| --- | :---: | --- | --- | --- |
| `HEL-HYG` | — | Repo root, `gradlew.bat`, `.gitattributes:3` | `sha256` 64-char OID, `core.autocrlf=false`, 0 BOM/lCR/noNL/badUTF8/stray. `gradlew.bat` CRLF is **intentional** per `.gitattributes:3` (`eol=crlf`). | **VERIFIED CLEAN** |
| `HEL-P1-01` | P1 | `NOTICE:4`, `docs/play-store-release.md:204` | Legacy `<legacy-org>` attribution in legal notice and French Play Store copy. | **FIXED** |
| `HEL-P1-02` | P1 | `app/src/main/assets/bootstrap/{catalog,network-ca,status}.json` | Embedded `sourceapp=eyeeh-<legacy-org>`. | **FIXED** — Updated to `sourceapp=eyeeh-enhancedheuristics`. |
| `HEL-P2-01` | P2 | `LICENSE:189`, `NOTICE:2`, `README.md:98`, `PRIVACY.md:3` | Stale `2026` copyright year and `December 29, 2026` privacy policy date. | **FIXED** — Updated copyright to `2026-2027` and `PRIVACY.md:3` to `January 1, 2027`. |
| `HEL-P2-02` | P2 | `PRIVACY.md:66`, `README.md:94`, `SECURITY.md:22` | `<legacy-handle>` Telegram handle. | **FIXED** — Replaced with `+1 (437) 332-1211 (Signal / Telegram)`. |

---

## 2. Post-Edit Verification Outputs

| Command | Exit | Summary |
| --- | ---: | --- |
| `.\gradlew.bat :app:testDebugUnitTest --rerun --offline --no-daemon` | `0` | `BUILD SUCCESSFUL in 25s` (`20/20` tests PASS: `CanadianRegionCheckerTest` 4, `DnssecPostureUnitTest` 4, `ExampleRobolectricTest` 1, `EyeEhJsonParserTest` 4, `SecurityAndFallbackUnitTest` 7) |
| `.\gradlew.bat :app:testDebugUnitTest --write-verification-metadata sha256 --offline --no-daemon` | `0` | `gradle/verification-metadata.xml` written (`3,656` lines, normalized to LF) |
| `.\gradlew.bat :app:testDebugUnitTest --offline --no-daemon` (with metadata active) | `0` | `BUILD SUCCESSFUL` (checksum verification passed offline) |
| `connectedAndroidTest` | N/A | **NOT RUN** (no emulator/device attached) |

---

## 3. Public-Visibility Readiness Rubric

| Criterion | Status | Evidence |
| --- | :---: | --- |
| Git SHA-256 (64-char) & encoding hygiene | PASS | `core.autocrlf=false`, LF-clean (`gradlew.bat` CRLF intentional) |
| Complete segregation from `<legacy-org>` (tracked) | PASS | `0` tracked `<legacy-org>`/`<legacy-handle>`/`eyeeh-<legacy-org>` hits |
| Protected title compliance (Andrew D. Paolucci) | PASS | `0` violations |
| Governance files (`README`, `LICENSE`, `NOTICE`, `PRIVACY`, `SECURITY`, `CONTRIBUTING`) | PASS | All present at repo root (`2026-2027` Apache-2.0) |
| TLS 1.2/1.3 & aggregate timeouts on all HTTP clients | PASS | All 3 `OkHttpClient.Builder()` sites hardened |
| Gradle dependency verification | PASS* | `gradle/verification-metadata.xml` committed; wrapper `distributionSha256Sum` deferred for online fetch |
| Companion wiki parity (`wikis/EyeEh-Android.wiki`) | PASS | `0` `<legacy-org>` hits |
