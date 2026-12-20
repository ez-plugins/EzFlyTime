---
title: EzCountdown
parent: Integrations
---

[EzCountdown](https://modrinth.com/plugin/ezcountdown) is a countdown plugin with boss bar,
action bar, title and scoreboard displays. When it is installed, EzFlyTime shows the remaining
flight time with EzCountdown instead of its own boss bar.

- Every flight session becomes a private, per-player countdown that only the flying player sees.
- It is removed when the player lands, logs out or the flight time changes, and restarted with the
  new time, so vouchers and `/flytime add` are reflected immediately.
- EzCountdown's `end-message` announces that the flight time ran out.
- Nothing changes for players with unlimited flight or the bypass permission.
- Without EzCountdown nothing changes, the built-in boss bar is used.

```yaml
integrations:
  ezcountdown:
    enabled: true
    displays: [BOSS_BAR]        # BOSS_BAR, ACTION_BAR, TITLE, SCOREBOARD, CHAT
    hide-own-bossbar: true      # hide EzFlyTime's boss bar while EzCountdown draws one
    format: "<gold>Flight time</gold> <aqua>{formatted}</aqua>"
    end-message: "<red>Your flight time has run out.</red>"
```

Tip: keep the speed meter by enabling `actionbar.speed-counter` in `config.yml` and letting
EzCountdown draw the boss bar with the remaining time.

EzFlyTime talks to EzCountdown through its public API (no extra download or dependency). Requires
EzCountdown 2.1.0 or newer.
