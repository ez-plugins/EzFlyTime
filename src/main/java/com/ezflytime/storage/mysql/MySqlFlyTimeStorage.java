package com.ezflytime.storage.mysql;

import com.ezflytime.EzFlyTimePlugin;
import com.ezflytime.storage.SharedFlyTimeStorage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

public class MySqlFlyTimeStorage implements SharedFlyTimeStorage {

    private final EzFlyTimePlugin plugin;
    private final MySqlConnectionFactory connectionFactory;
    private final String tableName;
    // The stored value of each player as this server last saw or wrote it.
    private final Map<UUID, Integer> known = new HashMap<>();
    private boolean loaded;

    public MySqlFlyTimeStorage(EzFlyTimePlugin plugin, MySqlConnectionFactory connectionFactory, String tablePrefix) {
        this.plugin = plugin;
        this.connectionFactory = connectionFactory;
        this.tableName = tablePrefix + "fly_time";
        createTable();
    }

    private void createTable() {
        String sql = "CREATE TABLE IF NOT EXISTS " + tableName + " (" +
                "uuid CHAR(36) PRIMARY KEY," +
                "seconds INT NOT NULL" +
                ")";
        try (Connection connection = connectionFactory.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (SQLException e) {
            plugin.getLogger().severe("Could not create fly time table: " + e.getMessage());
        }
    }

    @Override
    public synchronized Map<UUID, Integer> loadFlyTimes() {
        loaded = true;
        try (Connection connection = connectionFactory.getConnection()) {
            Map<UUID, Integer> stored = readAll(connection);
            known.clear();
            known.putAll(stored);
            return stored;
        } catch (SQLException e) {
            plugin.getLogger().severe("Could not load fly times from MySQL: " + e.getMessage());
            return new HashMap<>();
        }
    }

    @Override
    public synchronized boolean isLoaded() {
        return loaded;
    }

    @Override
    public synchronized void saveFlyTimes(Map<UUID, Integer> remainingSeconds) {
        try (Connection connection = connectionFactory.getConnection()) {
            Set<UUID> players = new HashSet<>(remainingSeconds.keySet());
            players.addAll(known.keySet());
            push(connection, players, remainingSeconds);
        } catch (SQLException e) {
            plugin.getLogger().severe("Could not save fly times to MySQL: " + e.getMessage());
        }
    }

    @Override
    public synchronized int sync(UUID player, int localSeconds) {
        try (Connection connection = connectionFactory.getConnection()) {
            push(connection, Set.of(player), Map.of(player, localSeconds));
            int stored = read(connection, player);
            remember(player, stored);
            return stored - localSeconds;
        } catch (SQLException e) {
            plugin.getLogger().severe("Could not sync fly time with MySQL: " + e.getMessage());
            return 0;
        }
    }

    @Override
    public synchronized Map<UUID, Integer> sync(Map<UUID, Integer> localSeconds) {
        Map<UUID, Integer> changes = new HashMap<>();
        try (Connection connection = connectionFactory.getConnection()) {
            Set<UUID> players = new HashSet<>(localSeconds.keySet());
            players.addAll(known.keySet());
            push(connection, players, localSeconds);

            Map<UUID, Integer> stored = readAll(connection);
            players.addAll(stored.keySet());
            for (UUID player : players) {
                int change = stored.getOrDefault(player, 0) - localSeconds.getOrDefault(player, 0);
                if (change != 0) {
                    changes.put(player, change);
                }
            }
            known.clear();
            known.putAll(stored);
        } catch (SQLException e) {
            plugin.getLogger().severe("Could not sync fly times with MySQL: " + e.getMessage());
        }
        return changes;
    }

    /**
     * Adds this server's changes to the stored values in one transaction. Rows are updated in UUID
     * order so that servers saving at the same time do not deadlock.
     */
    private void push(Connection connection, Set<UUID> players, Map<UUID, Integer> local) throws SQLException {
        Map<UUID, Integer> deltas = new TreeMap<>();
        for (UUID player : players) {
            int delta = local.getOrDefault(player, 0) - known.getOrDefault(player, 0);
            if (delta != 0) {
                deltas.put(player, delta);
            }
        }
        if (deltas.isEmpty()) {
            return;
        }

        String addSql = "INSERT INTO " + tableName + " (uuid, seconds) VALUES (?, GREATEST(0, ?)) " +
                "ON DUPLICATE KEY UPDATE seconds = GREATEST(0, LEAST(2147483647, seconds + ?))";
        String cleanSql = "DELETE FROM " + tableName + " WHERE uuid = ? AND seconds <= 0";
        connection.setAutoCommit(false);
        try (PreparedStatement add = connection.prepareStatement(addSql);
             PreparedStatement clean = connection.prepareStatement(cleanSql)) {
            for (Map.Entry<UUID, Integer> entry : deltas.entrySet()) {
                add.setString(1, entry.getKey().toString());
                add.setInt(2, entry.getValue());
                add.setInt(3, entry.getValue());
                add.executeUpdate();
                clean.setString(1, entry.getKey().toString());
                clean.executeUpdate();
            }
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
        deltas.keySet().forEach(player -> remember(player, local.getOrDefault(player, 0)));
    }

    private void remember(UUID player, int seconds) {
        if (seconds > 0) {
            known.put(player, seconds);
        } else {
            known.remove(player);
        }
    }

    private int read(Connection connection, UUID player) throws SQLException {
        String sql = "SELECT seconds FROM " + tableName + " WHERE uuid = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, player.toString());
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Math.max(0, resultSet.getInt("seconds")) : 0;
            }
        }
    }

    private Map<UUID, Integer> readAll(Connection connection) throws SQLException {
        Map<UUID, Integer> stored = new HashMap<>();
        String sql = "SELECT uuid, seconds FROM " + tableName;
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                int seconds = resultSet.getInt("seconds");
                if (seconds > 0) {
                    stored.put(UUID.fromString(resultSet.getString("uuid")), seconds);
                }
            }
        }
        return stored;
    }
}
