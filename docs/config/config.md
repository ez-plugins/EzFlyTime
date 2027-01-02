---
title: config.yml
parent: Configuration
nav_order: 1
---

Core plugin settings. Located at `plugins/EzFlyTime/config.yml`.

---

## Language

```yaml
language: en
```

Controls which message file is loaded. Supported values: `en`, `nl`, `es`, `fr`,
`ru`, `tr`, `zh`. See [Messages & Localization](../messages-localization) for details.

---

## Debug mode

```yaml
debug: false
```

Enables verbose console logging. Disable in production.

---

## Update checker

```yaml
updates:
  enabled: true
  resource-id: 129745
  notify-on-join: true
```

- `enabled` - whether to check SpigotMC for updates at startup.
- `notify-on-join` - notify players with `ezflytime.update` when they join and an update is available.
- `resource-id` - do not change this value.

---

## Display settings

```yaml
display:
  flytime-mode: time  # time | fuel
  time-format: HH:MM:SS  # compact | clock | pattern
```

- `flytime-mode` - `time` (default) shows remaining flight as a formatted duration (e.g. `1h 2m 3s`). `fuel` shows remaining flight as a percentage (e.g. `Flight fuel: 75%`).
- `time-format` - controls how `{time}` and `{duration}` are rendered. Accepts:
  - `compact` (default legacy) - `1h 2m 3s`
  - `clock` - `HH:MM:SS` when hours are present, otherwise `MM:SS`
  - Any pattern string with tokens:
    - `DD` / `D` - days (padded / unpadded)
    - `HH` / `H` - hours (padded / unpadded)
    - `MM` / `M` - minutes (padded / unpadded)
    - `SS` / `S` - seconds (padded / unpadded)
  - Examples: `HH:MM:SS`, `MM:SS`, `Dd HH:MM:SS`

This setting affects boss bars, action bars, `/fly` and `/flytime` messages, admin commands, and PlaceholderAPI placeholders.

---

## Storage

```yaml
storage:
  type: yaml  # yaml | mysql
  mysql:
    host: localhost
    port: 3306
    database: ezflytime
    username: root
    password: password
    use-ssl: false
    table-prefix: ezflytime_
```

Use `yaml` for single-server setups. Use `mysql` for networks or high player counts.

Servers that use the same database and `table-prefix` share flight time, used vouchers and trails:

- A player's data is read when they join. Flight time is read again after 2 and 10 seconds, in case
  the server they left saves it late.
- Flight time is saved when a player leaves and on each auto-save (`auto-save.interval-seconds`), which also refreshes the
  leaderboard. A server that crashes loses what changed since then.
- Run the same EzFlyTime version, 3.6.0 or later, on all of them.
Changing `type` requires a full server restart; a reload is not sufficient.

---

## Auto-save

```yaml
auto-save:
  interval-seconds: 300
```

How often data is flushed to disk (YAML) or the database. Set to `0` to disable
(not recommended - data since the last save will be lost on a hard crash).

---

## Auto-flight rewards

```yaml
auto-flight-rewards:
  enabled: false
  interval-seconds: 600
  base-seconds: 0
  notify-players: true
  ranks:
    example:
      permission: "group.vip"
      seconds: 60
  permission-nodes:
    ezflytime.autoreward.minute: 60
  mcmmo:
    enabled: true
    skills:
      MINING:
        thresholds:
          100: 30
          500: 90
```

When enabled, EzFlyTime runs a periodic task that checks all online players and
grants flight time based on their permissions and (optionally) mcMMO skill levels.

- `base-seconds` - granted to every online player each cycle regardless of permissions.
- `ranks` - named groups: if the player has `permission`, they receive `seconds`.
- `permission-nodes` - map of permission → seconds; any player with the node receives that amount.
- `mcmmo` - see [mcmmo.yml](mcmmo) for the dedicated configuration file; the section here is a
  legacy fallback when `mcmmo.yml` is absent.

---

## Voucher duplicate detection

```yaml
detect-voucher-dupes: true
```

Prevents players from redeeming the same physical voucher item twice. EzFlyTime
embeds a unique identifier in each voucher using the Persistent Data Container.
Disable only if you encounter false positives.

---

## Flight settings

