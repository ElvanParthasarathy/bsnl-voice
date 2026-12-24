<p align="center">
  <img src="./icon.png" alt="BSNL Voice icon" width="112" height="112" />
</p>

<h1 align="center">BSNL Voice (BSNL குரல்) — Android BSNL FTTH SIP Dialer Client</h1>

<p align="center">
  <strong>Use your BSNL FTTH VoIP landline directly inside your phone's native Android dialer.</strong><br/>
  Free SIP client for Android · No sign-in · Local-only storage · Powered by <code>iraps-sip v1.0.0</code>
</p>

<p align="center">
  <a href="https://github.com/ElvanParthasarathy/bsnl-voice/releases/download/v1.1.5/BSNLVoice-public-v1.1.5.apk">
    <img src="https://img.shields.io/badge/Download-v1.1.5%20APK%20(No%20Sign--In)-0EBB4D?style=for-the-badge&logo=android&logoColor=white" alt="Download BSNL Voice v1.1.5 APK" />
  </a>
  <a href="https://elvanparthasarathy.vercel.app/products/bsnl-voice">
    <img src="https://img.shields.io/badge/Website-BSNL%20Voice%20Page-111111?style=for-the-badge" alt="BSNL Voice Website" />
  </a>
  <a href="https://github.com/ElvanParthasarathy/bsnl-voice/releases/latest">
    <img src="https://img.shields.io/badge/Release-v1.1.5%20Stable-0072DE?style=for-the-badge" alt="Latest Release" />
  </a>
  <a href="https://github.com/ElvanParthasarathy/iraps-sip">
    <img src="https://img.shields.io/badge/Engine-iraps--sip%20v1.0.0-222222?style=for-the-badge" alt="iraps-sip Engine" />
  </a>
  <a href="./LICENSE">
    <img src="https://img.shields.io/badge/License-Apache--2.0-orange?style=for-the-badge" alt="Apache 2.0 License" />
  </a>
</p>

---

## Download (No Sign-In Version)

Download the latest public APK directly:

