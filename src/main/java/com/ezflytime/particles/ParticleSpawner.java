package com.ezflytime.particles;

import com.ezflytime.EzFlyTimePlugin;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Random;
import java.util.UUID;

public class ParticleSpawner {
    private final EzFlyTimePlugin plugin;
    private final ParticleConfig cfg;
    private final ParticleTrailManager trailManager;
    private final TrailRegistry trails;
    private final Random random = new Random();
    private final Map<UUID, Double> lastSpeeds = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.Set<String> warnings = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final Map<UUID, Location> lastLocations = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<UUID, Long> lastLocationTimes = new java.util.concurrent.ConcurrentHashMap<>();

    public ParticleSpawner(EzFlyTimePlugin plugin, ParticleConfig cfg, ParticleTrailManager trailManager, TrailRegistry trails) {
        this.plugin = plugin;
        this.trails = trails;
        this.cfg = cfg;
        this.trailManager = trailManager;
    }

    public void spawnParticles(Player player) {
        if (!isEnabled()) return;

        String requiredPermission = cfg.getConfig().getString("permissions.required-permission", "");
        if (!requiredPermission.isEmpty() && !player.hasPermission(requiredPermission)) return;

        Location playerLocation = player.getLocation();
        Vector velocity = player.getVelocity();
        double speed = velocity.length();
        // Compute horizontal (XZ) speed from location deltas (more reliable while flying)
        double horizontalSpeed = 0.0;
        UUID playerId = player.getUniqueId();
        try {
            long now = System.currentTimeMillis();
            Location nowLoc = playerLocation;
            Location lastLoc = lastLocations.get(playerId);
            Long lastTime = lastLocationTimes.get(playerId);
            if (lastLoc != null && lastTime != null && now > lastTime) {
                double dx = nowLoc.getX() - lastLoc.getX();
                double dz = nowLoc.getZ() - lastLoc.getZ();
                double dist = Math.sqrt(dx * dx + dz * dz);
                long dt = now - lastTime; // ms
                if (dt > 0) {
                    horizontalSpeed = dist / (dt / 1000.0); // blocks per second
                }
            }
            lastLocations.put(playerId, nowLoc.clone());
            lastLocationTimes.put(playerId, now);
            lastSpeeds.put(playerId, horizontalSpeed);
        } catch (Throwable t) {
            horizontalSpeed = 0.0;
        }

        if (cfg.getConfig().getBoolean("advanced.only-when-moving", false)) {
            double minSpeed = cfg.getConfig().getDouble("advanced.min-speed", 0.05);
            if (horizontalSpeed < minSpeed) return;
        }

        addEnvironmentalEffects(player, playerLocation);
        playSounds(player, speed);

        double spawnDistance = cfg.getConfig().getDouble("advanced.spawn-distance", 0.0);
        double spread = cfg.getConfig().getDouble("advanced.spread", 0.7);
        int maxParticlesPerTick = cfg.getConfig().getInt("advanced.performance.max-particles-per-tick", 50);

        // look up the player's unlocked trails (if the manager is available)
        com.ezflytime.particles.UnlockedParticlesManager unlockedManager = plugin.getServiceRegistry() != null ? plugin.getServiceRegistry().getUnlockedParticlesManager() : null;
        int totalParticlesSpawned = 0;
        trailManager.updatePlayerTrails(player, playerLocation, cfg);

        // A selected / default trail from trails.yml wins; without one the legacy particles.yml
        // effects are used so existing configurations keep working.
        TrailRegistry.Trail trail = trails != null ? trails.resolveActive(player, unlockedManager) : null;
        if (trail != null) {
            for (String effectKey : trail.getEffects().getKeys(false)) {
                if (totalParticlesSpawned >= maxParticlesPerTick) break;
                ConfigurationSection effect = trail.getEffects().getConfigurationSection(effectKey);
                if (effect == null || isShaped(effect)) continue; // shapes run on their own timer
                if (!shouldSpawnEffect(player, effectKey, effect, true, horizontalSpeed, playerLocation.getY())) continue;
                totalParticlesSpawned += spawnParticleEffect(player, effect, playerLocation, velocity, spawnDistance, spread, horizontalSpeed);
            }
            return;
        }

        String[] effectKeys = {"primary", "secondary", "tertiary", "wing-trail", "speed-boost", "ground-effect", "sonic-boom", "magic-aura"};
        for (String effectKey : effectKeys) {
            if (totalParticlesSpawned >= maxParticlesPerTick) break;
            ConfigurationSection effect = cfg.getConfig().getConfigurationSection("particles." + effectKey);
            if (effect == null) continue;
            if (shouldSpawnEffect(player, effectKey, effect, effectKey.equals("primary"), horizontalSpeed, playerLocation.getY())) {
                totalParticlesSpawned += spawnParticleEffect(player, effect, playerLocation, velocity, spawnDistance, spread, horizontalSpeed);
                if (effect.getBoolean("trail.enabled", false)) {
                    trailManager.addToTrail(playerId, effectKey, playerLocation);
                }
            }
        }
    }

