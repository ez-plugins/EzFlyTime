![EzFlyTime: timed flight, voucher shop and animated trails](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/ezflytime-banner.png)

**Sell, reward and control flight on your server.** Players buy or earn flight time, watch it count down
on screen and show it off with animated trails. Everything is configurable, and works on Spigot, Paper and Folia.

---

## Highlights

| Feature | What you get |
| :--- | :--- |
| **Timed flight** | Live boss bar countdown, speed meter, optional fuel percentage display |
| **Voucher shop** | In-game GUI, Vault economy, physical vouchers with duplicate detection |
| **17 flight trails** | Animated wings, halos, helixes and orbits, sold in an in-game menu |
| **Money formatting** | `1.5k`, `1,500` or your economy plugin's own format |
| **Rewards** | Automatic flight time: flat, per permission or per mcMMO skill level |
| **Restrictions** | SuperiorSkyblock2, GriefPrevention, Lands, WorldGuard, world lists, PvP cooldowns |
| **Storage** | YAML for one server, MySQL across servers |
| **Languages** | English, German, Dutch, Spanish, French, Russian, Turkish, Chinese, Brazilian Portuguese |

---

## Flight that players can see

The boss bar shows exactly how much time is left, and the speed meter shows how fast you are going.

![Boss bar countdown with animated wings](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/ezflytime-flight-bossbar-trail.png)

---

## 17 trails included

Ready to use, no downloads or copying. Players open `/flyparticles`, buy a trail with any Vault economy
and equip it with a click.

![All 17 flight trails](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/ezflytime-trail-presets.png)

### Animated trails

Wings, halos, helixes, rings, orbits and whirlwinds that stay visible while hovering.

| | |
| :---: | :---: |
| ![Seraph Wings trail, 2,500](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/seraph.gif) | ![Phoenix trail, 2,500](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/phoenix.gif) |
| ![Galaxy trail, 2,000](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/galaxy.gif) | ![Prism trail, 3,000](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/prism.gif) |
| ![Sakura trail, 1,500](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/sakura.gif) | ![Frostbite trail, 1,500](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/frostbite.gif) |
| ![Thunderstorm trail, 1,500](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/storm.gif) | ![Monarch trail, 3,000](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/monarch.gif) |
| ![Quantum trail, 3,500](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/quantum.gif) | ![Cyclone trail, 2,000](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/cyclone.gif) |

### Classic trails

Particle streams that follow the player.

| | |
| :---: | :---: |
| ![Cloud trail, free](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/basic.gif) | ![Sparkle trail, 250](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/sparkle.gif) |
| ![Rainbow trail, 500](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/rainbow.gif) | ![Inferno trail, 750](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/inferno.gif) |
| ![Angel trail, 750](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/angel.gif) | ![Void trail, 1,000](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/void.gif) |
| ![VIP Flight trail, 1,000](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/vip.gif) |  |

### Trail menu

![Trail menu with price and unlock status](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/ezflytime-particle-shop.png)

Make your own trails in `trails.yml`: pick particles, a shape (`point`, `ring`, `halo`, `helix`, `orbit`, `wings`, `vortex`, `atom`, `butterfly`),
colours, price, icon and permission.

> **Updating?** An existing `trails.yml` is never overwritten. To get the new trails, copy them from the default file
> or back up and delete yours, then restart.

---

## Voucher shop

Sell flight time as vouchers. Prices, durations and items are yours to set in `config.yml`, and the shop layout in
`voucher-gui.yml`. Large purchases ask for confirmation first.

![Voucher shop](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/ezflytime-voucher-shop.png)

### Money formatting

Choose how prices and balances look in voucher messages, the voucher shop and the trail menu:

```yaml
money-format:
  style: auto        # auto, compact (1.5k), full (1,500) or vault
  pattern: "{amount}"  # e.g. "${amount}" or "{amount} coins"
  decimals: 2
```

---

## Auto-fly on join

Players with time left start flying the moment they join, also when they spawn on the ground.

```yaml
flight:
  auto-fly-on-join: true
```

![Flight active right after joining](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/ezflytime-auto-fly-on-join.png)

---

## EzCountdown integration