- **[BSNLVoice-public-v1.1.5.apk](https://github.com/ElvanParthasarathy/bsnl-voice/releases/download/v1.1.5/BSNLVoice-public-v1.1.5.apk)** — Android 8.0+ (`minSdk 26`, `targetSdk 36`)
- **Zero sign-in required.** All SIP credentials and call recordings stay locally on your device, encrypted with Android Keystore (`AES-256-GCM`).
- Built-in **Stable** GitHub update checker keeps you up to date via **About → About app → Software Update**.

---

## Screenshots

<table>
  <tr>
    <td align="center"><img src="./screenshots/03-home.png" width="210" alt="Home screen" /><br/><sub><b>Home</b></sub></td>
    <td align="center"><img src="./screenshots/04-home-settings.png" width="210" alt="SIP Account & Preferences" /><br/><sub><b>SIP Account & Preferences</b></sub></td>
    <td align="center"><img src="./screenshots/05-call-recording.png" width="210" alt="Call recording" /><br/><sub><b>Call recording</b></sub></td>
    <td align="center"><img src="./screenshots/06-display.png" width="210" alt="Display modes" /><br/><sub><b>Display</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="./screenshots/01-welcome.png" width="210" alt="Welcome" /><br/><sub><b>Welcome</b></sub></td>
    <td align="center"><img src="./screenshots/02-language.png" width="210" alt="Language picker" /><br/><sub><b>Language (Tamil / English)</b></sub></td>
    <td align="center"><img src="./screenshots/07-about-app.png" width="210" alt="About app & updater" /><br/><sub><b>About & Updates</b></sub></td>
    <td align="center"><br/><sub><b>Built with IraPs Ondru UI</b></sub></td>
  </tr>
</table>

---

## Key Features

- **Native Android Dialer Integration** — Registers as a system Telecom `PhoneAccount` (`BSNL Voice`), so incoming and outgoing landline calls ring and dial right inside your phone's default Phone app.
- **Tuned for BSNL FTTH (`iraps-sip v1.0.0`)** — Pure Kotlin SIP/RTP engine with G.711 (PCMU/PCMA), adaptive jitter buffer, G.711 Packet Loss Concealment (PLC), hardware/software noise suppression, RFC 4733 DTMF, RTCP-RR keepalives, and a gentle VoLTE-style receive loudness leveler.
- **Dual-Side Call Recording** — Optional local recording saved to `Internal storage/Recordings/Call/` in **Stereo WAV** (Left = You, Right = Other party) or Mono/M4A, with a Samsung-style 30-day auto-delete option and built-in list/delete controls.
- **Reliability Tools** — Foreground Wi-Fi registration keepalive, Quick Settings tile toggle, drop-alert notifications, built-in **Test line** diagnostics, and battery-optimization guidance.
- **Encrypted & Offline-Local** — Credentials are encrypted with Android Keystore (`AES-256-GCM`). No analytics, no ads, and no account sign-in.
- **Encrypted Backup / Restore** — Move your SIP settings between phones using a local backup file.
- **Bilingual Tamil & English (`BSNL குரல்` / `BSNL Voice`)** — Follows device language or lets you choose Tamil / English directly, with Light, Dark, and System Auto themes.

---

## BSNL FTTH Setup Guide (Beginner-Friendly)

BSNL FTTH landlines run on a **private Voice VLAN** (usually reachable at an internal IP like `10.x.x.x:5060` — **not** over the public internet or mobile data). To make calls from your Android phone on Wi-Fi, your Wi-Fi network needs a path to the Voice VLAN inside your BSNL FTTH router (ONT).

### Step 1 — Gather Your SIP Credentials from Your ONT

Log in to your BSNL FTTH router's admin page (usually `http://192.168.1.1`) and open **Network / WAN → Voice / VoIP** (exact label varies by router brand such as Syrotech, Netlink, Digisol, GX, or Optilink):

| App Field | Where to Find It in ONT | Example Format |
| --- | --- | --- |
| **SIP server & port** | Outbound Proxy / SIP Registrar Server + Port | `10.x.x.x` (port `5060`) |
| **Username** | VoIP Auth User ID / SIP Username | `+91<STD><Landline>` or `<STD><Landline>` (copy exact string) |
| **Password** | VoIP Password (sometimes hidden — use router backup XML or ISP portal if needed) | *(your SIP password)* |

> **Tip:** Copy the exact username format shown in your router's VoIP profile. Some circles expect `+91`, others expect `0` + STD code + number.

---

### Step 2 — Making Normal LAN / Wi-Fi Reach the BSNL Voice Server

By default, most BSNL FTTH routers bind the **Internet WAN** to LAN/Wi-Fi and keep the **Voice WAN** only for the physical RJ11 telephone port (`FXS`). Because of that, a phone connected to normal Wi-Fi cannot reach `10.x.x.x:5060` until you bridge or route Voice to your home network.

Choose the method your router supports:

#### Method A — Voice + Internet on the Same Router (Recommended)
1. In your ONT admin page, open **Network → WAN** and select the **Voice** profile (often named `VOICE` or `VOIP`, tagged with a Voice VLAN ID assigned by your BSNL exchange).
2. Keep the Voice WAN mode as **IPoE / DHCP** (do **not** delete your existing Internet PPPoE profile).
3. Check the **LAN / SSID Port Binding** checkboxes:
   - Leave your **Internet** profile bound to your LAN ports and Wi-Fi SSIDs so internet continues normally.
   - If your router allows **Static Routing** (no double-DHCP), add a route pointing the SIP subnet (e.g., `10.0.0.0/8`) via your **Voice WAN** interface instead of binding Voice directly as a second DHCP server.
   - *(Avoid having two DHCP servers active on the same LAN — that can disconnect internet on phones.)*
4. Enable **SIP ALG = OFF** if your router has a SIP ALG toggle (SIP ALG frequently causes one-way audio or silent calls).
5. Save & reboot the ONT.

#### Method B — Dedicated Voice LAN Port (When Bridging a Separate Router)
If your ISP router only lets you bind the **Voice VLAN** to a specific **LAN port** (e.g., `LAN2` or `LAN4`) in **Bridge** mode:
1. Bind the **Voice** profile to that free LAN port (do not bind it to the same port carrying Internet unless your secondary router supports VLAN tagging).
2. Connect that port to a secondary router / OpenWrt / dual-WAN router that merges Internet (`WAN1`) + Voice (`WAN2`) and adds a single static route for the SIP server subnet (`10.x.x.x`) out through `WAN2`.
3. Connect all phones to that router's Wi-Fi.

> **Verify connectivity quickly:** Connect your phone to Wi-Fi, enter your SIP details in **BSNL Voice**, turn the toggle **On**, and tap **Test line**. When routing is correct, registration turns **200 OK**.

---

### Step 3 — Multiple LAN Ports, Multiple Routers & Access Points (APs)

If your home has **more than one router** (for example, the main BSNL ONT in one room plus extra Wi-Fi routers in bedrooms/floors), **router mode creates Double NAT**, which breaks incoming SIP rings and causes one-way audio when roaming between rooms.

Follow this simple setup so **BSNL Voice works seamlessly from every room and every LAN port**:

```
Fiber Line
   │
   ▼
[Main BSNL FTTH ONT / Primary Router]  (DHCP: ON  |  Internet + Voice Route)
   │  ├── LAN Port 1 ──► [Extra Router A]  (AP Mode / DHCP: OFF, plug into LAN port)
   │  ├── LAN Port 2 ──► [Extra Router B]  (AP Mode / DHCP: OFF, plug into LAN port)
   │  └── Built-in Wi-Fi (same SSID or matching WPA2 password)
```

**Easy 4-Step Setup for Each Extra Router:**
1. Log into the **extra router** before connecting it to the main router.
2. Give it a free **LAN IP** in the main router's range (example: if main router is `192.168.1.1`, set extra router A to `192.168.1.2`, extra router B to `192.168.1.3`).
3. Turn **DHCP Server → OFF** (or select **Access Point / AP Mode** if your router has that switch).
4. Run an Ethernet cable from a **LAN port on the main router** to a **LAN port on the extra router** *(do **not** use the blue WAN port unless the router is explicitly switched to AP Mode)*.

**Why this works so well:**
- Every LAN port and every Wi-Fi AP stays on **one single home subnet** (`192.168.1.x`).
- Every room shares the **exact same Voice route** to BSNL's SIP server.
- Zero double-NAT, zero port-forwarding hacks, and reliable two-way RTP audio across every floor.

---

### Step 4 — Enable BSNL Voice on Your Phone

1. Install **[BSNLVoice-public-v1.1.5.apk](https://github.com/ElvanParthasarathy/bsnl-voice/releases/download/v1.1.5/BSNLVoice-public-v1.1.5.apk)**.
2. Choose your language (**Device language**, **Tamil**, or **English**) and tap **Get Started**.
3. Open **SIP Account** and enter **SIP server & port**, **Username**, and **Password**.
4. Tap **Status & Calling → Calling account** and enable **BSNL Voice** inside Android's Calling accounts screen.
5. Turn the top toggle **On** and check **Registration** (should show **200 OK**).
6. Open **Calling Features → Reliability** and disable battery restrictions so incoming calls always ring promptly.

---

## Troubleshooting & FAQ

| Symptom | Likely Cause | Fix |
| --- | --- | --- |
| **`408 Request Timeout` / unreachable** | Wi-Fi cannot reach BSNL's private Voice VLAN (`10.x.x.x:5060`) | Re-check **Step 2** (Voice WAN route / bridge) and make sure you are connected to your home FTTH Wi-Fi (not mobile data). |
| **`403 Forbidden` / `401 Unauthorized`** | Wrong SIP username format or password | Copy the exact Auth User ID from your ONT (try with/without `+91` or leading `0` as configured in the router). |
| **Call connects, no voice / one-way audio** | Router **SIP ALG** interfering or **Double NAT** from a second router | Turn **SIP ALG = OFF** on the ONT and switch extra routers to **AP Mode** (DHCP OFF, LAN-to-LAN) as shown in **Step 3**. |
| **Incoming calls don't ring in background** | Battery optimization killed the service | Open **Calling Features → Reliability** and allow unrestricted background activity. |
| **Second phone disconnects the first** | BSNL SIP allows **1 active registration per line** | Toggle **Off** on the first phone before turning **On** on the other phone. |
| **Works like Zoiper / Linphone / MicroSIP?** | Yes — but **native to Android's Phone app** | Uses Android Telecom `PhoneAccount`, so calls appear in your regular dialer, Call Log, Bluetooth car/headset controls, and caller ID UI. |

---

## Important Notes

- **One active phone at a time:** BSNL's SIP server normally allows only **1 active registration per landline**. Toggle **Off** on one phone before switching to another. (Your regular physical RJ11 phone plugged into the ONT may continue ringing depending on your exchange configuration.)
- **Works on Wi-Fi only:** BSNL's Voice VLAN is private (`10.x.x.x`), so calls work when connected to your home FTTH Wi-Fi (not cellular data).
- **Compatibility:** Tested on BSNL FTTH SIP lines. Works across BSNL circles whenever your phone can reach your circle's SIP server IP over your home LAN/Wi-Fi.
- **No Warranty:** Independent open utility by **IraPs**, not officially affiliated with or endorsed by BSNL.

---

## Building from Source

```bash
# Public GitHub Releases APK (with Stable update checker)
./gradlew.bat :app:assemblePublicRelease

# Google Play APK (uses Play In-App Updates, no sideload updater)
./gradlew.bat :app:assemblePublicPlayRelease
```

### Dependencies
- **[iraps-sip](https://github.com/ElvanParthasarathy/iraps-sip)** — bundled as `app/libs/iraparthasarathy-sip-1.0.0.aar`
- **ElvanNavilUI (Ondru UI)** — resolved from `mavenLocal()` (`com.elvan:elvanNavil:0.2.0`)

---

## License

Copyright 2026 Elvan Parthasarathy (IraPs).

Licensed under the **[Apache License, Version 2.0](./LICENSE)**.

---

## Links

- **Official App Page & Screenshots:** https://elvanparthasarathy.vercel.app/products/bsnl-voice
- **Public Releases & APK Downloads:** https://github.com/ElvanParthasarathy/bsnl-voice/releases
- **Open-Source Android SIP Engine (`iraps-sip`):** https://github.com/ElvanParthasarathy/iraps-sip
- **Developer Portfolio:** https://elvanparthasarathy.vercel.app
