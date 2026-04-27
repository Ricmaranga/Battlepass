package it.pose.battlepass.storage;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {

    private final File file;
    private Connection connection;

    public Database(File file) {
        this.file = file;
    }

    public synchronized void open() throws SQLException {
        if (connection != null && !connection.isClosed()) return;
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("SQLite JDBC driver not found", e);
        }
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        connection = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
        try (Statement st = connection.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
            st.execute("PRAGMA journal_mode = WAL");
        }
        runSchema();
    }

    private void runSchema() throws SQLException {
        try (Statement st = connection.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS player_progress (
                    uuid       TEXT NOT NULL,
                    season_id  TEXT NOT NULL,
                    xp         INTEGER NOT NULL DEFAULT 0,
                    premium    INTEGER NOT NULL DEFAULT 0,
                    PRIMARY KEY (uuid, season_id)
                )
            """);
            st.execute("""
                CREATE TABLE IF NOT EXISTS claimed_rewards (
                    uuid       TEXT NOT NULL,
                    season_id  TEXT NOT NULL,
                    tier       INTEGER NOT NULL,
                    track      TEXT NOT NULL,
                    PRIMARY KEY (uuid, season_id, tier, track)
                )
            """);
            st.execute("""
                CREATE TABLE IF NOT EXISTS challenge_progress (
                    uuid          TEXT NOT NULL,
                    challenge_id  TEXT NOT NULL,
                    period_start  INTEGER NOT NULL,
                    progress      INTEGER NOT NULL DEFAULT 0,
                    completed     INTEGER NOT NULL DEFAULT 0,
                    claimed       INTEGER NOT NULL DEFAULT 0,
                    PRIMARY KEY (uuid, challenge_id, period_start)
                )
            """);
        }
    }

    public synchronized Connection connection() {
        return connection;
    }

    public synchronized void close() {
        if (connection == null) return;
        try {
            connection.close();
        } catch (SQLException ignored) {
        } finally {
            connection = null;
        }
    }
}
