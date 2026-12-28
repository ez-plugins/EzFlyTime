---
title: trails.yml
parent: Configuration
nav_order: 3
---

Defines the flight trails players can pick and buy with `/flyparticles`. Located at
`plugins/EzFlyTime/trails.yml`. EzFlyTime ships seventeen ready-made trails, so nothing has to be
copied or downloaded: `basic` (free default), `sparkle`, `rainbow`, `inferno`, `angel`, `void`,
`vip`, `seraph`, `phoenix`, `galaxy`, `prism`, `sakura`, `frostbite`, `storm`,
`monarch`, `quantum` and `cyclone`.

If you are upgrading, your existing `trails.yml` is left untouched. Copy the trails you want from the
`trails.yml` inside the plugin jar.

---

## Structure

```yaml
default-trail: basic     # trail for players who did not pick one; "" = use particles.yml

trails:
  inferno:
    name: "&6Inferno"            # menu name, supports & colors
    material: BLAZE_POWDER       # menu icon
    description:
      - "&7Flames, smoke and lava sparks."
    price: 750                   # Vault price, 0 = free
    # permission: ezflytime.particles.inferno
    effects:
      flames:
        type: FLAME
        count: 10
        speed: 0.03
        offset: {x: 0.25, y: 0.2, z: 0.25}
      smoke:
        type: SMOKE_LARGE
        count: 2
```

Every entry under `effects` takes the same options as an effect in [`particles.yml`](particles)
(`type`, `count`, `speed`, `offset`, `min-speed`, `require-sprinting`, and `color` / `size` for
`REDSTONE` dust). A trail can have as many effects as you like.

## Shapes and animation

Add `shape` to an effect to draw it in an animated formation around the player:

| Shape | Looks like |
| :--- | :--- |
| `ring` | A circle around the waist |
| `halo` | A small circle above the head |
| `helix` | Strands spiralling upwards |
| `orbit` | Particles circling and bobbing |
| `wings` | Flapping wings that turn with the player |
| `vortex` | Three strands spinning in a funnel that widens upwards |
| `atom` | Particles on three tilted orbits |
| `butterfly` | Slowly beating butterfly wings that turn with the player |

| Key | Default | Meaning |
| :--- | :--- | :--- |
| `points` | `12` | Points in the shape (per wing for `wings`, at most 12, and `butterfly`, at most 20; otherwise at most 64) |
| `radius` | `1.0` | Circle radius, or wing size for `wings` and `butterfly` |
| `period` | `2000` | Milliseconds per turn, or per colour cycle for rainbow dust |
| `count` | `5` | Particles at **each** point, so keep it low |

Shaped effects are redrawn every other tick while the player flies, also when hovering. They work in
`trails.yml`. Shapes follow the player's feet and ignore `directional` and `spread`. `rainbow: true` cycles the
colour of dust (`REDSTONE`). `fallback` names the particle to use when the server does not have
`type`, for example `type: CHERRY_LEAVES` with `fallback: HEART`.

A shaped effect spawns `points x count` particles (twice that for `wings` and `butterfly`), which counts towards
`advanced.performance.max-particles-per-tick` in [`particles.yml`](particles) (40 by default). Once earlier effects reach that limit, the
remaining effects of the trail are skipped.

---

## Who can use a trail

A player can equip a trail when it is free, when they bought it in the menu, or when they have its
permission (`permission`, default `ezflytime.particles.<id>`). Players keep their purchases and their
selected trail across restarts. Existing unlocks of the old `basic`, `sparkle` and `vip` entries
keep working because the ids did not change.

## Adding your own trail

Copy a block, change the id, name and effects, then run `/ezflytime reload`. The menu grows
automatically, the layout and texts are in [`particle-shop-gui.yml`](particle-shop-gui).
