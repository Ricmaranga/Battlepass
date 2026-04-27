package it.pose.battlepass.storage;

import it.pose.battlepass.model.PlayerProgress;
import it.pose.battlepass.model.Track;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class PlayerProgressDao {

    private final Database database;

    public PlayerProgressDao(Database database) {
        this.database = database;
    }

    public PlayerProgress loadOrCreate(UUID uuid, String seasonId) throws SQLException {
        Connection c = database.connection();

        int xp = 0;
        boolean premium = false;
        boolean exists = false;

        try (PreparedStatement ps = c.prepareStatement(
                "SELECT xp, premium FROM player_progress WHERE uuid = ? AND season_id = ?")) {
            ps.setString(1, uuid.toString());
            ps.setString(2, seasonId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    exists = true;
                    xp = rs.getInt(1);
                    premium = rs.getInt(2) != 0;
                }
            }
        }

        if (!exists) {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO player_progress(uuid, season_id, xp, premium) VALUES(?,?,0,0)")) {
                ps.setString(1, uuid.toString());
                ps.setString(2, seasonId);
                ps.executeUpdate();
            }
        }

        Set<Integer> free = new HashSet<>();
        Set<Integer> prem = new HashSet<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT tier, track FROM claimed_rewards WHERE uuid = ? AND season_id = ?")) {
            ps.setString(1, uuid.toString());
            ps.setString(2, seasonId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int tier = rs.getInt(1);
                    Track t = Track.valueOf(rs.getString(2));
                    (t == Track.PREMIUM ? prem : free).add(tier);
                }
            }
        }

        return new PlayerProgress(uuid, seasonId, xp, premium, free, prem);
    }

    public void save(PlayerProgress progress) throws SQLException {
        Connection c = database.connection();
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO player_progress(uuid, season_id, xp, premium) VALUES(?,?,?,?) " +
                        "ON CONFLICT(uuid, season_id) DO UPDATE SET xp = excluded.xp, premium = excluded.premium")) {
            ps.setString(1, progress.uuid().toString());
            ps.setString(2, progress.seasonId());
            ps.setInt(3, progress.xp());
            ps.setInt(4, progress.isPremium() ? 1 : 0);
            ps.executeUpdate();
        }
    }

    public void recordClaim(UUID uuid, String seasonId, int tier, Track track) throws SQLException {
        Connection c = database.connection();
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT OR IGNORE INTO claimed_rewards(uuid, season_id, tier, track) VALUES(?,?,?,?)")) {
            ps.setString(1, uuid.toString());
            ps.setString(2, seasonId);
            ps.setInt(3, tier);
            ps.setString(4, track.name());
            ps.executeUpdate();
        }
    }

    public void resetSeason(String seasonId) throws SQLException {
        Connection c = database.connection();
        try (PreparedStatement ps = c.prepareStatement(
                "DELETE FROM player_progress WHERE season_id = ?")) {
            ps.setString(1, seasonId);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = c.prepareStatement(
                "DELETE FROM claimed_rewards WHERE season_id = ?")) {
            ps.setString(1, seasonId);
            ps.executeUpdate();
        }
    }
}