    /**
     * Draws the shaped effects of the player's trail. Called on a timer while flying, unlike
     * {@link #spawnParticles} which follows movement, so wings and halos stay while hovering.
     */
    public void spawnShapes(Player player) {
        if (trails == null || !isEnabled() || player.getGameMode() == org.bukkit.GameMode.SPECTATOR) return;
        String requiredPermission = cfg.getConfig().getString("permissions.required-permission", "");
        if (!requiredPermission.isEmpty() && !player.hasPermission(requiredPermission)) return;
        TrailRegistry.Trail trail = trails.resolveActive(player, plugin.getServiceRegistry() != null
                ? plugin.getServiceRegistry().getUnlockedParticlesManager() : null);
        if (trail == null) return;

        UUID playerId = player.getUniqueId();
        Long moved = lastLocationTimes.get(playerId);
        double speed = moved != null && System.currentTimeMillis() - moved < 250
                ? lastSpeeds.getOrDefault(playerId, 0.0) : 0.0;
        boolean onlyMoving = cfg.getConfig().getBoolean("advanced.only-when-moving", false);
        if (onlyMoving && speed < cfg.getConfig().getDouble("advanced.min-speed", 0.05)) return;

        Location location = player.getLocation();
        int limit = cfg.getConfig().getInt("advanced.performance.max-particles-per-tick", 50);
        int spawned = 0;
        for (String effectKey : trail.getEffects().getKeys(false)) {
            if (spawned >= limit) break;
            ConfigurationSection effect = trail.getEffects().getConfigurationSection(effectKey);
            if (effect == null || !isShaped(effect)
                    || !shouldSpawnEffect(player, effectKey, effect, true, speed, location.getY())) continue;
            spawned += spawnParticleEffect(player, effect, location, player.getVelocity(), 0.0, 0.0, speed);
        }
    }

    private static boolean isShaped(ConfigurationSection effect) {
        return ParticleShape.parse(effect.getString("shape", null)) != ParticleShape.POINT;
    }

    public boolean isEnabled() { return cfg.getConfig().getBoolean("enabled", true); }

    private void addEnvironmentalEffects(Player player, Location location) {
        World world = location.getWorld(); if (world == null) return;
        if (cfg.getConfig().getBoolean("advanced.environment.water-effect", true)) {
            Block block = location.getBlock();
            if (block.getType() == Material.WATER) world.spawnParticle(Particle.WATER_BUBBLE, location, 3, 0.5, 0.5, 0.5, 0.1);
        }
        if (cfg.getConfig().getBoolean("advanced.environment.lava-effect", true)) {
            Block block = location.getBlock();
            if (block.getType() == Material.LAVA) world.spawnParticle(Particle.FLAME, location, 5, 0.3, 0.3, 0.3, 0.05);
        }
        double height = location.getY();
        if (height > 150 && cfg.getConfig().getBoolean("advanced.environment.high-altitude-effect", true)) {
            world.spawnParticle(Particle.CLOUD, location, 2, 0.2, 0.2, 0.2, 0.01);
        }
    }

