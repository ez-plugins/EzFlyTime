---
title: Folia support
nav_order: 9
---

# Folia support

EzFlyTime supports Folia and forks that implement the Paper/Folia scheduler APIs. The same jar also runs on Bukkit, Spigot and Paper.

On Folia, the global scheduler coordinates periodic work and the entity scheduler handles player flight, countdowns and player-specific actions as players move between regions. Other server platforms use the Bukkit scheduler.

## Configuration

Restart the server after changing EzFlyTime configuration on Folia. The `/ezflytime reload` command reports this requirement. Presets save the updated configuration and a backup, and take effect after restart. Avoid hot-reloading the plugin with external plugin managers.

Optional integrations depend on their providers supporting Folia. Run `/ezflytime diagnose` and check startup logs for hook errors. Diagnostics report plugin presence and configuration, and cannot establish that every provider API is region-safe.

## Verification

The plugin was tested on Folia 26.3 build 31 with Java 25. A Minecraft 26.4.1 client connected through ViaVersion for the local player test. Other forks and versions have not all been tested.
