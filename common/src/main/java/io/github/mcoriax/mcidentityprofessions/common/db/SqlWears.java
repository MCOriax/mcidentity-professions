package io.github.mcoriax.mcidentityprofessions.common.db;

import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionWear;
import io.github.mcoriax.mcidentityprofessions.api.model.WearCause;
import io.github.mcoriax.mcidentityprofessions.api.model.WearTotal;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The statements of the table {@code profession_wears}, the same on every SQL database.
 */
final class SqlWears {

    private static final String OPEN = " WHERE player_uuid = ? AND removed_at IS NULL";

    private SqlWears() {
    }

    static boolean record(Connection connection, UUID player, String code, WearCause cause, long now)
            throws SQLException {
        String worn = null;
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT profession_code FROM profession_wears" + OPEN)) {
            statement.setString(1, player.toString());
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    worn = rows.getString(1);
                }
            }
        }
        if (Objects.equals(worn, code)) {
            return false;
        }
        if (worn != null) {
            update(connection, "UPDATE profession_wears SET removed_at = ?, removed_cause = ?, replaced_by = ?" + OPEN,
                now, cause.name(), code, player.toString());
        }
        if (code != null) {
            update(connection, "INSERT INTO profession_wears (player_uuid, profession_code, worn_at, worn_cause)"
                + " VALUES (?, ?, ?, ?)", player.toString(), code, now, cause.name());
        }
        return true;
    }

    static void addTime(Connection connection, UUID player, long seconds) throws SQLException {
        update(connection, "UPDATE profession_wears SET played_seconds = played_seconds + ?" + OPEN,
            seconds, player.toString());
    }

    static List<WearTotal> totals(Connection connection, UUID player) throws SQLException {
        String sql = "SELECT profession_code, COUNT(DISTINCT player_uuid), COUNT(*), SUM(played_seconds)"
            + " FROM profession_wears" + (player == null ? "" : " WHERE player_uuid = ?")
            + " GROUP BY profession_code ORDER BY SUM(played_seconds) DESC, COUNT(*) DESC, profession_code";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            if (player != null) {
                statement.setString(1, player.toString());
            }
            try (ResultSet rows = statement.executeQuery()) {
                List<WearTotal> totals = new ArrayList<>();
                while (rows.next()) {
                    totals.add(new WearTotal(rows.getString(1), rows.getLong(2), rows.getLong(3), rows.getLong(4)));
                }
                return totals;
            }
        }
    }

    static List<ProfessionWear> newest(Connection connection, String code, int limit) throws SQLException {
        String sql = "SELECT player_uuid, worn_at, worn_cause, removed_at, removed_cause, replaced_by, played_seconds"
            + " FROM profession_wears WHERE profession_code = ? ORDER BY worn_at DESC, id DESC LIMIT ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, code);
            statement.setInt(2, limit);
            try (ResultSet rows = statement.executeQuery()) {
                List<ProfessionWear> wears = new ArrayList<>();
                while (rows.next()) {
                    long removedAt = rows.getLong(4);
                    Long removed = rows.wasNull() ? null : removedAt;
                    String removedCause = rows.getString(5);
                    wears.add(new ProfessionWear(UUID.fromString(rows.getString(1)), code, rows.getLong(2),
                        WearCause.valueOf(rows.getString(3)), removed,
                        removedCause == null ? null : WearCause.valueOf(removedCause), rows.getString(6),
                        rows.getLong(7)));
                }
                return wears;
            }
        }
    }

    private static void update(Connection connection, String sql, Object... values) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            statement.executeUpdate();
        }
    }
}
