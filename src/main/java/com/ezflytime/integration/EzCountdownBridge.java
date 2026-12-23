package com.ezflytime.integration;

import com.ezflytime.EzFlyTimePlugin;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Optional EzCountdown integration: shows a player's remaining flight time with EzCountdown's
 * displays (boss bar, action bar, title, scoreboard) instead of EzFlyTime's own boss bar.
 *
 * <p>Every flight session becomes an ephemeral, per-player EzCountdown notification that is
 * removed again when the player lands or the time changes. EzCountdown is reached through its
 * public API with reflection, so EzFlyTime has no hard dependency on it.</p>
 */
public class EzCountdownBridge implements Listener {

    /** Tolerated difference (seconds) between EzCountdown's clock and EzFlyTime's before restarting. */
    private static final int DRIFT_TOLERANCE_SECONDS = 3;

    private static final class Session {
        final String countdownName;
        final long endsAtMillis;

        Session(String countdownName, long endsAtMillis) {
            this.countdownName = countdownName;
            this.endsAtMillis = endsAtMillis;
        }
    }

    private final EzFlyTimePlugin plugin;
    private final Map<UUID, Session> sessions = new java.util.concurrent.ConcurrentHashMap<>();

    private Object api;
    private Method sendNotification;
    private Method deleteCountdown;
    private Method builderFactory;
    private Class<?> displayTypeClass;
    private boolean hideOwnBossBar;
    private List<String> displays = List.of("BOSS_BAR");
    private String format;
    private String endMessage;
    private boolean available;

    public EzCountdownBridge(EzFlyTimePlugin plugin) {
        this.plugin = plugin;
        reload();
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    /** Reads the {@code integrations.ezcountdown} settings and looks for the EzCountdown API. */
    public final void reload() {
        stopAll();
        available = false;
        ConfigurationSection cfg = plugin.getConfig().getConfigurationSection("integrations.ezcountdown");
        if (cfg == null || !cfg.getBoolean("enabled", true)) return;

        org.bukkit.plugin.Plugin ezCountdown = Bukkit.getPluginManager().getPlugin("EzCountdown");
        if (ezCountdown == null || !ezCountdown.isEnabled()) return;

        try {
            ClassLoader loader = ezCountdown.getClass().getClassLoader();
            Class<?> apiClass = loader.loadClass("com.skyblockexp.ezcountdown.api.EzCountdownApi");
            org.bukkit.plugin.RegisteredServiceProvider<?> provider = Bukkit.getServicesManager().getRegistration(apiClass);
            if (provider == null) {
                plugin.getLogger().warning("EzCountdown is installed but its API is not registered; using the built-in boss bar.");
                return;
            }
            Class<?> notification = loader.loadClass("com.skyblockexp.ezcountdown.api.model.Notification");
            displayTypeClass = loader.loadClass("com.skyblockexp.ezcountdown.display.DisplayType");
            api = provider.getProvider();
            sendNotification = apiClass.getMethod("sendNotification", notification, Collection.class);
            deleteCountdown = apiClass.getMethod("deleteCountdown", String.class);
            builderFactory = notification.getMethod("builder");
        } catch (ReflectiveOperationException | LinkageError e) {
            plugin.getLogger().warning("Could not hook into EzCountdown (" + e + "); using the built-in boss bar.");
            return;
        }

        displays = new ArrayList<>(cfg.getStringList("displays"));
        if (displays.isEmpty()) displays = List.of("BOSS_BAR");
        format = cfg.getString("format", "<gold>Flight time</gold> <aqua>{formatted}</aqua>");
        endMessage = cfg.getString("end-message", "<red>Your flight time has run out.</red>");
        hideOwnBossBar = cfg.getBoolean("hide-own-bossbar", true) && displays.stream().anyMatch("BOSS_BAR"::equalsIgnoreCase);
        available = true;
        plugin.getLogger().info("EzCountdown found: flight time is shown with EzCountdown displays " + displays + ".");
    }

    public boolean isAvailable() {
        return available;
    }

    /** True when EzFlyTime should not draw its own boss bar because EzCountdown draws one. */
    public boolean replacesBossBar() {
        return available && hideOwnBossBar;
    }

    /**
     * Makes sure a countdown of {@code remainingSeconds} runs for this player. Called often, so
     * it only restarts the countdown when it drifted from EzFlyTime's own clock.
     *
     * @return true when EzCountdown is now displaying the player's flight time
     */
    public boolean show(Player player, int remainingSeconds) {
        if (!available || remainingSeconds <= 0) {
            hide(player.getUniqueId());
            return false;
        }
        UUID uuid = player.getUniqueId();
        Session current = sessions.get(uuid);
        if (current != null) {
            long expected = (current.endsAtMillis - System.currentTimeMillis()) / 1000L;
            if (Math.abs(expected - remainingSeconds) <= DRIFT_TOLERANCE_SECONDS) return true;
            hide(uuid);
        }
        try {
            Object builder = builderFactory.invoke(null);
            Class<?> builderClass = builder.getClass();
            builderClass.getMethod("duration", long.class).invoke(builder, (long) remainingSeconds);
            builderClass.getMethod("displays", EnumSet.class).invoke(builder, displayTypes());
            builderClass.getMethod("message", String.class).invoke(builder, format);
            builderClass.getMethod("endMessage", String.class).invoke(builder, endMessage);
            Object notification = builderClass.getMethod("build").invoke(builder);

            Object result = sendNotification.invoke(api, notification, List.of(player));
            Optional<?> name = (Optional<?>) result;
            if (name.isEmpty()) return false;
            sessions.put(uuid, new Session((String) name.get(), System.currentTimeMillis() + remainingSeconds * 1000L));
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            plugin.getLogger().warning("EzCountdown integration failed (" + e + "); falling back to the built-in boss bar.");
            available = false;
            return false;
        }
    }

    /** Removes the player's flight countdown, if any. */
    public void hide(UUID uuid) {
        Session session = sessions.remove(uuid);
        if (session == null || !available) return;
        try {
            deleteCountdown.invoke(api, session.countdownName);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // the countdown already ended on its own
        }
    }

    public void stopAll() {
        for (UUID uuid : new ArrayList<>(sessions.keySet())) hide(uuid);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private EnumSet displayTypes() {
        EnumSet set = EnumSet.noneOf((Class) displayTypeClass);
        for (String name : displays) {
            try {
                set.add(Enum.valueOf((Class) displayTypeClass, name.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("integrations.ezcountdown.displays: unknown display '" + name + "'.");
            }
        }
        return set;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        hide(event.getPlayer().getUniqueId());
    }
}
