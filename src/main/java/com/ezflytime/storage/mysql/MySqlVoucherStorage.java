package com.ezflytime.storage.mysql;

import com.ezflytime.EzFlyTimePlugin;
import com.ezflytime.storage.SharedVoucherStorage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

public class MySqlVoucherStorage implements SharedVoucherStorage {

    private final EzFlyTimePlugin plugin;
    private final MySqlConnectionFactory connectionFactory;
    private final String tableName;
    // IDs known to be in the table, so saving only sends the others.
    private final Set<String> stored = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public MySqlVoucherStorage(EzFlyTimePlugin plugin, MySqlConnectionFactory connectionFactory, String tablePrefix) {
        this.plugin = plugin;
        this.connectionFactory = connectionFactory;
        this.tableName = tablePrefix + "consumed_vouchers";
        createTable();
    }

    private void createTable() {
        String sql = "CREATE TABLE IF NOT EXISTS " + tableName + " (" +
                "voucher_id VARCHAR(255) PRIMARY KEY" +
                ")";
        try (Connection connection = connectionFactory.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (SQLException e) {
            plugin.getLogger().severe("Could not create consumed vouchers table: " + e.getMessage());
        }
    }

    @Override
    public Set<String> loadConsumedVoucherIds() {
        Set<String> ids = new HashSet<>();
        String sql = "SELECT voucher_id FROM " + tableName;
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                ids.add(resultSet.getString("voucher_id"));
            }
            stored.addAll(ids);
        } catch (SQLException e) {
            plugin.getLogger().severe("Could not load consumed vouchers from MySQL: " + e.getMessage());
        }
        return ids;
    }

    /** Only adds IDs: other servers' used vouchers must stay used. */
    @Override
    public void saveConsumedVoucherIds(Set<String> consumedVoucherIds) {
        Set<String> unsaved = new HashSet<>(consumedVoucherIds);
        unsaved.removeAll(stored);
        if (unsaved.isEmpty()) {
            return;
        }
        String sql = "INSERT IGNORE INTO " + tableName + " (voucher_id) VALUES (?)";
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (String id : unsaved) {
                statement.setString(1, id);
                statement.addBatch();
            }
            statement.executeBatch();
            stored.addAll(unsaved);
        } catch (SQLException e) {
            plugin.getLogger().severe("Could not save consumed vouchers to MySQL: " + e.getMessage());
        }
    }

    @Override
    public boolean claim(String voucherId) {
        String sql = "INSERT IGNORE INTO " + tableName + " (voucher_id) VALUES (?)";
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, voucherId);
            boolean claimed = statement.executeUpdate() > 0;
            stored.add(voucherId);
            return claimed;
        } catch (SQLException e) {
            plugin.getLogger().severe("Could not check a voucher against MySQL: " + e.getMessage());
            return true;
        }
    }

    @Override
    public void release(String voucherId) {
        String sql = "DELETE FROM " + tableName + " WHERE voucher_id = ?";
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, voucherId);
            statement.executeUpdate();
            stored.remove(voucherId);
        } catch (SQLException e) {
            plugin.getLogger().severe("Could not release a voucher in MySQL: " + e.getMessage());
        }
    }
}
