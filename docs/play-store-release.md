# Google Play Store Public Release Guide (`ca.eyeeh.app`)

Complete end-to-end checklist for publishing **EyeEh** (`ca.eyeeh.app`) from a **Personal Google Play Developer Account**, migrating cleanly from the earlier internal AI Studio prototype (`com.aistudio.eyeeh.krmxqv`).

---

## 1. Fresh App Registration (`ca.eyeeh.app`) & Upload Keystore

Because Google Play permanently locks an app's `applicationId` once created, transitioning from `com.aistudio.eyeeh.krmxqv` to the clean brand ID **`ca.eyeeh.app`** requires creating a **new app entry** in Google Play Console before opening Closed Testing / Production:

1. In **Google Play Console → All apps → Create app**:
   - **App name:** `EyeEh`
   - **Default language:** `English (Canada) — en-CA` *(add `French (Canada) — fr-CA` localization right after creation)*
   - **App or game:** `App`
   - **Free or paid:** `Free`
2. Generate a dedicated **Upload Keystore** locally (store it in your password manager / encrypted backup — **never** commit `.jks` files to Git):
   ```powershell
   keytool -genkeypair -v `
     -keystore "$env:USERPROFILE\eyeeh-upload-key.jks" `
     -alias upload `
     -keyalg RSA -keysize 4096 -validity 10000 `
     -dname "CN=Enhanced Heuristics EyeEh, O=Enhanced Heuristics, C=CA"
   ```
3. Build the signed release App Bundle (`.aab`):
   ```powershell
   $env:EYEEH_KEYSTORE_PATH  = "$env:USERPROFILE\eyeeh-upload-key.jks"
   $env:EYEEH_STORE_PASSWORD = "<your-store-password>"
   $env:EYEEH_KEY_ALIAS      = "upload"
   $env:EYEEH_KEY_PASSWORD   = "<your-key-password>"
   .\gradlew.bat bundleRelease
   ```
   - Upload artifact: `app/build/outputs/bundle/release/app-release.aab`
   - R8 deobfuscation mapping (upload automatically via Play Console **App Bundle Explorer → Downloads / Mapping** or bundle inclusion): `app/build/outputs/mapping/release/mapping.txt`
   - Native debug symbols: generated automatically by `ndk { debugSymbolLevel = "FULL" }` inside `app/build/outputs/native-debug-symbols/release/native-debug-symbols.zip`.
4. **Play App Signing:** Opt in to **Google Play App Signing** on first `.aab` upload. Google holds the production App Signing Key; your local `eyeeh-upload-key.jks` signs uploads only (and can be reset via Play Support if ever lost).
5. *(Optional cleanup)* Once `ca.eyeeh.app` is live in Closed Testing, unpublish / retire the old internal-only `com.aistudio.eyeeh.krmxqv` test app entry so testers cannot install the stale package ID.

---

## 2. Personal Developer Account Release Track (12 Testers / 14 Days)

Personal Google Play Developer accounts created on or after November 13, 2023 must complete a closed test before **Production** unlocks *(Internal testing does not count toward the 14-day clock)*:

1. **Internal Testing (1–2 days, optional sanity pass):**
   - Upload `app-release.aab` (`versionCode = 2`, `versionName = 1.0.1`).
   - Install on a physical Android phone via the Play Store internal opt-in link.
   - Verify: live `data.eyeeh.ca` load (in Canada), Regional Preview banner (over a non-CA VPN), Probe Lab tests, bilingual EN/FR switching, Privacy Policy link opening in browser (not looping into app), and local outage notification icon (`ic_stat_eyeeh`).
