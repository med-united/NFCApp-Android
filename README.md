<div align="center">

# NFCApp-Android

**Read an electronic health card (eGK) with an Android phone and redeem e-prescriptions through CardLink.**

[![Build Project](https://github.com/med-united/NFCApp-Android/actions/workflows/build.yaml/badge.svg)](https://github.com/med-united/NFCApp-Android/actions/workflows/build.yaml)
![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-3DDC84?logo=android&logoColor=white)
![Language](https://img.shields.io/badge/language-Java-ED8B00?logo=openjdk&logoColor=white)
![Transport](https://img.shields.io/badge/transport-WebSocket-0B5FFF)

<img src="doc/screenshots/1_connect.png" width="160" alt="Connect to CardLink">
<img src="doc/screenshots/2_phone.png" width="160" alt="Verify phone number">
<img src="doc/screenshots/3_can.png" width="160" alt="Enter the CAN">
<img src="doc/screenshots/4_scan.png" width="160" alt="Scan the card via NFC">
<img src="doc/screenshots/6_redeem.png" width="160" alt="Select prescriptions">

</div>

## What this is

NFCApp-Android is a native reference app for the CardLink procedure of the German telematics infrastructure (TI). The phone acts as a contactless card reader: a CardLink service sends card commands (APDUs) over a WebSocket, the app forwards them to the eGK via NFC and returns the answers. The pharmacy system behind CardLink can then fetch the patient's open e-prescriptions, and the app displays them for redemption.

The app is meant as a starting point for integrating CardLink into your own Android app. It is not a finished product.

The same flow is available for two other stacks:

| Repository | Stack |
|---|---|
| **NFCApp-Android** (this one) | Java, native Android |
| [NFCApp-iOS](https://github.com/med-united/NFCApp-iOS) | Swift, SwiftUI |
| [NFCAppReactNative](https://github.com/med-united/NFCAppReactNative) | React Native (Expo), iOS and Android |

## How it works

```mermaid
sequenceDiagram
    actor User
    participant App as NFCApp-Android
    participant CL as CardLink service
    participant eGK as Health card (NFC)

    User->>App: choose CardLink endpoint
    App->>CL: open WebSocket
    User->>App: phone number
    App->>CL: requestSMSCode
    CL-->>User: SMS with 6-digit code
    User->>App: SMS code
    App->>CL: confirmSMSCode
    User->>App: CAN (6 digits printed on the card)
    User->>eGK: hold card to the phone
    App->>eGK: establish secure channel (PACE)
    App->>CL: registerEGK
    loop for every card command
        CL->>App: sendAPDU
        App->>eGK: APDU
        eGK-->>App: response
        App->>CL: sendAPDUResponse
    end
    CL->>App: eRezeptTokensFromAVS
    App-->>User: list of prescriptions
```

### Screens

| Step | Screen | What happens |
|---|---|---|
| 1 | <img src="doc/screenshots/1_connect.png" width="140"> | Pick the protocol and the CardLink endpoint. `use-custom-url` lets you type your own URL. |
| 2 | <img src="doc/screenshots/2_phone.png" width="140"> | Enter the mobile number. CardLink sends a 6-digit code by SMS, which is confirmed in a dialog. |
| 2 | <img src="doc/screenshots/3_can.png" width="140"> | Enter the Card Access Number (CAN) from the top right corner of the card. |
| 3 | <img src="doc/screenshots/4_scan.png" width="140"> | Hold the card to the back of the phone. The app opens the secure channel and relays the APDUs. |
| 4 | <img src="doc/screenshots/5_show.png" width="140"> | The card was read. The prescriptions arrive over the WebSocket. |
| 4 | <img src="doc/screenshots/6_redeem.png" width="140"> | Select the prescriptions to redeem. The demo ends with a confirmation dialog; no order is placed. |

Screen recordings of complete runs are in [`videos/`](videos).

## Getting started

### Requirements

- Android Studio, or JDK 17 and the Android SDK (compile SDK 33)
- A physical Android device with NFC, Android 8.0 (API 26) or newer. The emulator cannot read cards.
- An eGK with NFC and its CAN
- A reachable CardLink endpoint

### Build and run

```bash
git clone https://github.com/med-united/NFCApp-Android.git
cd NFCApp-Android

./gradlew test            # unit tests
./gradlew assembleDebug   # APK in app/build/outputs/apk/debug/
./gradlew installDebug    # install on the connected device
```

CI runs the same two tasks through fastlane (`bundle exec fastlane test`, `bundle exec fastlane deploy`), see [`.github/workflows/build.yaml`](.github/workflows/build.yaml).

### Configuration

| What | Where |
|---|---|
| Preset CardLink endpoints shown in the start dialog | [`app/src/main/res/values/brokers.xml`](app/src/main/res/values/brokers.xml) |
| Available protocols (`websocket`, `mqtt`) | [`app/src/main/res/values/protocols.xml`](app/src/main/res/values/protocols.xml) |
| Use mock prescriptions instead of live data | `MOCK_PRESCRIPTIONS` in [`app/build.gradle`](app/build.gradle) |

A WebSocket endpoint has the form `wss://<host>:<port>/websocket/<card terminal id>`. The preset entries point to service·health test systems; replace them with your own endpoint.

## Project layout

```
app/src/main/java/health/medunited/nfcapp_android/
├── MainActivity.java            start screen, endpoint selection
├── activities/                  one activity per step (phone, CAN, card, prescriptions)
│   └── task/FetchPrescriptions  loads and parses the prescriptions
├── artemis/                     WebSocket and MQTT clients, message envelope
├── egk/                         NFC card access, APDU relay, timing
├── codec/                       message encoding
├── prescription/                prescription model and list adapter
└── service/                     background connection service
app/src/main/java/de/gematik/…   SecureMessaging (PACE channel), adapted from gematik
project-repo/                    local Maven repo with the patched gematik NFC card reader provider
doc/error-cases.md               CardLink error codes
```

## Messages

All messages are JSON envelopes with a Base64 payload, exchanged over the WebSocket.

| Message | Direction | Purpose |
|---|---|---|
| `requestSMSCode` | App → CardLink | Ask for an SMS code for a phone number |
| `confirmSMSCode` | App → CardLink | Confirm the code the user received |
| `registerEGK` | App → CardLink | Announce the card and its data |
| `sendAPDU` | CardLink → App | Card command to forward to the eGK |
| `sendAPDUResponse` | App → CardLink | Answer of the card |
| `eRezeptTokensFromAVS` | CardLink → App | Prescription tokens from the pharmacy system |

The message formats, with full examples, are documented in the [protocol reference of NFCApp-iOS](https://github.com/med-united/NFCApp-iOS/blob/main/Documentation/protocol.md). Error codes sent by CardLink are listed in [`doc/error-cases.md`](doc/error-cases.md).

## Third-party components

- [gematik ref-CardReaderProvider-NFC-Android](https://github.com/gematik/ref-CardReaderProvider-NFC-Android), `healthcard.access` and `healthcard.control.common` (Apache License 2.0). `SecureMessaging.java` and the AAR in `project-repo/` are modified versions of the gematik code.
- [Eclipse Paho](https://www.eclipse.org/paho/) MQTT client, Jackson, Xerces, [java-android-websocket-client](https://github.com/gusavila92/java-android-websocket-client)
- `app/libs/asn1-runtime.jar`: ASN.1 runtime from the `io.github.yafred` asn1-tool project

## License

No license has been chosen for this repository yet. Until a license file is added, the code is published for reading and evaluation only.

---

<div align="center">
Built by <a href="https://www.service-health.de">service·health erx GmbH</a>
</div>
