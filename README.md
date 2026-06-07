# Feel The Damage

Minecraft Fabric mod that sends player damage events to your Android phone over LAN, so your Wear OS watch can vibrate when you get hit.

Works with any Wear OS 3+ watch (Galaxy Watch, Pixel Watch, etc.) via notification mirroring — no watch app required for the first release.

## Architecture

```
Minecraft (PC)  --HTTP POST-->  Android phone app  --notification-->  Wear OS watch
```

| Phase | Component | Status |
|-------|-----------|--------|
| 1 | Fabric mod (`fabric-mod/`) | Done |
| 2 | Android phone app (`android-app/`) | Done |
| 3 | Wear OS companion (direct vibration via Data Layer) | Done |

## Requirements

- Minecraft Java Edition **1.21.11**
- [Fabric Loader](https://fabricmc.net/use/) 0.19.3+
- [Fabric API](https://modrinth.com/mod/fabric-api)
- PC and phone on the same Wi-Fi network (phase 2)

## Installation (mod)

1. Build the mod: `cd fabric-mod && ./gradlew build`
2. Copy `fabric-mod/build/libs/feel-the-damage-*.jar` into your Minecraft `mods` folder
3. Launch Minecraft with Fabric

## Configuration

On first run the mod creates `config/feel-the-damage.json`:

```json
{
  "enabled": true,
  "phoneHost": "192.168.1.42",
  "phonePort": 8787,
  "minDamageThreshold": 0.5,
  "cooldownMs": 300,
  "scaleDurationByDamage": true,
  "baseDurationMs": 80,
  "msPerDamagePoint": 15.0,
  "damageTypes": {
    "mob": true,
    "player": true,
    "fall": true,
    "fire": true,
    "projectile": true,
    "magic": true,
    "other": true
  },
  "debugLogging": false
}
```

Set `phoneHost` to your phone's LAN IP address (or use `/ftd phone <ip>` in chat). Enable `debugLogging` to see HTTP results in the game log.

### Chat commands

| Command | Description |
|---------|-------------|
| `/ftd phone <ip>` | Set phone IP and save to config |
| `/ftd port <port>` | Set phone port (default `8787`) |
| `/ftd status` | Show current phone address and enabled state |
| `/ftd on` / `/ftd off` | Enable or disable damage notifications |

Example: `/ftd phone 192.168.1.42`

## Damage API (phone app contract)

The mod sends `POST http://{phoneHost}:{phonePort}/damage` with JSON:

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

See [android-app/README.md](android-app/README.md) for build and setup instructions.

## Development

Requires **Java 21** (JDK). On Windows: `winget install Microsoft.OpenJDK.21`

```bash
cd fabric-mod
./gradlew runClient    # run Minecraft with the mod
./gradlew build        # build release JAR
```

### Test HTTP without Minecraft

```powershell
# Terminal 1
.\scripts\mock-phone-server.ps1

# Terminal 2
.\scripts\test-damage-post.ps1
```

### Publish to GitHub

```powershell
gh auth login
.\scripts\setup-github.ps1
```

## Limitations

- Single-player / integrated server only (not dedicated servers)
- Fatal damage does not trigger `AFTER_DAMAGE` (no vibration on death from that event)
- Phone must be reachable on the local network

## License

MIT
