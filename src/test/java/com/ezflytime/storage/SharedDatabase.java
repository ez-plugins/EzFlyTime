package com.ezflytime.storage;

import com.ezflytime.EzFlyTimePlugin;
import com.ezflytime.storage.mysql.MySqlConnectionFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import java.util.logging.Logger;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A database for the MySQL storage tests. It is in-memory H2 in MySQL mode unless
 * {@code -Dezflytime.test.mysql=jdbc:mysql://...} points at a real server.
 */
public final class SharedDatabase {

    public final EzFlyTimePlugin plugin = mock(EzFlyTimePlugin.class);
    public final String prefix = "t" + UUID.randomUUID().toString().replace("-", "").substring(0, 12) + "_";
    private final String url;
    private volatile boolean down;

    public SharedDatabase() {
        String mysql = System.getProperty("ezflytime.test.mysql");
        url = mysql != null ? mysql : "jdbc:h2:mem:" + prefix + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
        when(plugin.getLogger()).thenReturn(Logger.getLogger("SharedDatabase"));
    }

    /** One server's connection to the database. */
    public MySqlConnectionFactory connect() {
        MySqlConnectionFactory factory = mock(MySqlConnectionFactory.class);
        try {
            when(factory.getConnection()).thenAnswer(invocation -> {
                if (down) throw new SQLException("database is down");
                return DriverManager.getConnection(url);
            });
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return factory;
    }

    public void setDown(boolean down) {
        this.down = down;
    }

    public void execute(String sql) throws SQLException {
        try (Connection connection = DriverManager.getConnection(url);
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}
