---
title: Permissions
nav_order: 4
---

## Declared permissions

| Permission | Default | Description |
| :--- | :--- | :--- |
| `ezflytime.fly` | `true` | Use `/fly` to toggle flight |
| `ezflytime.flytime` | `true` | Use `/flytime` to view remaining time |
| `ezflytime.top` | `true` | View the fly-time leaderboard with `/ezflytime top` (the `/ezflytime` command itself needs `ezflytime.admin`) |
| `ezflytime.speed` | `true` | Use `/flyspeed` (levels 1-2) |
| `ezflytime.speed.<1-10>` | `false` | Raise the highest `/flyspeed` level |
| `ezflytime.buy` | `true` | Buy vouchers |
| `ezflytime.buy.bypass` | `false` | Skip the purchase confirmation |
| `ezflytime.diagnose` | `op` | Run `/ezflytime diagnose` |
| `ezflytime.preset` | `op` | Apply setup presets |
| `ezflytime.give` | `op` | Give vouchers to players with `/flyvoucher give` |
| `ezflytime.reload` | `op` | Reload configuration with `/flytime reload` or `/ezflytime reload` |
| `ezflytime.info` | `op` | View player flight info with `/ezflytime info <player>` |
| `ezflytime.admin` | `op` | Use `/ezflytime` and `/flytime give\|set\|remove` |
| `ezflytime.maxsingle.manage` | `op` | Manage the per-session bypass with `/ezflytime maxsingle` |
| `ezflytime.maxsingle.bypass` | `false` | Bypass the `max-single-flight-seconds` limit |
| `ezflytime.bypass` | `false` | Keep flight active even when fly time runs out |
| `ezflytime.bypass.creative` | `false` | Unlimited flight while in Creative mode (when `allow-creative-bypass: true`) |
| `ezflytime.bypass.spectator` | `false` | Unlimited flight while in Spectator mode (when `allow-spectator-bypass: true`) |
| `ezflytime.notify` | `op` | Receive voucher duplicate-redemption alerts |
| `ezflytime.update` | `op` | Receive in-game update notifications |
| `ezflytime.teams.fly.bypass` | `false` | Exempt from TeamsAPI `claimed-chunks-only` flight restriction |
| `ezflytime.restrictions.bypass` | `false` | Bypass world, region, claim and combat flight restrictions |

## Auto-flight reward permissions

Assign these to permission groups or players to control how much time they receive
from the periodic auto-reward system:

| Permission | Reward |
| :--- | :--- |
| `ezflytime.autoreward.minute` | 60 seconds per reward cycle |

Additional reward nodes can be defined under `auto-flight-rewards.permission-nodes` in `config.yml`.

## Particle permissions

Each trail in `trails.yml` can require a permission before the player
can purchase or equip it. By convention, these follow the pattern `ezflytime.particles.<id>`.

## Usage notes

- `ezflytime.bypass` lets a player keep flight indefinitely when their timer hits zero.
  When `bypass-grants-unlimited: true` (the default) the boss bar is hidden for bypass players.
- `ezflytime.bypass.creative` and `ezflytime.bypass.spectator` only take effect when the
  corresponding `allow-creative-bypass` / `allow-spectator-bypass` settings are enabled in
  `config.yml`.
- `ezflytime.maxsingle.bypass` exempts a player from the `max-single-flight-seconds` cap.
  Operators can also toggle this per-player at runtime with `/ezflytime maxsingle <player>`.
