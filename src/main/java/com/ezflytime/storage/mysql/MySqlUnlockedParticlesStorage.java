package com.ezflytime.storage.mysql;

import com.ezflytime.EzFlyTimePlugin;
import com.ezflytime.storage.SharedUnlockedParticlesStorage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.*;

public class MySqlUnlockedParticlesStorage implements SharedUnlockedParticlesStorage {

    private final EzFlyTimePlugin plugin;
    private final MySqlConnectionFactory connectionFactory;
    private final String tableName;
    private final String autoEquipTable;
    private final String equippedTable;
    // What this server last read or wrote, per player; only differences from it are saved.
    private final Map<String, Set<String>> knownUnlocked = new HashMap<>();
    private final Map<String, Boolean> knownAutoEquip = new HashMap<>();
    private final Map<String, Set<String>> knownEquipped = new HashMap<>();

    public MySqlUnlockedParticlesStorage(EzFlyTimePlugin plugin, MySqlConnectionFactory connectionFactory, String tablePrefix) {
        this.plugin = plugin;
        this.connectionFactory = connectionFactory;
        this.tableName = tablePrefix + "unlocked_particles";
        this.autoEquipTable = tablePrefix + "unlocked_particles_auto_equip";
        this.equippedTable = tablePrefix + "unlocked_particles_equipped";
        createTables();
    }

    private void createTables() {
        String sql = "CREATE TABLE IF NOT EXISTS " + tableName + " (player_uuid VARCHAR(36), particle_id VARCHAR(255), PRIMARY KEY (player_uuid, particle_id))";
        String sql2 = "CREATE TABLE IF NOT EXISTS " + autoEquipTable + " (player_uuid VARCHAR(36) PRIMARY KEY, auto_equip BOOLEAN)";
        String sql3 = "CREATE TABLE IF NOT EXISTS " + equippedTable + " (player_uuid VARCHAR(36), particle_id VARCHAR(255), PRIMARY KEY (player_uuid, particle_id))";
        try (Connection connection = connectionFactory.getConnection(); Statement stmt = connection.createStatement()) {
            stmt.execute(sql);
            stmt.execute(sql2);
            stmt.execute(sql3);
        } catch (SQLException e) {
            plugin.getLogger().severe("Could not create unlocked particles tables: " + e.getMessage());
        }
    }

    @Override
    public Map<String, Set<String>> loadUnlockedParticles() {
        Map<String, Set<String>> result = new HashMap<>();
        String sql = "SELECT player_uuid, particle_id FROM " + tableName;
        try (Connection connection = connectionFactory.getConnection(); PreparedStatement ps = connection.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String uuid = rs.getString("player_uuid");
                String pid = rs.getString("particle_id");
                result.computeIfAbsent(uuid, k -> new HashSet<>()).add(pid);
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Could not load unlocked particles from MySQL: " + e.getMessage());
        }
        synchronized (this) {
            result.forEach((uuid, ids) -> knownUnlocked.put(uuid, new HashSet<>(ids)));
        }
        return result;
    }

    @Override
    public synchronized void saveUnlockedParticles(Map<String, Set<String>> unlockedParticles) {
        Set<String> changed = changedPlayers(unlockedParticles, knownUnlocked);
        if (changed.isEmpty()) {
            return;
        }
        String addSql = "INSERT IGNORE INTO " + tableName + " (player_uuid, particle_id) VALUES (?, ?)";
        String removeSql = "DELETE FROM " + tableName + " WHERE player_uuid = ? AND particle_id = ?";
        try {
            inTransaction(connection -> {
                try (PreparedStatement add = connection.prepareStatement(addSql);
                     PreparedStatement remove = connection.prepareStatement(removeSql)) {
                    for (String uuid : changed) {
                        Set<String> local = unlockedParticles.getOrDefault(uuid, Set.of());
                        Set<String> known = knownUnlocked.getOrDefault(uuid, Set.of());
                        for (String id : local) {
                            if (!known.contains(id)) {
                                add.setString(1, uuid);
                                add.setString(2, id);
                                add.executeUpdate();
                            }
                        }
                        for (String id : known) {
                            if (!local.contains(id)) {
                                remove.setString(1, uuid);
                                remove.setString(2, id);
                                remove.executeUpdate();
                            }
                        }
                    }
                }
            });
            changed.forEach(uuid ->
                    knownUnlocked.put(uuid, new HashSet<>(unlockedParticles.getOrDefault(uuid, Set.of()))));
        } catch (SQLException e) {
            plugin.getLogger().severe("Could not save unlocked particles to MySQL: " + e.getMessage());
        }
    }

    @Override
    public Map<String, Boolean> loadAutoEquipSettings() {
        Map<String, Boolean> result = new HashMap<>();
        String sql = "SELECT player_uuid, auto_equip FROM " + autoEquipTable;
        try (Connection connection = connectionFactory.getConnection(); PreparedStatement ps = connection.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.put(rs.getString("player_uuid"), rs.getBoolean("auto_equip"));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Could not load auto-equip settings from MySQL: " + e.getMessage());
        }
        synchronized (this) {
            knownAutoEquip.putAll(result);
        }
        return result;
    }

