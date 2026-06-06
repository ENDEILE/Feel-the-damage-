# Feel The Damage — Android Phone App (Phase 2)

Companion app for the [Feel The Damage](../README.md) Fabric mod. Receives damage events over LAN and triggers Wear OS watch vibration via notification mirroring.

## Planned features

- Foreground service with HTTP server on configurable port (default `8787`)
- `POST /damage` endpoint matching the mod's JSON contract
- Notification channel with vibration duration from `durationMs`
- Minimal UI: server status, LAN IP, port, test vibration button
- Battery optimization exemption hint

## API

### `POST /damage`

**Request body:**

```json
{
  "player": "Steve",
  "damage": 4.0,
  "baseDamage": 5.0,
  "blocked": false,
  "sourceType": "mob",
  "sourceId": "minecraft:zombie",
  "durationMs": 120,
  "timestamp": 1717689600000
}
```

**Response:** `200 OK` (empty body)

### `GET /health` (planned)

Returns `{"status":"ok"}` for connectivity checks from the mod or UI.

## Wear OS without watch app

The phone app posts a short notification with a custom vibration pattern. Wear OS mirrors phone notifications by default, so the watch vibrates without installing anything on the watch.

Requirements on the watch:

- Connected to the phone (Bluetooth or Wi-Fi)
- Notification mirroring enabled in Wear OS settings

## Phase 3: Watch companion

A future `wear` module will use the Wearable Data Layer API (`MessageClient`) for precise vibration patterns and optional HUD integration. The phone app will try the watch companion first and fall back to notification mirroring.

## Tech stack (planned)

- Kotlin
- Ktor or NanoHTTPD for embedded HTTP server
- Foreground Service + notification channels
