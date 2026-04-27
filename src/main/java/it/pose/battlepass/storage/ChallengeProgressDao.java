package it.pose.battlepass.storage;

import it.pose.battlepass.model.ChallengeProgress;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ChallengeProgressDao {

    private final Database database;

    public ChallengeProgressDao(Database database) {
        this.database = database;
    }

    public Map<String, ChallengeProgress> loadAtPeriod(UUID uuid, Map<String, Instant> periodStarts) throws SQLException {
        Map<String, ChallengeProgress> result = new HashMap<>();
        if (periodStarts.isEmpty()) return result;

        Connection c = database.connection();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT challenge_id, period_start, progress, completed, claimed " +
                        "FROM challenge_progress WHERE uuid = ? AND challenge_id = ? AND period_start = ?")) {
            for (Map.Entry<String, Instant> e : periodStarts.entrySet()) {
                ps.setString(1, uuid.toString());
                ps.setString(2, e.getKey());
                ps.setLong(3, e.getValue().toEpochMilli());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        result.put(e.getKey(), new ChallengeProgress(
                                uuid,
                                rs.getString(1),
                                Instant.ofEpochMilli(rs.getLong(2)),
                                rs.getInt(3),
                                rs.getInt(4) != 0,
                                rs.getInt(5) != 0
                        ));
                    }
                }
            }
        }
        return result;
    }

    public void save(ChallengeProgress p) throws SQLException {
        Connection c = database.connection();
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO challenge_progress(uuid, challenge_id, period_start, progress, completed, claimed) " +
                        "VALUES(?,?,?,?,?,?) " +
                        "ON CONFLICT(uuid, challenge_id, period_start) DO UPDATE SET " +
                        "progress = excluded.progress, completed = excluded.completed, claimed = excluded.claimed")) {
            ps.setString(1, p.uuid().toString());
            ps.setString(2, p.challengeId());
            ps.setLong(3, p.periodStart().toEpochMilli());
            ps.setInt(4, p.progress());
            ps.setInt(5, p.completed() ? 1 : 0);
            ps.setInt(6, p.claimed() ? 1 : 0);
            ps.executeUpdate();
        }
    }

    public void deleteAll() throws SQLException {
        try (PreparedStatement ps = database.connection().prepareStatement("DELETE FROM challenge_progress")) {
            ps.executeUpdate();
        }
    }
}
