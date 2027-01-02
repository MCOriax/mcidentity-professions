package io.github.mcoriax.mcidentityprofessions.common.db;

import io.github.mcoriax.mcidentityprofessions.api.db.IMCIdentityProfessionsDB;

/**
 * SQLite implementation of {@link IMCIdentityProfessionsDB}.
 *
 * <p>Stores everything in a single local database file, which makes it the
 * zero-configuration default backend. A single worker thread serializes all
 * access so file writes never contend, and foreign keys are enabled on its
 * connection. The schema matches the MCIdentity central server's SQLite
 * schema, so a database file can be moved between the two.</p>
 */
public class SQLiteDB extends AbstractSqlDB {

    /**
     * Creates a SQLite backend for the given database file.
     * @param dbPath The file path of the SQLite database.
     */
    public SQLiteDB(String dbPath) {
        super(1, "MCIdentityProfessions-SQLite", "org.sqlite.JDBC", "jdbc:sqlite:" + dbPath);
        connections.addDataSourceProperty("foreign_keys", "true");
    }

    /** {@inheritDoc} */
    @Override
    protected String[] schemaStatements() {
        return new String[] {
            "CREATE TABLE IF NOT EXISTS identity_professions (id INTEGER PRIMARY KEY AUTOINCREMENT, system_code VARCHAR(255) UNIQUE NOT NULL, display_name VARCHAR(255) NOT NULL, drop_on_death INTEGER NOT NULL DEFAULT 0)",
            "CREATE TABLE IF NOT EXISTS player_professions (player_uuid VARCHAR(36) PRIMARY KEY, active_profession VARCHAR(255) NOT NULL, equipped_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)",
            "CREATE TABLE IF NOT EXISTS player_profession_progress (player_uuid VARCHAR(36) NOT NULL, profession_code VARCHAR(255) NOT NULL, current_level INT DEFAULT 1, exp INT DEFAULT 0, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (player_uuid, profession_code))",
            "CREATE TABLE IF NOT EXISTS profession_wears (id INTEGER PRIMARY KEY AUTOINCREMENT, player_uuid VARCHAR(36) NOT NULL, profession_code VARCHAR(255) NOT NULL, worn_at BIGINT NOT NULL, worn_cause VARCHAR(16) NOT NULL, removed_at BIGINT, removed_cause VARCHAR(16), replaced_by VARCHAR(255), played_seconds BIGINT NOT NULL DEFAULT 0)"
        };
    }

    /** {@inheritDoc} */
    @Override
    InsertIgnoreStatements insertIgnoreStatements() {
        return InsertIgnoreStatements.SQLITE;
    }

    /** {@inheritDoc} */
    @Override
    protected String upsertActiveProfessionSql() {
        return "INSERT OR REPLACE INTO player_professions (player_uuid, active_profession) VALUES (?, ?)";
    }

    /** {@inheritDoc} */
    @Override
    protected String upsertProgressSql() {
        return "INSERT OR REPLACE INTO player_profession_progress (player_uuid, profession_code, current_level, exp) VALUES (?, ?, ?, ?)";
    }
}
