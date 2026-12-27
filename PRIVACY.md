# EyeEh Android — Privacy Policy

**Effective Date / Last Updated:** December 27, 2026  
**Canonical Live URL:** [https://eyeeh.ca/privacy/](https://eyeeh.ca/privacy/) *(covers both the EyeEh website and this Android app in English and French)*  
**Application ID:** `com.aistudio.eyeeh.krmxqv`  
**Operator:** TitanHold (Andrew Paolucci, Canada)

## Summary (Google Play Data Safety)

The **EyeEh** Android application collects and shares **zero personal user data**.

| Question | Answer |
| :--- | :--- |
| Does this app collect or share any required user data types? | **No.** |
| User accounts or sign-in required? | **No.** |
| Advertising ID or ad SDKs? | **None.** |
| Third-party analytics or crash reporting SDKs (e.g., Firebase)? | **None.** |
| GPS or Android location permissions? | **None.** |
| Sale or brokerage of user data? | **Never.** |

## Permissions Used

| Permission | Requirement | Purpose |
| :--- | :--- | :--- |
| `INTERNET` | Required at install | Fetches public read-only JSON/SVG status feeds and runs user-initiated HTTPS, DNS/DoH, OIDC, and TCP diagnostic probes. |
| `ACCESS_NETWORK_STATE` | Required at install | Detects connectivity, transport type (Wi-Fi, Cellular, Ethernet, VPN), and metered status locally on-device to label probes and avoid unnecessary background checks. |
| `POST_NOTIFICATIONS` | Optional runtime (Android 13+) | Requested only if the user enables background outage alerts in Settings. Notifications are generated strictly locally on-device without push servers or FCM tokens. |

## On-Device Storage & Android Auto Backup

All user preferences and cached telemetry stay locally on your device:

- **Jetpack DataStore (`eyeeh_prefs`):** Stores selected language (EN/FR), theme mode (System/Light/Dark), UTC/local time display preference, alert toggle and polling interval, Canadian region notice toggle, pinned service IDs, and optional custom BYOS base URL.
- **Room SQLite Database (`eyeeh_local.db`):** Stores cached public JSON responses with ETags for offline viewing and user-initiated local probe history.
- **Android OS Auto Backup:** Standard Android backup (`android:allowBackup="true"`) is governed solely by your Android system backup settings and Google account controls. EyeEh does not receive or access those backups.

## Transparent Network Connections

The app performs only the following outbound HTTPS/DNS/TCP connections:

1. **Public status & static datasets:** Fetches read-only JSON and SVG assets from `https://data.eyeeh.ca` (or a custom BYOS URL configured by the user) and `https://eyeeh.ca/assets/data/...` (with automatic fallback to the public GitHub repository mirror at `https://raw.githubusercontent.com/TitanHold/EyeEh/main/site/assets/data/...`).
2. **Optional zero-permission Canadian Region Check:** Queries Cloudflare's edge trace (`https://eyeeh.ca/cdn-cgi/trace`, fallback `https://1.1.1.1/cdn-cgi/trace`) for coarse country (`loc`) and edge PoP (`colo`), supplemented locally by zero-permission telephony country ISO, locale, and timezone signals. Evaluated purely in memory on-device, never transmitted back to EyeEh servers, toggleable off in Settings, and automatically exempted in Google Play Pre-Launch Report and automated test environments.
3. **User-initiated Local Probes (Probe Lab):** Connects directly from your device to the selected service or custom target host using System DNS, DNS-over-HTTPS (`https://cloudflare-dns.com/dns-query`, fallback `https://dns.google/resolve`), TCP sockets, and HTTPS/TLS/OIDC requests. Results remain on-device unless you explicitly copy or share a formatted report using Android's clipboard or share sheet.
4. **Optional Background Outage Alerts:** Android `WorkManager` fetches public `/v1/status.json` locally on your chosen schedule (15 minutes to 6 hours) and posts local notifications on status transitions. No Firebase Cloud Messaging (FCM) token or remote push server is used.
5. **Deep Links (App Links):** Links matching `https://eyeeh.ca/?watch=...` are parsed locally on-device solely to import pinned service watchlists.

## Data Deletion & Your Rights

EyeEh follows Canadian privacy minimization principles consistent with PIPEDA, Québec Law 25, and applicable provincial privacy laws.

- **In-app deletion:** Open **Settings → Storage** and tap **Clear offline cache** or **Clear probe logs**.
- **Full reset:** Clear app data via Android **App info → Storage & cache → Clear storage**, or uninstall the app.
- **Website & breach intake:** See the full bilingual policy at [https://eyeeh.ca/privacy/](https://eyeeh.ca/privacy/) for website (`eyeeh.ca`), data plane (`data.eyeeh.ca`), and voluntary breach tip intake (`intake.eyeeh.ca`) practices and deletion requests.

## Non-Affiliation

EyeEh is an independent status and observability project operated by **TitanHold** (Andrew Paolucci, Canada). It is not affiliated with, endorsed by, or representing the Government of Canada, any provincial or territorial government, CIRA, OPC, CAI Québec, IPC Ontario, OIPC Alberta/BC, CCCS, any bank or payment processor (Interac, Moneris), or any listed vendor. This app does not process financial, banking, or official government transactions.

## Children's Privacy

EyeEh is intended for general business, IT operations, and cybersecurity awareness audiences and is not directed to children under 13 (or the applicable age of consent). We do not knowingly collect personal information from children.

## Contact

- **Email:** `security@titanhold.ca`
- **Direct Messaging:** `+1 (437) 332-1211` via Telegram ([`TitanHoldCA`](https://t.me/TitanHoldCA)) or Signal
- **Full Bilingual Policy:** [https://eyeeh.ca/privacy/](https://eyeeh.ca/privacy/)
- **Security Policy:** [`SECURITY.md`](SECURITY.md)
