---
title: Setup presets, diagnostics and speed
nav_order: 8
---

## Setup presets

Administrators can run `/ezflytime preset list` and
`/ezflytime preset apply <survival|skyblock|creative>`.
The command saves a timestamp-independent, uniquely named backup of
`config.yml` in the plugin data folder, updates the settings listed in the
bundled `presets.yml`, and reloads the plugin configuration on Bukkit, Spigot
and Paper. On Folia, restart the server to apply the changes. Existing voucher
definitions and storage settings are preserved. Skyblock enables the
SuperiorSkyblock2 claim hook, which requires that plugin. Review other existing
restriction settings after applying a preset. Restore the backup as
`config.yml` and reload or restart to undo the changes.

## Diagnostics

`/ezflytime diagnose` reports configuration checks, plugin availability and
economy status. It is read-only and excludes database credentials. Plugin
presence does not guarantee that its API hook initialized successfully. Check
startup logs for hook errors.

Both commands require the `ezflytime.admin` command permission and their
respective `ezflytime.preset` or `ezflytime.diagnose` permission.

## Flight speed

Players with `ezflytime.speed` can use `/flyspeed <level>` while EzFlyTime
manages their flight. Levels 1–2 are available by default. Grant
`ezflytime.speed.3` through `ezflytime.speed.10` to allow higher levels.
The highest granted level is the maximum. Each level adds 0.05 to the Bukkit
flight speed value. `/flyspeed reset` restores the previous speed. The speed
is also restored when managed flight ends or the player quits. On Bukkit,
Spigot and Paper it is restored when the plugin reloads or stops.