    @Override
    public synchronized void saveAutoEquipSettings(Map<String, Boolean> settings) {
        Map<String, Boolean> changed = new TreeMap<>();
        settings.forEach((uuid, value) -> {
            if (!value.equals(knownAutoEquip.get(uuid))) {
                changed.put(uuid, value);
            }
        });
        if (changed.isEmpty()) {
            return;
        }
        String sql = "INSERT INTO " + autoEquipTable + " (player_uuid, auto_equip) VALUES (?, ?) " +
                "ON DUPLICATE KEY UPDATE auto_equip = ?";
        try {
            inTransaction(connection -> {
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    for (Map.Entry<String, Boolean> entry : changed.entrySet()) {
                        statement.setString(1, entry.getKey());
                        statement.setBoolean(2, entry.getValue());
                        statement.setBoolean(3, entry.getValue());
                        statement.executeUpdate();
                    }
                }
            });
            knownAutoEquip.putAll(changed);
        } catch (SQLException e) {
            plugin.getLogger().severe("Could not save auto-equip settings to MySQL: " + e.getMessage());
        }
    }

    @Override
    public Map<String, Set<String>> loadEquippedParticles() {
        Map<String, Set<String>> result = new HashMap<>();
        String sql = "SELECT player_uuid, particle_id FROM " + equippedTable;
        try (Connection connection = connectionFactory.getConnection(); PreparedStatement ps = connection.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String uuid = rs.getString("player_uuid");
                String pid = rs.getString("particle_id");
                result.computeIfAbsent(uuid, k -> new HashSet<>()).add(pid);
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Could not load equipped particles from MySQL: " + e.getMessage());
        }
        synchronized (this) {
            result.forEach((uuid, ids) -> knownEquipped.put(uuid, new HashSet<>(ids)));
        }
        return result;
    }

    @Override
    public synchronized void saveEquippedParticles(Map<String, Set<String>> equippedParticles) {
        Set<String> changed = changedPlayers(equippedParticles, knownEquipped);
        if (changed.isEmpty()) {
            return;
        }
        String deleteSql = "DELETE FROM " + equippedTable + " WHERE player_uuid = ?";
        String insertSql = "INSERT IGNORE INTO " + equippedTable + " (player_uuid, particle_id) VALUES (?, ?)";
        try {
            inTransaction(connection -> {
                try (PreparedStatement delete = connection.prepareStatement(deleteSql);
                     PreparedStatement insert = connection.prepareStatement(insertSql)) {
                    for (String uuid : changed) {
                        delete.setString(1, uuid);
                        delete.executeUpdate();
                        for (String id : equippedParticles.getOrDefault(uuid, Set.of())) {
                            insert.setString(1, uuid);
                            insert.setString(2, id);
                            insert.executeUpdate();
                        }
                    }
                }
            });
            changed.forEach(uuid ->
                    knownEquipped.put(uuid, new HashSet<>(equippedParticles.getOrDefault(uuid, Set.of()))));
        } catch (SQLException e) {
            plugin.getLogger().severe("Could not save equipped particles to MySQL: " + e.getMessage());
        }
    }

    @Override
    public PlayerTrails loadPlayer(String playerId) {
        try (Connection connection = connectionFactory.getConnection()) {
            Set<String> unlocked = readIds(connection, tableName, playerId);
            Boolean autoEquip = null;
            String sql = "SELECT auto_equip FROM " + autoEquipTable + " WHERE player_uuid = ?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, playerId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (resultSet.next()) {
                        autoEquip = resultSet.getBoolean("auto_equip");
                    }
                }
            }
            return new PlayerTrails(unlocked, autoEquip, readIds(connection, equippedTable, playerId));
        } catch (SQLException e) {
            plugin.getLogger().severe("Could not load a player's trails from MySQL: " + e.getMessage());
            return null;
        }
    }

    @Override
    public synchronized boolean hasUnsavedChanges(String playerId, PlayerTrails local) {
        return !local.unlocked().equals(knownUnlocked.getOrDefault(playerId, Set.of()))
                || !local.equipped().equals(knownEquipped.getOrDefault(playerId, Set.of()))
                || (local.autoEquip() != null && !local.autoEquip().equals(knownAutoEquip.get(playerId)));
    }

    @Override
    public synchronized void accept(String playerId, PlayerTrails stored) {
        knownUnlocked.put(playerId, new HashSet<>(stored.unlocked()));
        knownEquipped.put(playerId, new HashSet<>(stored.equipped()));
        if (stored.autoEquip() != null) {
            knownAutoEquip.put(playerId, stored.autoEquip());
        }
    }

    private Set<String> readIds(Connection connection, String table, String playerId) throws SQLException {
        Set<String> ids = new HashSet<>();
        String sql = "SELECT particle_id FROM " + table + " WHERE player_uuid = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, playerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    ids.add(resultSet.getString("particle_id"));
                }
            }
        }
        return ids;
    }

    private static Set<String> changedPlayers(Map<String, Set<String>> local, Map<String, Set<String>> known) {
        Set<String> players = new TreeSet<>(local.keySet());
        players.addAll(known.keySet());
        players.removeIf(uuid -> local.getOrDefault(uuid, Set.of()).equals(known.getOrDefault(uuid, Set.of())));
        return players;
    }

    private interface Work {
        void run(Connection connection) throws SQLException;
    }

    private void inTransaction(Work work) throws SQLException {
        try (Connection connection = connectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                work.run(connection);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }
}
