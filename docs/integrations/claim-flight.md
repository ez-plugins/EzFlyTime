---
title: Claim flight & WorldGuard
parent: Integrations
nav_order: 6
---

## Setup

Install EzFlyTime and the claim plugin you use on the same server. Start the server once
to generate `plugins/EzFlyTime/config.yml`. Enable each installed provider you want
EzFlyTime to check, then run `/ezflytime reload` as an administrator. A server restart
is recommended after installing or removing plugins.

```yaml
flight:
  restrictions:
    claims:
      free-flight: true
      superiorskyblock2:
        enabled: true
      griefprevention:
        enabled: false
      lands:
        enabled: false
```

Set `enabled: true` for SuperiorSkyblock2, GriefPrevention or Lands as needed.
Use `free-flight: false` to enforce claim access while requiring normal flight time.
With free flight enabled, authorized players can use `/fly` in a claim without
spending time. Outside claims, normal flight-time rules apply. Crossing a boundary
rechecks access. Enabled providers must all permit flight if claims overlap.

## Provider permissions

| Provider | Required access |
| :--- | :--- |
| SuperiorSkyblock2 | Island membership and the island's FLY privilege |
| GriefPrevention | Claim ownership or explicit Build trust |
| Lands | Ownership or trust in the area and the FLY role flag |

Configure these permissions in the respective claim plugin. Test with a regular
player who has `ezflytime.fly` and no bypass permissions. Try `/fly` inside the
claim, outside it with zero time, and as an untrusted visitor. API errors are
logged once per provider and deny claim flight for that provider.

## WorldGuard

Install WorldGuard 7 and WorldEdit, then enable the integration in `config.yml`.

```yaml
flight:
  restrictions:
    worldguard:
      enabled: true
```

Restart the server after installing WorldGuard so EzFlyTime can register its
`ezflytime-fly` flag during plugin loading. Use WorldGuard's region commands:

```text
/rg flag <region> ezflytime-fly deny
/rg flag <region> ezflytime-fly allow
/rg flag <region> ezflytime-fly
```

The last command clears the region flag. WorldGuard resolves overlapping regions
and priorities. Check flight at the region boundary with a non-bypass player.

## Other flight controls

The following example limits flight to the named worlds, blocks one world and
applies a combat cooldown. World names must match your server's world names.

```yaml
flight:
  restrictions:
    allowed-worlds: [world, world_nether]
    denied-worlds: [world_nether]
    combat:
      enabled: true
      cooldown-seconds: 15
  safe-landing:
    enabled: true
    timeout-seconds: 30
  low-time-warnings:
    enabled: true
    thresholds-seconds: [60, 10]
  airborne-only-consumption: true
```

The denylist takes precedence. An empty allowlist permits all worlds. Combat
cooldowns apply after dealing or receiving player damage. Safe landing protects
against fall damage briefly after managed flight is revoked. Low-time warnings
are sent in chat at the configured thresholds. Airborne-only consumption pauses
the timer while the player is on the ground.

The `ezflytime.restrictions.bypass` permission exempts a player from these flight
restrictions. It defaults to false. Grant it only to trusted staff.