```yaml
flight:
  activation-mode: NORMAL         # NORMAL | DOUBLE_JUMP_ELYTRA
  bypass-grants-unlimited: true
  allow-creative-bypass: true
  allow-spectator-bypass: true
  max-single-flight-seconds: 0
  preserve-on-death: true
  auto-fly-on-join: false
```

| Key | Description |
| :--- | :--- |
| `activation-mode` | `NORMAL` - standard Minecraft flight. `DOUBLE_JUMP_ELYTRA` - double-jump activates Elytra glide. |
| `bypass-grants-unlimited` | When `true`, players with `ezflytime.bypass` fly indefinitely without consuming time. |
| `allow-creative-bypass` | When `true`, Creative-mode players are treated as having unlimited flight. Requires `ezflytime.bypass.creative`. |
| `allow-spectator-bypass` | When `true`, Spectator-mode players are treated as having unlimited flight. Requires `ezflytime.bypass.spectator`. |
| `max-single-flight-seconds` | Maximum seconds for a single uninterrupted flight session. `0` disables the cap. Override per-player with `ezflytime.maxsingle.bypass`. |
| `preserve-on-death` | When `true`, flight is restored after a player dies and respawns. |
| `auto-fly-on-join` | When `true`, players with remaining fly time start flying immediately when they join, also when standing on the ground (not in Spectator mode). Default `false`. |

### Commands

```yaml
commands:
  override-conflicts: false
```

| Key | Description |
| :--- | :--- |
| `override-conflicts` | When `true`, EzFlyTime takes over `/fly` and `/flytime` from other plugins (e.g. CMI, Essentials) after all plugins have loaded. `/ezflytime:fly` always works. |

---

## Boss bar

```yaml
bossbar:
  enabled: true
  title: '&aFlight time remaining: {time} | Speed: {speed} b/s'
  color: GREEN
  style: SOLID
  speed-counter:
    enabled: false
    speed-format: '&bSpeed: {speed} b/s'
```

| Key | Description |
| :--- | :--- |
| `enabled` | Show a boss bar during flight. |
| `title` | Boss bar text. Supports `&` color codes, `{time}`, `{fuel}`, and `{speed}`. |
| `color` | `GREEN`, `BLUE`, `RED`, `PINK`, `PURPLE`, `WHITE`, `YELLOW`. |
| `style` | `SOLID`, `SEGMENTED_6`, `SEGMENTED_10`, `SEGMENTED_12`, `SEGMENTED_20`. |
| `speed-counter.enabled` | Show the player's current horizontal speed in the title. |
| `speed-counter.speed-format` | Format string for the speed value; use `{speed}` as the placeholder. |

---

## Money formatting

```yaml
money-format:
  style: auto              # auto | compact | full | vault
  pattern: "{amount}"      # e.g. "${amount}" or "{amount} coins"
  decimals: 2
  compact-decimals: 1
  always-show-decimals: false
  thousands-separator: ","
  decimal-separator: "."
  suffixes:
    thousand: k
    million: m
    billion: b
    trillion: t
```

| Style | 1500000 is shown as |
| :--- | :--- |
| `auto` | Trail menu: your economy plugin's format. Vouchers: `1.5m` |
| `compact` | `1.5m` |
| `full` | `1,500,000` |
| `vault` | Your economy plugin's format everywhere; the other keys are ignored |

With `vault`, `{currency}` is left out of voucher texts because the economy format already names the
currency. The voucher shop only formats prices while `show-formatted-price` is `true` in
[`voucher-gui.yml`](voucher-gui).

---

## Vouchers

```yaml
voucher-shop:
  enabled: true

vouchers:
  basic:
    material: PAPER
    name: '&aBasic Fly Voucher'
    lore:
      - '&7Redeem for 5 minutes of flight.'
    duration-seconds: 300
    price: 1000
  premium:
    material: FEATHER
    name: '&bPremium Fly Voucher'
    lore:
      - '&7Redeem for 15 minutes of flight.'
    duration-seconds: 900
    price: 2500
```

- `voucher-shop.enabled` - controls whether the in-game GUI shop is accessible.
- Each voucher key (e.g. `basic`) is its ID used in `/flyvoucher give` and `/flyvoucher buy`.
- `price: 0` disables purchasing for that voucher (give-only).
- Add more vouchers by copying the structure above.

See [voucher-gui.yml](voucher-gui) to configure how vouchers appear in the shop GUI.