    private void playSounds(Player player, double speed) {
        if (!cfg.getConfig().getBoolean("sounds.enabled", true)) return;
        UUID playerId = player.getUniqueId();
        long currentTime = System.currentTimeMillis();
        if (speed >= 1.0) {
            Long lastBoom = (Long) null; // simplified: use plugin-level maps if needed
            int cooldown = cfg.getConfig().getInt("sounds.sonic-boom.cooldown", 5) * 1000;
            // simplified: always play for now
            playSound(player, "sonic-boom");
        }
        if (cfg.getConfig().getBoolean("sounds.ambient.enabled", false)) {
            playSound(player, "ambient");
        }
    }

    private void playSound(Player player, String soundKey) {
        try {
            String soundName = cfg.getConfig().getString("sounds." + soundKey + ".sound");
            if (soundName == null) return;
            Sound sound = Sound.valueOf(soundName.toUpperCase());
            float volume = (float) cfg.getConfig().getDouble("sounds." + soundKey + ".volume", 1.0);
            float pitch = (float) cfg.getConfig().getDouble("sounds." + soundKey + ".pitch", 1.0);
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Invalid sound: " + cfg.getConfig().getString("sounds." + soundKey + ".sound"));
        }
    }

    private boolean shouldSpawnEffect(Player player, String effectKey, ConfigurationSection effect, boolean enabledByDefault, double speed, double height) {
        if (!effect.getBoolean("enabled", enabledByDefault)) return false;

        // Optional: require the player to be sprinting for this effect
        if (effect.getBoolean("require-sprinting", false)) {
            // Some servers/flight modes do not set the player's sprint flag while flying.
            // Consider the player sprinting when either the sprint flag is set or their
            // horizontal velocity exceeds a configurable sprint detection threshold.
            double sprintDetect = cfg.getConfig().getDouble("advanced.sprint-threshold", 0.18);
            boolean movingFast = speed >= sprintDetect;
            if (!player.isSprinting() && !movingFast) {
                return false;
            }
        }
        if (effectKey.equals("speed-boost")) {
            String speedBoostPerm = cfg.getConfig().getString("permissions.speed-boost", "");
            if (!speedBoostPerm.isEmpty() && !player.hasPermission(speedBoostPerm)) return false;
        }
        if (speed < effect.getDouble("min-speed", 0.0)) return false;
        if (effectKey.equals("ground-effect") && height > effect.getDouble("max-height", 10.0)) return false;
        return true;
    }

    private int spawnParticleEffect(Player player, ConfigurationSection effect, Location location, Vector velocity, double spawnDistance, double spread, double speed) {
        Particle particleType = resolveType(effect);
        if (particleType == null) return 0;

        int baseCount = effect.getInt("count", 5);
        double baseSpeed = effect.getDouble("speed", 0.1);
        boolean speedResponsive = effect.getBoolean("speed-responsive", false);
        int count = baseCount;
        if (speedResponsive && speed > 0.1) count = (int) Math.min(baseCount * 2, baseCount * (1 + speed * 5));

        // If player is sprinting (by speed) and a sprint-specific particle type is configured, use it
        double sprintDetect = cfg.getConfig().getDouble("advanced.sprint-threshold", 0.18);
        if (speed >= sprintDetect) {
            String sprintType = effect.getString("sprint-type", null);
            if (sprintType != null && !sprintType.isEmpty()) {
                Particle sprintParticle = ParticleTypes.resolve(sprintType);
                if (sprintParticle != null && ParticleTypes.isSupported(sprintParticle)) {
                    particleType = sprintParticle;
                } else {
                    warnOnce("Invalid sprint-type for particles." + effect.getName() + ": " + sprintType + ". Using default type.");
                }
            }
        }

        ParticleShape shape = ParticleShape.parse(effect.getString("shape", null));
        if (shape != ParticleShape.POINT) {
            return spawnShape(player, effect, particleType, shape, location, count, baseSpeed);
        }

        // Debug information for spawn (helps identify unexpected white smoke fallbacks)
        double effectSpread = effect.getDouble("spread", spread);
        plugin.debug(String.format("Spawning particle effect '%s' type=%s count=%d speed=%s sprintDetect=%.2f spread=%s", effect.getName(), particleType.name(), count, baseSpeed, sprintDetect, effectSpread));

        double offsetX = effect.getDouble("offset.x", 0.5);
        double offsetY = effect.getDouble("offset.y", 0.0);
        double offsetZ = effect.getDouble("offset.z", 0.5);

        boolean directional = effect.getBoolean("directional", false);
        Location spawnLocation = location.clone();
        if (directional && speed > 0.1) {
            // prefer movement direction from velocity when available, otherwise use player facing
            Vector direction;
            if (velocity.length() > 0.1) {
                direction = velocity.clone().normalize();
            } else {
                direction = player.getLocation().getDirection().clone().normalize();
            }
            if (effect.getName().equals("wing-trail")) direction.multiply(-1);
            spawnLocation.add(direction.multiply(spawnDistance > 0 ? spawnDistance : 0.5));
        } else if (spawnDistance > 0) {
            Vector direction = velocity.clone().normalize().multiply(-spawnDistance);
            spawnLocation.add(direction);
        }

        if (effectSpread > 0) spawnLocation.add((random.nextDouble() - 0.5) * effectSpread, (random.nextDouble() - 0.5) * effectSpread, (random.nextDouble() - 0.5) * effectSpread);

        spawn(player, effect, particleType, spawnLocation, count, offsetX, offsetY, offsetZ, baseSpeed);

        return count;
    }

