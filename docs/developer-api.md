---
title: Developer API
nav_order: 10
---

Other plugins can read and change flight time through a Bukkit service, and react to changes with
events.

## Depend on EzFlyTime

Compile against the EzFlyTime jar (do not shade it) and declare the dependency in `plugin.yml`:

```yaml
softdepend: [EzFlyTime]
```

## The service

```java
RegisteredServiceProvider<EzFlyTimeAPI> provider =
        Bukkit.getServicesManager().getRegistration(EzFlyTimeAPI.class);
if (provider != null) {
    EzFlyTimeAPI api = provider.getProvider();
    api.addTime(player, 300);
}
```

| Method | Description |
| :--- | :--- |
| `getRemainingSeconds(UUID)` | Stored flight time, or `0`. |
| `isManagedFlight(Player)` | Whether EzFlyTime is providing the player's flight. |
| `addTime(Player, int)` | Add seconds. Returns `false` if a listener blocked it. |
| `removeTime(Player, int)` | Remove seconds, stopping at zero. Returns `false` if nothing changed. |
| `setTime(Player, int)` | Replace the balance. Returns `false` if a listener blocked it. |

Call methods that take a `Player` on the main thread, or on the player's region thread on Folia.
API calls send the player no chat message.

## Events

All events are in `com.ezflytime.api.event` and fire on the player's thread.

| Event | When | Can cancel |
| :--- | :--- | :--- |
| `FlyTimeChangeEvent` | Before time is granted, set or removed. Not for the countdown. | Yes |
| `FlyTimeExpireEvent` | A balance has reached zero, before the flight ends. | No |
| `VoucherRedeemEvent` | Before a voucher is used. Cancelling keeps the voucher. | Yes |

`FlyTimeChangeEvent` has `getOldSeconds()`, `getNewSeconds()`, `setNewSeconds(int)` and `getCause()`
(`VOUCHER`, `ADMIN_COMMAND`, `AUTO_REWARD`, `API` or `OTHER`). A voucher redemption fires
`VoucherRedeemEvent` and then `FlyTimeChangeEvent`; blocking either one keeps the voucher.

```java
@EventHandler
public void onFlyTimeChange(FlyTimeChangeEvent event) {
    // Double periodic rewards for VIPs.
    if (event.getCause() == FlyTimeCause.AUTO_REWARD && event.getPlayer().hasPermission("myplugin.vip")) {
        int added = event.getNewSeconds() - event.getOldSeconds();
        event.setNewSeconds(event.getNewSeconds() + added);
    }
}

@EventHandler
public void onExpire(FlyTimeExpireEvent event) {
    // Adding time here keeps the player in the air.
    if (hasSeasonPass(event.getPlayer())) {
        api.addTime(event.getPlayer(), 60);
    }
}
```
