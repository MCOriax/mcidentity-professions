package io.github.mcoriax.mcidentityprofessions.common.db;

import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionProgress;
import io.github.mcoriax.mcidentityprofessions.common.model.ProfessionProgressRecord;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Binds and reads the player keyed rows shared by the three SQL dialects.
 */
final class SqlPlayerRows {

    private SqlPlayerRows() {
    }




    /**
     * Reads the progress of the current row.
     * @param rs A result set positioned on a {@code player_profession_progress} row.
     * @return The progress.
     * @throws SQLException When reading fails.
     */
    static ProfessionProgress readProgress(ResultSet rs) throws SQLException {
        return new ProfessionProgressRecord(rs.getInt("current_level"), rs.getInt("exp"));
    }
}
