# Changelog

All notable changes to EzFlyTime are documented here.
Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [3.6.0] - 2027-01-02

### Added

- Purchase confirmation menu in the voucher shop, with a `confirm-menu` section in
  [`voucher-gui.yml`](https://ez-plugins.github.io/EzFlyTime/config/voucher-gui.html).
- Developer API: the `EzFlyTimeAPI` service and the `FlyTimeChangeEvent`, `FlyTimeExpireEvent` and
  `VoucherRedeemEvent` events. See the [Developer API documentation](https://ez-plugins.github.io/EzFlyTime/developer-api.html).
- `flytime-blocked` message, shown when another plugin blocks a `/flytime` change.

### Fixed

- `purchase.confirm-expensive` had no effect: expensive GUI purchases went through without asking.
- README and [documentation](https://ez-plugins.github.io/EzFlyTime/): commands, permissions, configuration files and languages.
- MySQL shared by several servers no longer loses data. Each server overwrote the tables with its own
  copy; it now saves only its own changes and reads the others' when a player joins and on each
  auto-save. A used voucher can no longer be redeemed again on another server.
- Mistyped times in `/flytime give|set|remove` are rejected. `set <player> abc` set the time to 0
  and `give <player> -5` gave 5 minutes.
- `/ezflytime top` works for players with `ezflytime.top`; it also required `ezflytime.admin`.

### Upgrade notes

- `confirm-expensive` is `true` in the bundled `voucher-gui.yml`, so GUI purchases of
  `confirm-threshold` (default 1000) or more now ask first. Set it to `false` to keep one-click buying.
- A time without a unit is minutes and may be at most 60. Larger ones, which were read as seconds,
  are now rejected: add `s` to commands sent by web stores, vote plugins or scripts (`3600s`).
- MySQL shared by several servers: update every server together. A server on an older version
  still overwrites the shared tables.
- Each `/ezflytime` subcommand now checks only its own permission, not also `ezflytime.admin`.

## [3.5.0] - 2026-12-28

### Added

- Three new animated trails in `trails.yml`: Monarch (beating butterfly wings), Quantum (electrons on
  three tilted orbits) and Cyclone (a spinning whirlwind). Existing installations keep their
  `trails.yml`; copy the new blocks from the bundled file to add them.
- Three new trail shapes for your own trails: `butterfly`, `atom` and `vortex`.

| Monarch | Quantum | Cyclone |
| :---: | :---: | :---: |
| ![Monarch trail](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/monarch.gif) | ![Quantum trail](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/quantum.gif) | ![Cyclone trail](https://raw.githubusercontent.com/ez-plugins/EzFlyTime/main/listings/images/trails/cyclone.gif) |

### Fixed

- Auto-flight rewards under `permission-nodes` with dots in their name, such as the bundled
  `ezflytime.autoreward.minute`, are now granted (thanks @nickdoa).

### Upgrade notes

- If `auto-flight-rewards.enabled` is `true`, dotted `permission-nodes` that were ignored before
  now pay out. With the default `config.yml` this includes operators, who get 60 seconds every
  10 minutes. To stop that, remove `ezflytime.autoreward.minute` from `config.yml` or deny the
  permission in your permissions plugin. Auto rewards are disabled by default.
- A `permission-nodes` entry that has a `permission` but no `seconds` grants nothing, as before,
  but now logs a "non-numeric string value" warning. Add `seconds` or remove the entry.

## [3.4.0] - 2026-12-26

### Added

- Seven new trails in `trails.yml`: Seraph Wings, Phoenix, Galaxy, Prism, Sakura, Frostbite and
  Thunderstorm, plus animated shapes (`ring`, `halo`, `helix`, `orbit`, `wings`), rainbow dust and
  a `fallback` particle for older servers. Existing installations keep their `trails.yml`; copy
  the new blocks from the bundled file to add them.
- `money-format` settings in `config.yml`: compact, full or economy-plugin style, a price pattern,
  decimals, separators and suffixes.

### Changed

- The voucher shop formats prices (`1k` instead of `1000.0`); its `show-formatted-price` option
  now works.
- Particle names from before and after Minecraft 1.20.5 are both accepted.

### Fixed

- Shaped trails stay visible while a player hovers.

## [3.3.0] - 2026-12-23

### Added

- Folia and compatible fork support using region-aware player scheduling.
- Setup presets for survival, skyblock and creative servers, with configuration backups.
- `/ezflytime diagnose` for configuration and integration checks.
- `/flyspeed <1-10|reset>` and permission-based managed flight speed controls.

### Changed

- Flight countdowns, rewards, player commands and shared state now support concurrent regions.
- Configuration changes on Folia require a server restart. Presets save changes for the next restart.
- Economy integration also supports EzEconomy.

## [3.2.0] - 2026-12-21

### Added

- Add optional SuperiorSkyblock2, GriefPrevention and Lands claim flight with member permission checks.
- Add WorldGuard region flags, world restrictions, PvP cooldowns and safe landing protection.
- Add configurable low-time warnings and airborne-only time consumption.
- Add Brazilian Portuguese messages and improve custom language selection.
## [3.1.1] - 2026-12-20

### Added

- **Trail menu.** `/flyparticles` is now one menu to buy, equip and unequip trails: it shows the
  player's balance, what is still missing for a trail, an "Equipped" marker with glint and a
  button to turn the trail off. Purchases are equipped immediately. Layout and texts are in
  `particle-shop-gui.yml`.
- **Seven bundled trails** in the new `trails.yml` (Cloud, Sparkle, Rainbow, Inferno, Angel, Void,
  VIP), usable without copying anything. `default-trail` picks what players see before they choose.
  The old `basic`, `sparkle` and `vip` ids keep working, so existing unlocks are preserved.
- **EzCountdown integration** (`integrations.ezcountdown`): when EzCountdown is installed the
  remaining flight time is shown with its displays as a private per-player countdown.

### Fixed

- **`flight.auto-fly-on-join` now also works when a player joins on the ground.** In 3.1.0 only
  players who joined while airborne started flying; grounded players still had to re-toggle flight.
  Players with remaining fly time now start flying immediately on join (not in Spectator mode).
- Equipping or buying a particle in the shop had no visible effect: the spawner ignored the
  player's selection, and owning any particle hid the default trail. Trails now render the
  player's selected trail.

### Changed

- Shop entries and `particle-definitions` moved from `particles.yml` to `trails.yml`;
  `particles.yml` only holds the fallback effects.
- Listings and documentation refreshed with new in-game screenshots and a section on running
  EzFlyTime next to CMI / Essentials (`commands.override-conflicts`).

## [3.1.0] - 2026-12-14

### Added

- **`flight.auto-fly-on-join` config option** (default: `false`) - players with remaining
  fly time who join while airborne start flying immediately instead of having to re-toggle flight.
- **`commands.override-conflicts` config option** (default: `false`) - takes over `/fly` and
  `/flytime` from other plugins (e.g. CMI, Essentials) once all plugins have loaded.

## [3.0.5] - 2026-12-14

### Changed

- Verified compatibility with Minecraft 26.4; added it to the server compatibility smoke-test matrix.
  The API baseline stays at 1.13 so older servers remain supported.

## [3.0.4] - 2026-08-05

### Added

- **`display.time-format` config option** - controls how `{time}` and `{duration}`
  are formatted in boss bars, action bars, commands, messages, and placeholders.
  Accepts a pattern string with tokens: `DD`/`D` (days), `HH`/`H` (hours),
  `MM`/`M` (minutes), `SS`/`S` (seconds). Examples: `HH:MM:SS`, `MM:SS`,
  `Dd HH:MM:SS`. The special values `compact` and `clock` are still supported
  for backward compatibility.
- **`/ezflytime info <player>` admin command** - shows a target player's remaining
  flight time, active voucher status (name and duration), flying state,
  unlimited-flight status, and per-session max-flight bypass state.
  Permission node: `ezflytime.info` (default: `op`).
- **`hide-voucher-nbt` config option** (default: `true`) - when enabled, voucher
  items no longer expose internal attribute modifiers or NBT metadata in the
  item tooltip.  Set `hide-voucher-nbt: false` in `config.yml` to restore the
  previous behaviour.
- **Multi-line message support** - configurable messages in `messages_*.yml` can
  now contain literal `\n` sequences to split a single message across multiple
  chat lines.  This is useful for longer notifications such as the update
  available message, which now displays version and download details on
  separate lines.
- **Action bar flight display** - optional `actionbar:` section in `config.yml`
  lets you show remaining flight time (and optional horizontal speed) above
  players' hotbars instead of, or alongside, the existing boss bar.  Enable
  with `actionbar.enabled: true` and customise the title and speed counter
  independently of the boss bar settings.  Supports the same placeholders
  as the boss bar: `{time}`, `{seconds}`, `{fuel}`, and `{speed}`.

### Changed

- **Voucher item flags now use the direct Bukkit API** - replaced the legacy
  reflection-based `addItemFlags` call with `ItemMeta.addItemFlags(ItemFlag…)`
  so voucher tooltips are hidden consistently across Spigot, Paper, and Purpur.

## [3.0.3] - 2026-05-24

### Changed

- **Split unlimited-flight disabled message** - Show a different message when a player disables flight while they have unlimited flight. Added the `flight-disabled-unlimited` message key and updated the command and teams subcommand to use it when appropriate.

## [3.0.2] - 2026-05-20

### Changed

- **[TeamsAPI](https://modrinth.com/plugin/teams-api) dependency bumped 1.8.0 → 2.0.0** - the 2.0.0 release adds
  `TeamRelation.MEMBER` and adjusts the default colours of `ALLY` and `TRUCE`.
  EzFlyTime does not use `TeamRelation`, so no code changes were required.

### Added

- **TeamsAPI integration smoke tests** - 112 parameterized tests across all
  compatible server software (Paper, Spigot, Purpur, Folia) and Minecraft
  versions (1.16.5 – 26.4) guard against regressions of the
  `NoClassDefFoundError` crash fixed in 3.0.1.

### Fixed

- **Spurious `particle-shop-gui.yml` save warning** - `StartupBootstrap` called
  `saveResource("particle-shop-gui.yml", false)` unconditionally on every startup,
  producing `Could not save … because … already exists` after the first run.
  The call was redundant: `ParticleShopGUI` already guards the same `saveResource`
  behind an existence check, so the `StartupBootstrap` call has been removed.

- **[TeamsAPI](https://modrinth.com/plugin/teams-api) soft-dependency crash** - `NoClassDefFoundError: com/skyblockexp/teamsapi/api/TeamsSubcommand`
  was thrown on startup whenever TeamsAPI was absent. Bukkit's class loader
  eagerly loads field-type classes in the same jar, so `FlySubcommand` (and
  transitively its `TeamsSubcommand` interface) was resolved the moment
  `TeamsIntegration` was instantiated, before any availability guard ran.
  The `flySubcommand` field is now typed as `Object`; all TeamsAPI references
  remain in method bodies and are resolved lazily at execution time.

## [3.0.1] - 2026-05-20

### Fixed

- **[TeamsAPI](https://modrinth.com/plugin/teams-api) soft-dependency crash** - `NoClassDefFoundError: com/skyblockexp/teamsapi/api/TeamsSubcommand`
  was thrown on startup whenever TeamsAPI was absent. The JVM's bytecode
  verifier resolves `FlySubcommand` (and transitively `TeamsSubcommand`) when
  `TeamsIntegration` is first class-loaded or its methods are first invoked —
  before any runtime `getPlugin("TeamsAPI")` guard inside the class can run.
  `StartupBootstrap` now guards the `new TeamsIntegration(…)` call behind a
  `getPlugin("TeamsAPI") != null` check so the class (and its TeamsAPI
  dependencies) are never loaded when TeamsAPI is absent. A `Throwable` catch
  around the block also handles servers where TeamsAPI is installed but at an
  incompatible API version.

### Added

- **`{time}` placeholder in `flight-disabled` message** - the remaining flight
  time is now substituted into `flight-disabled` messages (e.g.
  `&cFlight disabled. Remaining time: {time}.`). Updated all 8 bundled locales
  (en, nl, de, fr, es, ru, tr, zh) to include the placeholder by default.

---

## [3.0.0] - 2026-05-19

This release is a major overhaul of EzFlyTime.  Nearly every system has been
rewritten or significantly extended.  **Existing `config.yml` and message files
will need to be updated** - delete them and let the plugin regenerate defaults,
then re-apply your customisations.

### Added

- **TeamsAPI integration** (optional soft dependency) - integrates with
  [TeamsAPI](https://modrinth.com/plugin/teams-api) when the plugin is present:
  - Registers a `/f fly` subcommand in the team plugin's command tree so players
    can toggle EzFlyTime flight from within their team commands.
  - New `teams.claimed-chunks-only` config option (default `false`): when enabled,
    EzFlyTime-managed flight is restricted to the player's own team-claimed chunks.
    Entering an unclaimed or enemy chunk mid-flight automatically lands the player.
  - New `teams.enabled` config toggle to disable the integration entirely.
  - New permission `ezflytime.teams.fly.bypass` (default `false`): exempts a player
    from the claimed-chunks-only restriction.
  - New message keys: `teams-no-fly-unclaimed`, `teams-fly-zone-left`,
    `teams-not-in-team` (all 8 locales).
- **Timed flight system** - players now have a flight-time balance instead of
  unlimited flight.  The remaining time counts down live and is shown in a
  boss bar above the screen.
- **Physical flight vouchers** - voucher items are backed by Persistent Data
  Container (PDC) metadata and carry a unique identifier, making each item
  traceable and preventing duplication exploits.
- **In-game voucher shop GUI** - players open the shop with `/flytime` and
  purchase vouchers directly using Vault economy currency.  The GUI is fully
  configurable in `voucher-gui.yml` (title, slots, items, sounds, prices).
- **Configurable commands on voucher buy / use** - add `on-buy-commands` and
  `on-use-commands` to any voucher in `config.yml` to run console or player
  commands automatically.  Supports placeholders: `{player}`, `{voucher}`,
  `{voucher_name}`, `{duration_seconds}`, `{amount}`.
- **Particle trail shop** - players can unlock and equip particle effects
  during flight.  The shop and selection GUI are configured in
  `particle-shop-gui.yml` and `particles.yml`.
- **Auto-flight reward system** - grant flight time automatically on a timer.
  Rewards can be flat, permission-based (rank groups), or tied to mcMMO skill
  level thresholds.
- **Fuel display mode** - optionally show remaining flight as a percentage
  fuel bar instead of a time value (`display.flytime-mode: fuel`).
- **MySQL storage backend** - store flight-time data in a MySQL database for
  multi-server / BungeeCord setups alongside the default YAML backend.
- **PlaceholderAPI expansion** - use `%ezflytime_time%`, `%ezflytime_seconds%`,
  `%ezflytime_minutes%`, and `%ezflytime_fuel%` in any PlaceholderAPI-compatible
  plugin.
- **Multilingual messages** - built-in translations for English, Dutch, Spanish,
  French, Russian, Turkish, Chinese, and German.  Set `language:` in
  `config.yml` to switch instantly.
- **Tab-complete permission gating** - `/flyvoucher` tab completions now respect
  permissions: `give` is only suggested to players with `ezflytime.give`, and
  `buy` only to players with `ezflytime.buy`.
- **`/flytime top`** leaderboard command (permission `ezflytime.top`,
  default: true).
- **Per-session flight cap** - limit how long a single uninterrupted flight
  session can last (`max-single-flight-seconds`).  A per-player bypass
  permission is available.
- **Flight preservation across death** - optionally keep or clear a player's
  remaining flight time when they die (`preserve-on-death`).
- **Creative / Spectator bypass** - players in Creative or Spectator mode can
  be configured to fly freely without consuming time.
- **SpigotMC update checker** - notifies online operators/admins when a new
  version is available.  Configurable and can be disabled entirely.
- **bStats metrics** - anonymous usage statistics to help guide future
  development (opt-out supported via bStats global config).
- **GitHub Pages documentation** at <https://ez-plugins.github.io/EzFlyTime/>.

### Changed

- `/flytime` with no arguments now opens the voucher shop GUI for all players
  who have the `ezflytime.buy` permission (default: true).  Previously only
  server operators saw the shop; regular players received only a "remaining
  time" message.
- `ezflytime.buy` is now declared in `plugin.yml` with `default: true`, making
  the shop accessible to all players out of the box.  Restrict it via your
  permission manager if needed.
- `/fly` and `/flytime` no longer operate independently of each other - both
  draw from and update the same flight-time balance.
- Admin time-management commands (`give`, `set`, `remove`) no longer send a
  duplicate notification to the target player.  The command handler sends one
  message; `FlyTimeManager` is told `notify=false`.

### Fixed

- Modrinth release workflow now lists `vaultunlocked` instead of `vault` as an optional
  dependency; Vault has no Modrinth listing whereas
  [VaultUnlocked](https://modrinth.com/plugin/vaultunlocked) is the actively maintained fork.
- `plugin.yml` now includes both `Vault` and `VaultUnlocked` in `softdepend` so EzFlyTime
  loads correctly regardless of which economy provider is installed.
- `/flyvoucher` tab completions are now gated on sender permissions: `give` is only suggested
  to players with `ezflytime.give` and `buy` only to players with `ezflytime.buy`.
- Players without `ezflytime.buy` could never open the voucher shop GUI because
  the permission was used in code but not registered in `plugin.yml`, causing
  it to silently default to OP-only.
- Tab-complete for `/flyvoucher` suggested `give` and `buy` to every sender
  regardless of what they were actually allowed to do.
- Right-clicking a voucher during the 1-second anti-spam cooldown did not
  cancel the event, allowing the click to propagate to the server.
- Granting, setting, or removing flight time via admin commands sent two
  notifications to the target player (one from the command, one from
  `FlyTimeManager`).
