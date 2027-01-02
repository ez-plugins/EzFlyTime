package com.ezflytime.util;

import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.function.Consumer;

/** Bridges Folia schedulers without linking newer Paper classes on older Bukkit servers. */
public final class ServerScheduler {
    private ServerScheduler() {}
    private static final boolean FOLIA = detectFolia();

    public interface Task { void cancel(); }

    public static boolean isFolia() {
        return FOLIA;
    }

    private static boolean detectFolia() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer", false,
                    ServerScheduler.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError ignored) {
            return false;
        }
    }

    public static void async(Plugin plugin, Runnable action) {
        if (!isFolia()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, action);
            return;
        }
        try {
            Object scheduler = Server.class.getMethod("getAsyncScheduler").invoke(Bukkit.getServer());
            Consumer<Object> callback = ignored -> action.run();
            invoke("io.papermc.paper.threadedregions.scheduler.AsyncScheduler", scheduler,
                    "runNow", new Class<?>[]{Plugin.class, Consumer.class}, plugin, callback);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot access async scheduler", e);
        }
    }

    /** Runs off the server thread after a delay in ticks. */
    public static void asyncLater(Plugin plugin, Runnable action, long delayTicks) {
        if (!isFolia()) {
            Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, action, delayTicks);
            return;
        }
        try {
            Object scheduler = Server.class.getMethod("getAsyncScheduler").invoke(Bukkit.getServer());
            Consumer<Object> callback = ignored -> action.run();
            invoke("io.papermc.paper.threadedregions.scheduler.AsyncScheduler", scheduler, "runDelayed",
                    new Class<?>[]{Plugin.class, Consumer.class, long.class, java.util.concurrent.TimeUnit.class},
                    plugin, callback, delayTicks * 50L, java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot access async scheduler", e);
        }
    }

    private static Object invoke(String type, Object receiver, String method, Class<?>[] types, Object... args) {
        try {
            return Class.forName(type).getMethod(method, types).invoke(receiver, args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Folia scheduler API unavailable: " + method, e);
        }
    }

    private static Object global() {
        try {
            Method method = Server.class.getMethod("getGlobalRegionScheduler");
            return method.invoke(Bukkit.getServer());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot access global scheduler", e);
        }
    }

    private static Task wrap(Object task) {
        return () -> invoke("io.papermc.paper.threadedregions.scheduler.ScheduledTask", task,
                "cancel", new Class<?>[0]);
    }

    public static Task repeat(Plugin plugin, Runnable action, long delay, long period) {
        if (!isFolia()) {
            var task = Bukkit.getScheduler().runTaskTimer(plugin, action, delay, period);
            return task::cancel;
        }
        Consumer<Object> callback = ignored -> action.run();
        return wrap(invoke("io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler",
                global(), "runAtFixedRate", new Class<?>[]{Plugin.class, Consumer.class, long.class, long.class},
                plugin, callback, Math.max(1, delay), Math.max(1, period)));
    }

    /** Run on the entity's owning region, following it across teleports. */
    public static void entity(Plugin plugin, Entity entity, Runnable action) {
        if (!isFolia()) {
            action.run();
            return;
        }
        delayedEntity(plugin, entity, action);
    }

    public static void message(Plugin plugin, CommandSender sender, String message) {
        if (isFolia() && sender instanceof Player player) {
            entity(plugin, player, () -> player.sendMessage(message));
        } else {
            sender.sendMessage(message);
        }
    }

    public static void consoleCommand(Plugin plugin, CommandSender console, String command) {
        Runnable dispatch = () -> plugin.getServer().dispatchCommand(console, command);
        if (isFolia()) globalNext(plugin, dispatch);
        else dispatch.run();
    }

    /** Always defer until the next tick, including on Bukkit. */
    public static void delayedEntity(Plugin plugin, Entity entity, Runnable action) {
        if (!isFolia()) {
            Bukkit.getScheduler().runTask(plugin, action);
            return;
        }
        try {
            Object scheduler = Entity.class.getMethod("getScheduler").invoke(entity);
            Consumer<Object> callback = ignored -> action.run();
            invoke("io.papermc.paper.threadedregions.scheduler.EntityScheduler", scheduler, "run",
                    new Class<?>[]{Plugin.class, Consumer.class, Runnable.class}, plugin, callback, null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot access entity scheduler", e);
        }
    }

    public static void globalNext(Plugin plugin, Runnable action) {
        if (!isFolia()) {
            Bukkit.getScheduler().runTask(plugin, action);
            return;
        }
        Consumer<Object> callback = ignored -> action.run();
        invoke("io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler", global(), "run",
                new Class<?>[]{Plugin.class, Consumer.class}, plugin, callback);
    }
}
