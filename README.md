# TikTok Arena (Fabric)

A **Fabric** Minecraft mod that creates an automated mob battle arena connected to **TikTok LIVE** events (chat, likes, and gifts). Viewers can spawn mobs displaying their username overhead, and mobs owned by different viewers automatically fight each other inside the arena.

This mod also includes a **built-in HTTP server compatible with TikFinity** (inspired by [TikFinity by jakob-kruse](https://modrinth.com/mod/tikfinity)). You **do not need to install the separate TikFinity mod**, as the original version is outdated and stuck on Minecraft 1.21 (from around 3 years ago).

---

## Features

- **Auto Cross-User PvP** — Mobs owned by different viewers automatically target and attack each other every 15 ticks (~0.75 seconds).
- **Anti-Stack Chat Mobs** — A viewer cannot stack multiple mobs from the `chat` event while their previous chat mob is still alive.
- **Longest Survivor Action Bar** — Displays the current longest-surviving viewer's name and duration in real time on the action bar.
- **Auto Arena Gamerules** — Running `/arena setcenter` automatically sets `doMobLoot` and `doMobSpawning` to `false`.
- **No Equipment Drops** — Drop chances for all mob equipment slots are set to `0` to keep the arena clean.
- **Built-in TikFinity Integration** — Exposes the `/v1/server` and `/v1/server/exec` HTTP endpoints directly from this mod (default port `4567`).

---

## Requirements

| Component | Version | Status |
| --- | --- | --- |
| Minecraft | `26.4.1` (`~26.4.1`) | Required |
| Java | `25` (`>=25`) | Required |
| Fabric Loader | `>=0.20.1` | Required |
| [Fabric API](https://modrinth.com/mod/fabric-api) | `0.170.1+26.4.1` (or latest for `26.4.1`) | Required |
| Cloth Config API | — | Not required (not a dependency of this mod) |
| [TikFinity Mod (jakob-kruse)](https://modrinth.com/mod/tikfinity) | — | **Not required** (built into this mod) |

---

## Commands

All commands require **Gamemaster** permission (`COMMANDS_GAMEMASTER` / equivalent to OP level 2).

| Command | Description |
| --- | --- |
| `/arena setcenter` | Sets the arena center at the player's current position (max spawn radius **12 blocks**) and enables `doMobLoot false` and `doMobSpawning false`. |
| `/arena spawn <tier> <username>` | Spawns a mob for the given tier with the viewer's `username` as its custom name. |
| `/arena clear` | Removes all active arena mobs and resets survivor tracking and chat anti-stack data. |

### Spawn Tiers

| Tier | Mob | Count | Equipment | Notes |
| --- | --- | --- | --- | --- |
| `chat` | Zombie | 1 | — | Subject to anti-stack (1 active mob per username). |
| `like` | Skeleton | 1 | — | — |
| `gift1` | Zombie | 1 | Full Leather Armor | — |
| `gift5` | Zombie | 1 | Full Chainmail Armor | — |
| `gift10` | Zombie | 1 | Full Iron Armor | — |
| `gift25` | Wither Skeleton | 5 | Stone Sword | — |
| `gift50` | Warden | 1 | — | Automatically angered (`increaseAngerAt`) toward the nearest enemy. |

---

## TikFinity Port Configuration

When the server or world starts for the first time, the mod automatically generates:

```
config/tiktok-arena.properties
```

Default contents:

```properties
port=4567
```

Available HTTP endpoints for TikFinity:
- `GET /v1/server` — Returns server status as JSON.
- `POST /v1/server/exec` — Accepts a `command=<cmd>` body (URL-encoded, supports multiple newline-separated commands) and executes it on the Minecraft server.

---

## Building from Source

```powershell
.\gradlew.bat build --no-daemon
```

The built jar will be located at:

```
build/libs/tiktok-arena-1.0.0.jar
```

Copy the `.jar` file into your Minecraft `mods/` folder alongside **Fabric API**.

---

## License

This project is licensed under the **MIT** License.
