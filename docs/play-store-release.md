# Google Play Store Release & Compliance Guide

Reference checklist for submitting **EyeEh** (`com.aistudio.eyeeh.krmxqv`) to Google Play Console. All disclosures below match the current codebase and the canonical bilingual Privacy Policy hosted at [https://eyeeh.ca/privacy/](https://eyeeh.ca/privacy/).

## 1. Privacy Policy URL

- **URL:** `https://eyeeh.ca/privacy/`
- **In-app link:** Already wired in **Settings → Privacy & Independence Disclosures → Privacy Policy → Open on eyeeh.ca**.
- **Cloudflare WAF requirement (action required before submission):** Ensure Cloudflare custom WAF rule `ceh_waf_5` (Canada-only edge restriction on `eyeeh.ca`) **exempts `/privacy/`** (and `/assets/css/eyeeh.css`, `/favicon.svg`) so Google Play's automated crawlers and non-Canadian reviewers receive **HTTP 200** instead of `/region-unavailable/`.
  - Note: `/privacy/` contains **zero `<script>` tags** and zero tracking cookies, making it safe to serve globally.

## 2. Data Safety Form

- **Does your app collect or share any of the required user data types?** **No.**
  - No account creation, no login, no email/name collection.
  - No advertising ID, no ad SDKs, no Firebase Analytics/Crashlytics.
  - No GPS or location permissions (`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` are not declared).
  - Preferences (`eyeeh_prefs`) and offline cache/local probe logs (`eyeeh_local.db`) remain strictly on-device.
- **Data deletion path:** Users can clear offline cache and local probe logs under **Settings → Storage**, clear app storage in Android Settings, or uninstall the app.
- **Encryption in transit:** All EyeEh feeds (`https://data.eyeeh.ca`, `https://eyeeh.ca`, GitHub fallback), Cloudflare edge traces (`https://eyeeh.ca/cdn-cgi/trace`, `https://1.1.1.1/cdn-cgi/trace`), and DoH checks (`https://cloudflare-dns.com`, `https://dns.google`) use HTTPS.
  - Note: User-initiated Probe Lab tests can target user-supplied hostnames and raw TCP sockets (including port 80 if explicitly entered by the user).

## 3. App Content Declarations

- **Ads:** **No**, the app does not contain ads.
- **App Access:** All functionality is available without login or credentials.
- **Government Apps:** **No.** EyeEh is **not** affiliated with, endorsed by, or representing any government entity. Non-affiliation disclosures are shown in Settings, in the Privacy Policy dialog, and at `https://eyeeh.ca/privacy/`.
- **Financial Features:** **No.** The app monitors public availability status for Canadian banks and payment processors (e.g., Interac/Moneris) as informational telemetry only; it does not provide banking, payment, lending, or transaction features.
- **News Apps:** **No** (it aggregates operational status, BGP/DNSSEC telemetry, and public cyber/breach advisories for IT operations).
- **Target Audience:** General adult / business / IT operations audience (**18+** or **13+**; not designed for children).
- **Content Rating:** Standard utility / informational status app (no violence, UGC, gambling, or sensitive themes).

## 4. Permissions Justification

| Permission | Declaration | Justification Text |
| :--- | :--- | :--- |
| `INTERNET` | Normal (install-time) | Fetches public read-only JSON/SVG status feeds from `data.eyeeh.ca` and `eyeeh.ca`, and executes user-initiated HTTPS/DNS/DoH/OIDC/TCP diagnostic probes. |
| `ACCESS_NETWORK_STATE` | Normal (install-time) | Checks active network availability, transport type (Wi-Fi, Cellular, Ethernet, VPN), and metered status locally on-device to annotate probe results and gate background checks. |
| `POST_NOTIFICATIONS` | Runtime (Android 13+, optional) | Requested only when the user opts in to local background service outage alerts in Settings. Notifications are generated locally via WorkManager without remote push servers. |

## 5. Android App Links (`autoVerify="true"`)

`AndroidManifest.xml` declares `android:autoVerify="true"` for `https://eyeeh.ca` (used to import `?watch=...` watchlists).

Before relying on verified App Links in production:

1. Initialize the app in Play Console and enable **Play App Signing**.
2. Copy the **App signing key certificate SHA-256 fingerprint** (and optionally your upload key fingerprint for local testing).
3. Publish `https://eyeeh.ca/.well-known/assetlinks.json` in the `TitanHold/EyeEh` repository (`site/.well-known/assetlinks.json`):
   ```json
   [
     {
       "relation": ["delegate_permission/common.handle_all_urls"],
       "target": {
         "namespace": "android_app",
         "package_name": "com.aistudio.eyeeh.krmxqv",
         "sha256_cert_fingerprints": [
           "AA:BB:CC:..."
         ]
       }
     }
   ]
   ```
4. **Cloudflare WAF exemption:** Exempt `/.well-known/assetlinks.json` from `ceh_waf_5` (Canada-only edge restriction) so Google's Digital Asset Links verifier can fetch it globally with HTTP 200 and `Content-Type: application/json`.

## 6. Pre-Submission Code & Build Checks

- Verify `applicationId` (`com.aistudio.eyeeh.krmxqv`) and `versionCode` / `versionName` match the Play Console release.
- Note that `app/build.gradle.kts` currently sets `isMinifyEnabled = false` for release builds; consider evaluating R8 shrinking/obfuscation when ready for wider production rollout.
- Confirm `.env` contains no unintended secrets (`GEMINI_API_KEY` remains commented out in `.env.example`).
- Test on a physical device outside Canada (or VPN) to confirm the outside-Canada notice is clearly dismissible and never blocks access to any screen during reviewer inspection.

## 7. Suggested Store Listing Copy

### English (en-CA)

- **App Name:** `EyeEh`
- **Short Description (74 chars):** `Canadian service status, ISP BGP/DNSSEC health, and local network probes.`
- **Full Description:**
  > EyeEh is an independent Canadian business service status and infrastructure observability app.
  >
  > Monitor 33 essential Canadian cloud, identity, payment, POS, telecom, and logistics services alongside 10 Canadian industry sector editions, ISP BGP and `.ca` DNSSEC telemetry, Canadian physical digital infrastructure, regulated-industry knowledgebase guides, entity/litigation metadata feeds, and public breach & cyber advisories.
  >
  > Key features:
  > - Live status dashboard with 24h/90d history, incidents, and pinned watchlists
  > - Native on-device Probe Lab (System DNS, DoH DNSSEC, 3-sample TCP RTT, HTTPS/TLS/OIDC) comparing local reachability against EyeEh's backend snapshot
  > - Optional background outage alerts via local Android notifications (15m to 6h intervals)
  > - Custom BYOS endpoint support and shareable watchlist links (`eyeeh.ca/?watch=...`)
  > - Offline Room cache, bilingual English/French (CA) UI, and Material 3 Light/Dark/System themes
  >
  > Privacy-first: Zero user accounts, zero tracking cookies, zero advertising SDKs, and zero GPS/location permissions. Full policy: https://eyeeh.ca/privacy/
  >
  > Non-affiliation: EyeEh is independently operated by TitanHold and is not affiliated with, endorsed by, or representing the Government of Canada, any provincial or territorial government, CIRA, OPC/CAI/OIPC, CCCS, any bank or payment processor, or any listed vendor.

### French (fr-CA)

- **Nom de l'application :** `EyeEh`
- **Brève description (77 chars) :** `État des services canadiens, BGP/DNSSEC des FAI et sondes réseau locales.`
- **Description complète :**
  > EyeEh est une application indépendante de surveillance de l'état des services essentiels et des infrastructures numériques au Canada.
  >
  > Suivez 33 services canadiens (nuage, identité, paiements, PDV, télécoms, logistique), 10 éditions sectorielles, la télémétrie BGP et DNSSEC `.ca`, l'atlas des infrastructures physiques, les guides réglementaires, les métadonnées juridiques et les avis publics de cybersécurité et de fuites de données.
  >
  > Fonctionnalités principales :
  > - Tableau de bord en direct avec historique 24 h / 90 j, incidents et liste de suivi épinglée
  > - Laboratoire de sondes locales (DNS système, DoH DNSSEC, TCP RTT sur 3 échantillons, HTTPS/TLS/OIDC) comparant votre réseau local à l'instantané EyeEh
  > - Alertes locales optionnelles d'interruption (intervalles de 15 min à 6 h, sans serveur push)
  > - Prise en charge de points de terminaison personnalisés (BYOS) et import de listes de suivi (`eyeeh.ca/?watch=...`)
  > - Cache hors ligne local, interface bilingue français/anglais (CA) et thèmes clair/sombre/système Material 3
  >
  > Respect de la vie privée : Aucun compte, aucun témoin de suivi, aucun SDK publicitaire et aucune permission GPS. Politique complète : https://eyeeh.ca/privacy/
  >
  > Non-affiliation : EyeEh est exploité de manière indépendante par TitanHold et n'est affilié ni approuvé par aucun gouvernement, banque, réseau de paiement, organisme de réglementation ou fournisseur répertorié.
