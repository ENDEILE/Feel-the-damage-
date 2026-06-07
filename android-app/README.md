# Feel The Damage — Android Phone App

Companion app for the [Feel The Damage](../README.md) Fabric mod. Receives damage events over LAN and sends them to the Wear OS watch over Bluetooth (Data Layer).

## Architecture

```
Minecraft (PC) --HTTP--> phone app --Data Layer--> watch app --Vibrator--> watch
```

No notification mirroring — the watch vibrates directly with minimal delay.

## Modules

| Module | Device | Role |
|--------|--------|------|
| `app` | Phone | HTTP server, forwards damage to watch |
| `wear` | Wear OS watch | Receives message, vibrates locally |
| `shared` | — | JSON protocol shared by both apps |

## Requirements

- Android 8.0+ phone (API 26)
- Wear OS 3+ watch (API 30)
- Phone and PC on the same Wi-Fi
- Phone and watch paired via Bluetooth
- **Both** phone and watch apps installed

## Build

Open `android-app` in Android Studio.

### Phone app

```powershell
cd android-app
.\gradlew.bat :app:assembleDebug
```

APK: `app\build\outputs\apk\debug\app-debug.apk`

### Watch app

In Android Studio, select your watch as the run target (or paired emulator), then Run the **wear** configuration.

Or:

```powershell
.\gradlew.bat :wear:assembleDebug
adb -s <watch-id> install wear\build\outputs\apk\debug\wear-debug.apk
```

**Important:** Open the watch app once after install so it registers with the phone.

## Usage

1. Install **wear** app on the watch, open it once
2. Install **app** on the phone
3. Phone app should show **Watch: Connected**
4. Tap **Start** on the phone
5. Set Minecraft IP: `/ftd phone 192.168.x.x`
6. **Test watch vibration** — only the watch should vibrate (no notification sound)
7. Play Minecraft

## API

### `POST /damage`

Same JSON contract as the Fabric mod. Response: `200 OK` (empty body).

### `GET /health`

Returns `{"status":"ok"}`.

## Tech stack

- Kotlin, Jetpack Compose (phone UI)
- NanoHTTPD (HTTP server on phone)
- Google Play services Wearable Data Layer (phone → watch)
- Direct `Vibrator` on watch (no notifications for damage)

## Troubleshooting

| Issue | Fix |
|-------|-----|
| Watch: Not connected | Open watch app, check Bluetooth pairing |
| No vibration | Run **Test watch vibration**, check watch app is installed |
| Minecraft can't reach phone | Same Wi-Fi, phone app **Start**, correct IP |

## Phase 3 (future)

Per-damage-type vibration patterns and optional HUD on watch.
