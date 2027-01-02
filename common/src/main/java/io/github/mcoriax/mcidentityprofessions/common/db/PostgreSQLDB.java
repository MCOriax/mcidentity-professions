package io.github.mcoriax.mcidentityprofessions.common.db;

import io.github.mcengine.mclibs.common.MCLibsProvider;
import io.github.mcoriax.mcidentityprofessions.api.db.IMCIdentityProfessionsDB;

/**
 * PostgreSQL implementation of {@link IMCIdentityProfessionsDB}.
 *
 * <p>Connects to a PostgreSQL server and upserts with {@code ON CONFLICT}.</p>
 */
public class PostgreSQLDB extends AbstractSqlDB {

    /**
     * Creates a PostgreSQL backend for the given server and credentials.
     * @param host The server host name or address.
     * @param port The server port, usually 5432.
     * @param database The database name.
     * @param username The database user.
     * @param password The database password.
     * @param verifyTls Whether to refuse a server without a valid certificate for the host.
     */
    public PostgreSQLDB(String host, int port, String database, String username, String password,
                        boolean verifyTls) {
        super(4, "MCIdentityProfessions-PostgreSQL", "org.postgresql.Driver",
            MCLibsProvider.postgresqlUrl(host, port, database, verifyTls));
        connections.setUsername(username);
        connections.setPassword(password);
    }

    /** {@inheritDoc} */
    @Override
    protected String[] schemaStatements() {
        return new String[] {
            "CREATE TABLE IF NOT EXISTS identity_professions (id SERIAL PRIMARY KEY, system_code VARCHAR(255) UNIQUE NOT NULL, display_name VARCHAR(255) NOT NULL, drop_on_death BOOLEAN NOT NULL DEFAULT FALSE)",
            "CREATE TABLE IF NOT EXISTS player_professions (player_uuid VARCHAR(36) PRIMARY KEY, active_profession VARCHAR(255) NOT NULL, equipped_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)",
            "CREATE TABLE IF NOT EXISTS player_profession_progress (player_uuid VARCHAR(36) NOT NULL, profession_code VARCHAR(255) NOT NULL, current_level INT DEFAULT 1, exp INT DEFAULT 0, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (player_uuid, profession_code))",
            "CREATE TABLE IF NOT EXISTS profession_wears (id SERIAL PRIMARY KEY, player_uuid VARCHAR(36) NOT NULL, profession_code VARCHAR(255) NOT NULL, worn_at BIGINT NOT NULL, worn_cause VARCHAR(16) NOT NULL, removed_at BIGINT, removed_cause VARCHAR(16), replaced_by VARCHAR(255), played_seconds BIGINT NOT NULL DEFAULT 0)"
        };
    }

    /** {@inheritDoc} */
    @Override
    InsertIgnoreStatements insertIgnoreStatements() {
        return InsertIgnoreStatements.POSTGRESQL;
    }

    /** {@inheritDoc} */
    @Override
    protected String upsertActiveProfessionSql() {
        return "INSERT INTO player_professions (player_uuid, active_profession) VALUES (?, ?) "
            + "ON CONFLICT (player_uuid) DO UPDATE SET active_profession = EXCLUDED.active_profession, equipped_at = CURRENT_TIMESTAMP";
    }

    /** {@inheritDoc} */
    @Override
    protected String upsertProgressSql() {
        return "INSERT INTO player_profession_progress (player_uuid, profession_code, current_level, exp) VALUES (?, ?, ?, ?) "
            + "ON CONFLICT (player_uuid, profession_code) DO UPDATE SET current_level = EXCLUDED.current_level, exp = EXCLUDED.exp";
    }
}