Install [EzCountdown](https://modrinth.com/plugin/ezcountdown) to show the remaining time with its displays
(boss bar, action bar, title or scoreboard). Each flight is a private countdown that follows vouchers and
`/flytime add` live. Without it, the built-in boss bar is used.

```yaml
integrations:
  ezcountdown:
    enabled: true
    displays: [BOSS_BAR]
```

![EzCountdown boss bar and speed meter](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/ezflytime-ezcountdown.png)

---

## Claims and restrictions

- Optional SuperiorSkyblock2, GriefPrevention and Lands support under `flight.restrictions.claims`.
- Authorized players can fly free inside claims with `free-flight: true`. SuperiorSkyblock2 checks island membership and the FLY privilege.
- WorldGuard region flags, world lists, PvP cooldowns and safe landing.
- Low-time warnings and optional airborne-only time consumption.

---

## Setup and administration

- Setup presets for survival, skyblock and creative servers, with configuration backups.
- `/ezflytime diagnose` checks your configuration and integrations.
- `/flyspeed <1-10|reset>` controls flight speed, limited by permissions.

---

## Quick install

1. Put `EzFlyTime-<version>.jar` in your `plugins/` folder.
2. Start the server to generate the configuration files.
3. Adjust `vouchers`, `bossbar` and `storage` in `config.yml`.
4. Install Vault and an economy plugin to sell vouchers and trails.
5. Run `/ezflytime reload` after edits (on Folia, restart instead).

**Clash with CMI or Essentials over `/fly`?** Set `commands.override-conflicts: true` and restart.
`/ezflytime:fly` always reaches EzFlyTime.

---

## Commands

**Player commands**

- `/fly` - Toggle flight on/off.
- `/flytime` - Show remaining fly time (or open the voucher GUI).
- `/flyparticles` - Open the particle select/shop GUI or toggle auto-equip.
- `/flyvoucher buy <voucherId> [amount]` - Purchase vouchers with server currency.
- `/flyvoucher gui` - Open the voucher shop GUI.

**Admin commands**

- `/flytime give <player> <time>` - Add flight time (e.g. `10m`, `1h`).
- `/flytime set <player> <time>` - Set a player's flight time exactly.
- `/flytime remove <player> <time>` - Remove flight time from a player.
- `/ezflytime top` - Show the fly-time leaderboard.
- `/flyvoucher give <player> <voucherId> [amount]` - Give vouchers to a player.
- `/ezflytime reload` - Reload all configuration files.
- `/ezflytime maxsingle <player> [on|off|toggle]` - Bypass the per-session cap for a player.

---

## Permissions

| Permission | Default | Description |
| :--- | :--- | :--- |
| `ezflytime.fly` | `true` | Toggle flight |
| `ezflytime.flytime` | `true` | View remaining time |
| `ezflytime.top` | `true` | View leaderboard |
| `ezflytime.buy` | `true` | Buy vouchers |
| `ezflytime.buy.bypass` | `false` | Skip the purchase confirmation |
| `ezflytime.bypass` | `false` | Keep flight when time runs out |
| `ezflytime.give` | `op` | Give vouchers to players |
| `ezflytime.reload` | `op` | Reload configuration |
| `ezflytime.admin` | `op` | Full admin access |

---

## PlaceholderAPI Placeholders

| Placeholder | Description |
| :--- | :--- |
| `%ezflytime_time_remaining%` | Formatted remaining time (e.g. `1h 2m 3s`) |
| `%ezflytime_seconds%` | Raw remaining seconds |
| `%ezflytime_minutes%` | Whole minutes remaining |
| `%ezflytime_fuel%` | Remaining flight as a percentage (0–100) |

---

## Integrations

- **Vault** / **[VaultUnlocked](https://modrinth.com/plugin/vaultunlocked)** - economy abstraction for voucher purchasing
- **EzEconomy** - lightweight Vault-compatible economy: <https://modrinth.com/plugin/ezeconomy>
- **PlaceholderAPI** - register fly-time placeholders for scoreboards and GUIs
- **mcMMO** - grant flight time based on skill level thresholds

---

## Developer API

Other plugins can read and change flight time and react to changes and voucher redemptions with Bukkit events.
See the [Developer API documentation](https://ez-plugins.github.io/EzFlyTime/developer-api.html).

---

## Languages

Set `language` in `config.yml` (`pt` for Brazilian Portuguese). For your own texts, copy
`messages/messages_en.yml` to `messages/messages_custom.yml` and set `language: custom`.

---

## Links

- [Documentation](https://ez-plugins.github.io/EzFlyTime/)
- [GitHub: source and issues](https://github.com/ez-plugins/EzFlyTime)
- [Modrinth](https://modrinth.com/plugin/ezflytime)

---

## More plugins by Shadow48402

EzFlyTime is part of the Ez plugin series. Check the project pages for supported versions and platforms.

**Economy**
- [EzEconomy](https://modrinth.com/plugin/ezeconomy) - Modern Vault economy provider (YML, MySQL, SQLite, MongoDB, multi-currency)
- [EzShops](https://modrinth.com/plugin/ezshops) - Shop menus with smart pricing, sign trading and API integrations
- [EzAuction](https://modrinth.com/plugin/ezauction) - Menu-first marketplace with listings and buy orders
- [EzBounty](https://modrinth.com/plugin/ezplugins-ezbounty) - Put money on a player's head
- [EzTax](https://modrinth.com/plugin/eztax) - Economy taxes, money sinks and inflation control

**Gameplay**
- [EzLifesteal](https://modrinth.com/plugin/ezlifesteal) - Steal hearts, leaderboards and auto-ban for Lifesteal servers
- [EzMine](https://modrinth.com/plugin/ezmine) - Mining ranks, smarter ore drops and custom pickaxes
- [EzSkills](https://modrinth.com/plugin/ez-skills) - Skill-based XP, levels and timed abilities with a clean API
- [EzBoost](https://modrinth.com/plugin/ezboost) - Token-based speed, movement and gameplay boosters
- [EzGenerators](https://modrinth.com/plugin/ezgenerators) - Fast, upgradeable block generators
- [EzSeasons](https://modrinth.com/plugin/ezseasons) - Advanced world and plugin resets
- [EzRTP](https://modrinth.com/plugin/ezplugins-ezrtp) - Safe random teleport with biome filters, GUI and WorldGuard support

**Utility**
- [EzAfk](https://modrinth.com/plugin/ezafk) - Modern, lightweight AFK management
- [EzClean](https://modrinth.com/plugin/ezclean) - Recurring entity clearing and lag prevention tools
- [EzCountdown](https://modrinth.com/plugin/ezcountdown) - Countdowns with ActionBar, BossBar, Titles and placeholders
- [Teams API](https://modrinth.com/plugin/teams-api) - Vault-style bridge API for team plugins

All projects: <https://modrinth.com/user/Shadow48402>

[![Get EzFlyTime release pings on Discord](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/discord-pings-button.png)](https://discord.gg/yWP95XfmBS)

Only want EzFlyTime release news? Join the Discord and pick the EzFlyTime role under Channels & Roles. Releases ping that role instead of everyone.
