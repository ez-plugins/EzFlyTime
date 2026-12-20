---
title: particle-shop-gui.yml
parent: Configuration
nav_order: 4
---

Look and texts of the trail menu opened by `/flyparticles` (also `/flyparticles shop`). Located
at `plugins/EzFlyTime/particle-shop-gui.yml`. The trails themselves, their icons and prices come
from [`trails.yml`](trails).

One menu does everything: players see all trails, buy the ones they like and equip or unequip
them with a click. The menu sizes itself to the number of trails, shows the player's balance,
marks the equipped trail with an enchantment glint and tells players what they are missing when a
trail is too expensive.

---

## Settings

| Key | Description |
| :--- | :--- |
| `title` | Inventory title, supports `&` colors. |
| `filler` | Material that fills empty slots. `""` leaves them empty. |
| `lore.*` | Lines added under a trail: price, free, status (equipped / unlocked / locked) and the click hint. `{price}` and `{missing}` are replaced. |
| `buttons.balance` | Shows the player's balance (`{balance}`). Needs an economy plugin. |
| `buttons.remove` | Turns the trail off. |
| `buttons.close` | Closes the menu. |
| `sounds.*` | Sound names for open, success, fail and equip. Empty = silent. |