2. **Closed Testing (Mandatory for Personal Accounts):**
   - Promote the verified release to a **Closed testing** track (e.g., `Closed testing - Alpha`).
   - Recruit **at least 15–20 testers** (buffer above Google's **12-tester minimum** in case anyone opts out) via email list or Google Group.
   - Ensure **≥12 testers remain opted in continuously for at least 14 consecutive days** and actually open/use the app and share feedback.
   - Target countries: **Canada** (or **Global** if you want travelling Canadians and diaspora users to install freely — the app safely falls back to its bundled Regional Preview snapshot outside Canada while keeping on-device Probe Lab live).
3. **Apply for Production Access:**
   - Once the 14-day counter completes, click **Apply for production** in Play Console and answer Google's short questionnaire honestly:
     - *How did you recruit testers?* Canadian IT operators, community testers, and colleagues via email/group.
     - *How did testers use the app?* Tested Canadian service status dashboards, Watchlist pinning, bilingual EN/FR UI, BGP/Atlas views, and on-device Probe Lab diagnostics across Wi-Fi and Canadian cellular carriers.
     - *What feedback/changes did you make?* Hardened HTTPS-only validation, R8 release optimization, scoped App Links, French notification channel localization, and offline/regional preview snapshot resilience.
4. **Promote to Production:**
   - Roll out to **Production** (staged rollout 20% → 100% or direct 100%).

---

## 3. Verified Android App Links (`/.well-known/assetlinks.json`)

`AndroidManifest.xml` declares `android:autoVerify="true"` scoped strictly to `https://eyeeh.ca/` (`android:path="/"`), allowing `https://eyeeh.ca/?watch=...` links to open directly in EyeEh while `/privacy/`, `/breaches/report/`, and `/knowledge/*` always open cleanly in the browser.

**Cloudflare WAF status:** `/.well-known/assetlinks.json` is exempted across `ceh_waf_2`–`ceh_waf_5` on `eyeeh.ca` so Google's Digital Asset Links verifier can fetch it globally.

**Live status:** `site/.well-known/assetlinks.json` is published in `EnhancedHeuristics/EyeEh` for `ca.eyeeh.app` with the SHA-256 certificate fingerprint (`02:92:27:69:11:F6:8C:A7:B6:5C:C6:61:81:77:7D:63:CA:B1:D0:3D:63:B8:CD:FE:E9:05:F7:72:CB:6E:2B:DD`).

If you ever rotate the Play App Signing certificate:

1. In Play Console, go to **Test and release → Setup → App signing** and copy the **App signing key certificate → SHA-256 certificate fingerprint** (`AA:BB:CC:...`).
2. Update `site/.well-known/assetlinks.json` in `EnhancedHeuristics/EyeEh`:
   ```json
   [
     {
       "relation": ["delegate_permission/common.handle_all_urls"],
       "target": {
         "namespace": "android_app",
         "package_name": "ca.eyeeh.app",
         "sha256_cert_fingerprints": [
           "02:92:27:69:11:F6:8C:A7:B6:5C:C6:61:81:77:7D:63:CA:B1:D0:3D:63:B8:CD:FE:E9:05:F7:72:CB:6E:2B:DD"
         ]
       }
     }
   ]
   ```
3. Deploy `EnhancedHeuristics/EyeEh` Pages and verify HTTP 200 JSON from outside Canada:
   ```bash
   curl -i https://eyeeh.ca/.well-known/assetlinks.json
   ```
4. Test on a device: `adb shell pm get-app-links ca.eyeeh.app` should show `eyeeh.ca: verified`.

---

## 4. Non-Canadian Reviewers & Pre-Launch Report Resilience

EyeEh's live `data.eyeeh.ca` R2 data plane enforces a Canada-only edge policy (`ceh_waf_5` returns `HTTP 403` outside Canada). Because Google Play reviewers and Pre-Launch Report bots routinely inspect apps from US/EU/APAC networks:

- **`eyeeh.ca/privacy/`** is globally exempted in `ceh_waf_2`–`ceh_waf_5` (HTTP 200, zero scripts).
- **Static Pages datasets** (`sectors.json`, `regions-ca.json`, `atlas.json`, `entities-index.json`, `litigation-feed.json`, `knowledgebase.json`, `kb-*.json`) automatically fall back to `raw.githubusercontent.com/EnhancedHeuristics/EyeEh/main/site/...` globally.
- **Bundled Regional Preview Snapshot (`app/src/main/assets/bootstrap/`):** On first launch outside Canada (HTTP 403) or offline, `EyeEhRepository` hydrates all 33 services, 40+ Canadian ASNs, IXPs, incidents, and breaches from the bundled Canadian snapshot with a transparent **Regional Preview Snapshot** banner — never an empty error screen — while on-device **Probe Lab** tests remain 100% live.
- **Automated Test Exemption:** `CanadianRegionChecker` automatically exempts Firebase Test Lab / Google Play Pre-Launch Report, Android User Test Harness, Monkey crawlers, and emulators from the outside-Canada notice, and manual reviewers can always dismiss it with one tap.
- **App Access reviewer note (paste into Play Console → App access → Special access / Reviewer notes):**
  > No login or account is required. All screens are immediately accessible. EyeEh monitors Canadian services and infrastructure; its live `data.eyeeh.ca` feed is geo-restricted to Canada, so reviewers testing from outside Canada automatically see a labeled bundled Canadian preview snapshot across all tabs while the on-device Probe Lab, DNSSEC checker, and static Canadian datasets remain fully interactive.

---

## 5. Play Console Declarations (Policy & Compliance)

### Privacy Policy URL
- **URL:** `https://eyeeh.ca/privacy/` *(bilingual EN/FR, verified HTTP 200 globally)*
- **In-app link:** **Settings → Privacy & Independence Disclosures → Privacy Policy → Open on eyeeh.ca**.

### Data Safety Form
- **Does your app collect or share any of the required user data types?** **No.**
  - Zero user accounts, zero login, zero name/email collection.
  - Zero advertising ID, zero ad SDKs, zero Firebase Analytics/Crashlytics.
  - Zero GPS/location permissions (`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` are not declared).
  - Preferences (`eyeeh_prefs`) stay on-device; offline cache and local probe logs (`eyeeh_local.db`) stay on-device and are explicitly excluded from Android cloud backups (`backup_rules.xml` and `data_extraction_rules.xml`).
- **Encryption in transit:** Strictly enforced via `network_security_config.xml` (`cleartextTrafficPermitted="false"`).
- **Data deletion path:** **Settings → Storage → Clear Offline Cache / Clear Saved Probe History**, Android App Info → Clear Storage, or uninstall.

### App Content Declarations
- **Ads:** **No** (zero ad SDKs).
- **App Access:** All functionality available without login or credentials.
- **Government Apps:** **No.** EyeEh is an independent open-source project operated by Enhanced Heuristics and is **not** affiliated with, endorsed by, or representing any government entity. Clear non-affiliation disclosures appear in Settings, the Privacy Policy dialog, and `https://eyeeh.ca/privacy/`.
- **Financial Features:** **No.** Monitors public availability status of Canadian financial/POS services (e.g., Interac, Moneris) as informational telemetry only; processes zero payments or banking transactions.
- **News Apps:** **No** (operational status, BGP/DNSSEC telemetry, and public cyber/breach advisories for IT operations).
- **Target Audience:** **18+** (or **13+**; general adult / business / IT operations utility — NOT designed for children).
- **Content Rating (IARC):** Standard utility / informational status app (no violence, UGC, gambling, or sensitive themes).

### Permissions Justification

| Permission | Declaration | Justification Text |
| :--- | :--- | :--- |
| `INTERNET` | Normal (install-time) | Fetches public read-only HTTPS JSON/SVG status feeds from `data.eyeeh.ca` and `eyeeh.ca`, and executes user-initiated HTTPS/DNS/DoH/OIDC/TCP diagnostic probes. |
| `ACCESS_NETWORK_STATE` | Normal (install-time) | Checks active network availability, transport type (Wi-Fi, Cellular, Ethernet, VPN), and metered status locally on-device to annotate probe results and gate background checks. |
| `POST_NOTIFICATIONS` | Runtime (Android 13+, optional) | Requested only when the user opts in to local background service outage alerts in Settings. Notifications are generated locally via WorkManager without remote push servers. |
| `WAKE_LOCK` & `RECEIVE_BOOT_COMPLETED` | Normal (merged by `androidx.work`) | Automatically included by AndroidX WorkManager so optional user-enabled periodic outage checks survive device reboots. Unused `FOREGROUND_SERVICE` is explicitly stripped via `tools:node="remove"`. |

---

## 6. Store Listing Assets & Screenshots Checklist

Pre-generated publication assets ready for Play Console upload under `docs/play-store-assets/`:

- **App Icon (512×512 PNG, 32-bit):** [`docs/play-store-assets/play-store-icon-512x512.png`](play-store-assets/play-store-icon-512x512.png)
- **Feature Graphic (1024×500 PNG):** [`docs/play-store-assets/feature-graphic-1024x500.png`](play-store-assets/feature-graphic-1024x500.png)

**Verified screenshots under `docs/play-store-assets/screenshots/` (8 PNGs covering phone EN/FR):**
- `01-status-dashboard-en.png` — Status Dashboard
- `02-status-services-list-en.png` — Services list & sparkbars
- `03-service-detail-local-probe-en.png` — Service Detail & Local Probe comparison
- `04-sectors-editions-en.png` — Canadian Sector Editions
- `05-network-bgp-atlas-en.png` — Network & BGP Atlas
- `06-breaches-intel-en.png` — Canadian Breaches & Intelligence
- `07-probe-lab-en.png` — On-Device Probe Lab
- `08-status-dashboard-fr.png` — Bilingual French (CA) mode *(for the `fr-CA` store listing)*

---

## 7. Store Listing Copy (Ready to Paste)

### English (Canada — `en-CA`)

- **App Name (5/30 chars):** `EyeEh`
- **Short Description (73/80 chars):** `Canadian service status, ISP BGP/DNSSEC health, and local network probes.`
- **Full Description:**
  > EyeEh is an independent Canadian business service status and infrastructure observability app.
  >
  > Monitor 33 essential Canadian cloud, identity, payment, POS, telecom, and logistics services alongside 10 Canadian industry sector editions, 40+ ISP BGP and `.ca` DNSSEC telemetry feeds, the Canadian physical digital infrastructure atlas, regulated-industry knowledgebase guides, entity/litigation metadata feeds, and public breach & cyber advisories.
  >
  > Key features:
  > - Live status dashboard with 24h/90d history, incidents, and pinned watchlists
  > - Native on-device Probe Lab (System DNS, DoH DNSSEC, 3-sample TCP RTT, HTTPS/TLS/OIDC) comparing local reachability against EyeEh's snapshot
  > - Optional background outage alerts via local Android notifications (15m to 6h intervals, zero push servers)
  > - Custom HTTPS BYOS endpoint support and shareable watchlist links (`eyeeh.ca/?watch=...`)
  > - Offline Room cache, bilingual English/French (CA) UI, and Material 3 Light/Dark/System themes
  >
  > Privacy-first: Zero user accounts, zero tracking cookies, zero advertising SDKs, and zero GPS/location permissions. Full policy: https://eyeeh.ca/privacy/
  >
  > Non-affiliation: EyeEh is independently operated by Enhanced Heuristics and is not affiliated with, endorsed by, or representing the Government of Canada, any provincial or territorial government, CIRA, OPC/CAI/OIPC, CCCS, any bank or payment processor, or any listed vendor.

### French (Canada — `fr-CA`)

- **Nom de l'application (5/30 caractères) :** `EyeEh`
- **Brève description (74/80 caractères) :** `État des services canadiens, BGP/DNSSEC des FAI et sondes réseau locales.`
- **Description complète :**
  > EyeEh est une application indépendante de surveillance de l'état des services essentiels et des infrastructures numériques au Canada.
  >
  > Suivez 33 services canadiens (nuage, identité, paiements, PDV, télécoms, logistique), 10 éditions sectorielles, la télémétrie BGP de plus de 40 FAI et DNSSEC `.ca`, l'atlas des infrastructures physiques, les guides réglementaires, les métadonnées juridiques et les avis publics de cybersécurité et de fuites de données.
  >
  > Fonctionnalités principales :
  > - Tableau de bord en direct avec historique 24 h / 90 j, incidents et liste de suivi épinglée
  > - Laboratoire de sondes locales (DNS système, DoH DNSSEC, TCP RTT sur 3 échantillons, HTTPS/TLS/OIDC) comparant votre réseau local à l'instantané EyeEh
  > - Alertes locales optionnelles d'interruption (intervalles de 15 min à 6 h, sans serveur push)
  > - Prise en charge de points de terminaison HTTPS personnalisés (BYOS) et import de listes de suivi (`eyeeh.ca/?watch=...`)
  > - Cache hors ligne local, interface bilingue français/anglais (CA) et thèmes clair/sombre/système Material 3
  >
  > Respect de la vie privée : Aucun compte, aucun témoin de suivi, aucun SDK publicitaire et aucune permission GPS. Politique complète : https://eyeeh.ca/privacy/
  >
  > Non-affiliation : EyeEh est exploité de manière indépendante par Enhanced Heuristics et n'est affilié ni approuvé par aucun gouvernement, banque, réseau de paiement, organisme de réglementation ou fournisseur répertorié.

---

## 8. Contact Details (Play Store Listing)

- **Developer / Support Email:** `security@enhancedheuristics.ca`
- **Website:** `https://eyeeh.ca`
- **Privacy Policy:** `https://eyeeh.ca/privacy/`
- **Source Repository:** `https://github.com/EnhancedHeuristics/EyeEh-Android`
