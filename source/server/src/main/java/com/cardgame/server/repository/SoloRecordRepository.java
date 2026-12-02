package com.cardgame.server.repository;


import com.cardgame.server.config.DatabaseConfig;
import com.cardgame.server.model.SoloRecordEntry;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
public final class SoloRecordRepository {
    private SoloRecordRepository() {
    }
    public static SoloRecordEntry findBest(int userId) throws SQLException {
        try (Connection connection = DatabaseConfig.getConnection();
        PreparedStatement statement = connection.prepareStatement(
        "SELECT best_level,best_time_ms FROM solo_records WHERE user_id=?")) {
            statement.setInt(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    long time = result.getLong(2);
                    Long bestTime = result.wasNull() ? null : time;
                    return new SoloRecordEntry(null, result.getInt(1), bestTime);
                }
            }
        }
        return new SoloRecordEntry(null, 0, null);
    }
    public static void save(int userId, int level, int timeMs) throws SQLException {
        String sql = "INSERT INTO solo_records(user_id,best_level,best_time_ms,completed_runs) VALUES(?,?,?,?) " +
        "ON DUPLICATE KEY UPDATE best_time_ms=CASE " +
        "WHEN VALUES(best_level)>best_level THEN VALUES(best_time_ms) " +
        "WHEN VALUES(best_level)=best_level THEN CASE WHEN best_time_ms IS NULL THEN VALUES(best_time_ms) " +
        "WHEN VALUES(best_time_ms) IS NULL THEN best_time_ms ELSE LEAST(best_time_ms,VALUES(best_time_ms)) END " +
        "ELSE best_time_ms END, best_level=GREATEST(best_level,VALUES(best_level)), " +
        "completed_runs=completed_runs+VALUES(completed_runs)";
        try (Connection connection = DatabaseConfig.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setInt(2, level);
            if (timeMs >= 0) statement.setLong(3, timeMs);
            else statement.setNull(3, Types.BIGINT);
            statement.setInt(4, level == 5 ? 1 : 0);
            statement.executeUpdate();
        }
    }
    public static List<SoloRecordEntry> findLeaderboard() throws SQLException {
        List<SoloRecordEntry> items = new ArrayList<>();
        String sql = "SELECT u.username,s.best_level,s.best_time_ms FROM solo_records s " +
        "JOIN users u ON u.id=s.user_id " +
        "ORDER BY s.best_level DESC, COALESCE(s.best_time_ms,9223372036854775807) ASC, s.updated_at ASC LIMIT 50";
        try (Connection connection = DatabaseConfig.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql);
        ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                long time = result.getLong(3);
                Long bestTime = result.wasNull() ? null : time;
                items.add(new SoloRecordEntry(result.getString(1), result.getInt(2), bestTime));
            }
        }
        return items;
    }
}