    private int spawnShape(Player player, ConfigurationSection effect, Particle particleType, ParticleShape shape,
                           Location location, int count, double speed) {
        double offsetX = effect.getDouble("offset.x", 0.0);
        double offsetY = effect.getDouble("offset.y", 0.0);
        double offsetZ = effect.getDouble("offset.z", 0.0);
        List<Vector> points = shape.offsets(effect.getInt("points", 12), effect.getDouble("radius", 1.0),
                effect.getLong("period", 2000L), location.getYaw(), System.currentTimeMillis());
        for (Vector point : points) {
            spawn(player, effect, particleType, location.clone().add(point), count, offsetX, offsetY, offsetZ, speed);
        }
        return points.size() * count;
    }

    private void spawn(Player player, ConfigurationSection effect, Particle particleType, Location location,
                       int count, double offsetX, double offsetY, double offsetZ, double speed) {
        if (particleType.getDataType() == Particle.DustOptions.class) {
            float size = (float) effect.getDouble("size", 1.0);
            Particle.DustOptions dust = new Particle.DustOptions(dustColor(effect), size);
            player.getWorld().spawnParticle(particleType, location, count, offsetX, offsetY, offsetZ, speed, dust);
        } else {
            player.getWorld().spawnParticle(particleType, location, count, offsetX, offsetY, offsetZ, speed);
        }
    }

    private Color dustColor(ConfigurationSection effect) {
        if (effect.getBoolean("rainbow", false)) {
            long period = Math.max(1L, effect.getLong("period", 2000L));
            float hue = (System.currentTimeMillis() % period) / (float) period;
            return Color.fromRGB(java.awt.Color.HSBtoRGB(hue, 1.0f, 1.0f) & 0xFFFFFF);
        }
        return Color.fromRGB(effect.getInt("color.red", 255), effect.getInt("color.green", 100),
                effect.getInt("color.blue", 0));
    }

    /**
     * The effect's particle, else its {@code fallback} (for particles newer than the server).
     * Returns {@code null}, so the effect is skipped, when a fallback was given but neither works.
     */
    private Particle resolveType(ConfigurationSection effect) {
        String name = effect.getString("type", "FLAME");
        Particle particle = ParticleTypes.resolve(name);
        if (particle != null && ParticleTypes.isSupported(particle)) return particle;

        String fallback = effect.getString("fallback", null);
        if (fallback == null) {
            warnOnce("Invalid particle type: " + name + ". Using FLAME.");
            return Particle.FLAME;
        }
        particle = ParticleTypes.resolve(fallback);
        if (particle != null && ParticleTypes.isSupported(particle)) return particle;
        warnOnce("Particle " + name + " and its fallback " + fallback + " are not available on this server.");
        return null;
    }

    private void warnOnce(String message) {
        if (warnings.add(message)) plugin.getLogger().warning(message);
    }

    public void playStartFlyingSound(Player player) {
        if (cfg.getConfig().getBoolean("sounds.enabled", true)) playSound(player, "start-flying");
    }

    public void clearPlayerTrails(UUID playerId) { trailManager.clearPlayerTrails(playerId); }
}
