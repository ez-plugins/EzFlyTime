# EzFlyTime - Timed Flight, Voucher Shop & Particles for Spigot/Paper

EzFlyTime is a production-ready timed-flight plugin for Minecraft servers.
Players earn or purchase vouchers to gain temporary flight. A live boss bar counts
down remaining time, particle trails add visual flair, and a GUI shop lets players
spend server currency - all configurable with YAML or MySQL storage.

![Voucher Shop GUI](https://i.ibb.co/MxWXXnDr/image.png)

## Key Features

- Timed flight with a real-time boss bar countdown
- Physical voucher items with PDC-backed identity and duplicate detection
- In-game GUI shop for buying vouchers with Vault economy integration
- Configurable particle trails per player (with an unlockable shop)
- Auto-flight rewards: flat, permission-based, or tied to mcMMO skill levels
- Fuel display mode - show remaining time as a percentage instead of a countdown
- YAML or MySQL storage - easy single-server setup or cross-server database
- PlaceholderAPI support for scoreboards, chat formats, and GUIs
- Optional auto-fly on join - players with fly time left start flying right away
- Works next to CMI / Essentials - take over `/fly` with a single config option
- Multilingual messages: English, Dutch, Spanish, French, Russian, Turkish, Chinese

![Advanced Particles](https://i.ibb.co/DPbhQcPv/ezflytime-advanced-particles-1.png)
![Boss bar with flight speed meter](https://i.ibb.co/JWTh3b4f/image.png)

![Boss bar countdown and particle trail](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/ezflytime-flight-bossbar-trail.png)

---

## Seven trails included, one menu to buy them

EzFlyTime ships with ready-made trails: Cloud (free default), Sparkle, Rainbow, Inferno, Angel, Void and VIP.
Players open `/flyparticles`, buy the trails they like with any Vault economy and equip or unequip them with a click.
No downloads or copying needed. Add your own trails in `trails.yml`, prices, icons and permissions included.

![Seven trails included](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/ezflytime-trail-presets.png)
![Trail menu](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/ezflytime-particle-shop.png)

---

## Voucher shop

Sell flight time with vouchers. Prices, durations and items are configurable in `voucher-gui.yml`.

![Voucher shop](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/ezflytime-voucher-shop.png)

---

## EzCountdown integration

Install [EzCountdown](https://modrinth.com/plugin/ezcountdown) and the remaining flight time is shown with its displays
(boss bar by default, also action bar, title or scoreboard). Every flight is a private per-player countdown that follows
vouchers and `/flytime add` live. Without EzCountdown the built-in boss bar is used.

```yaml
integrations:
  ezcountdown:
    enabled: true
    displays: [BOSS_BAR]
```

![EzCountdown boss bar and speed meter](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/ezflytime-ezcountdown.png)

---

## Auto-fly on join

Players who bought or earned fly time should not have to type `/fly` after every relog.
Enable `flight.auto-fly-on-join` and anyone with time left starts flying the moment they join,
also when they spawn on the ground. The boss bar countdown starts right away.

```yaml
flight:
  auto-fly-on-join: true
```

![Flight active right after joining](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/ezflytime-auto-fly-on-join.png)

---

## Using EzFlyTime with CMI, Essentials or other plugins

When two plugins register `/fly`, whichever registers last wins - so `/fly` can end up in CMI or
Essentials instead of EzFlyTime. Turn on the takeover and EzFlyTime claims `/fly` and `/flytime`
after all plugins have loaded:

```yaml
commands:
  override-conflicts: true
```

Restart the server after changing it. `/ezflytime:fly` always reaches EzFlyTime, whatever the other
plugins do. If you hide commands with a plugin such as PlHide, make sure `/fly` is not hidden there.

---

## Quick Install

1. Drop `EzFlyTime-<version>.jar` into your `plugins/` directory.
2. Start the server to generate `plugins/EzFlyTime/config.yml` and related files.
3. Adjust `vouchers:`, `bossbar:`, and `storage:` in `config.yml`.
4. (Optional) Install Vault + an economy plugin to enable the voucher buy flow.
5. Run `/ezflytime reload` after any config edits.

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
- `/flytime top` - Show the fly-time leaderboard.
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
| `ezflytime.bypass` | `false` | Keep flight when time runs out |
| `ezflytime.give` | `op` | Give vouchers to players |
| `ezflytime.reload` | `op` | Reload configuration |
| `ezflytime.admin` | `op` | Full admin access |

---

## Configuration highlights

Boss bar customization:

```yaml
bossbar:
  enabled: true
  title: '&aFlight time remaining: {time}'
  color: GREEN
  style: SEGMENTED_10
```

Example voucher:

```yaml
vouchers:
  basic:
    material: PAPER
    name: '&aBasic Fly Voucher'
    lore:
      - '&7Redeem for 5 minutes of flight.'
    duration-seconds: 300
    price: 1000
```

Display mode (time or fuel percentage):

```yaml
display:
  flytime-mode: time  # 'time' or 'fuel'
```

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

## Language Support

Supported languages: English, Dutch, Spanish, French, Russian, Turkish, Chinese.

Set `language: en` (or another code) in `config.yml`. To add a new language, copy
`messages_en.yml`, rename it to `messages_<code>.yml`, and translate the values.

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
- [EzAuth](https://modrinth.com/plugin/ezplugins-ezauth) - Authentication with 2FA, syncs with Xenforo, WordPress or Laravel
- [Teams API](https://modrinth.com/plugin/teams-api) - Vault-style bridge API for team plugins

All projects: <https://modrinth.com/user/Shadow48402>

---

## Links

- Documentation: <https://ez-plugins.github.io/EzFlyTime/>
- GitHub (source & issues): <https://github.com/ez-plugins/EzFlyTime>
- Modrinth: <https://modrinth.com/plugin/ezflytime>


### Flight restrictions and translations in 3.2.0

Enable optional SuperiorSkyblock2, GriefPrevention or Lands support under
`flight.restrictions.claims`. Authorized players can fly free in claims when
`free-flight: true`. SuperiorSkyblock2 checks island membership and FLY privilege.
WorldGuard region flags, world lists, PvP cooldowns, safe landing, low-time
warnings and airborne-only consumption are also configurable.

Select `language: pt` for Brazilian Portuguese. For custom messages, copy
`plugins/EzFlyTime/messages/messages_en.yml` to `messages_custom.yml` in the
same folder, edit values and set `language: custom`. Run `/ezflytime reload`.
Missing messages fall back to English.
