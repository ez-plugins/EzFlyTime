---
title: Configuration
nav_order: 8
has_children: true
---

EzFlyTime splits its configuration across focused files for maintainability.
All files are generated with defaults on first server start and live under
`plugins/EzFlyTime/`.

| File | Purpose |
| :--- | :--- |
| [`config.yml`](config) | Core settings: language, storage, flight, rewards, boss bar, vouchers |
| [`particles.yml`](particles) | Particle trail definitions and speed thresholds |
| [`trails.yml`](trails) | Flight trails: ready-made, purchasable particle sets |
| [`particle-shop-gui.yml`](particle-shop-gui) | Look and texts of the trail menu |
| [`voucher-gui.yml`](voucher-gui) | Voucher shop GUI slot layout and purchase settings |
| [`mcmmo.yml`](mcmmo) | mcMMO skill-level reward tiers |
| `messages/<lang>.yml` | Translated message strings (see [Messages](../messages-localization)) |
