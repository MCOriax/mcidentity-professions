package io.github.mcoriax.mcidentityprofessions.common.db;

import io.github.mcengine.mclibs.common.MCLibsProvider;
import io.github.mcoriax.mcidentityprofessions.api.db.IMCIdentityProfessionsDB;

/**
 * MySQL (and MariaDB) implementation of {@link IMCIdentityProfessionsDB}.
 *
 * <p>Connects to a MySQL-compatible server, which suits networks that already
 * run one for other plugins. Upserts use {@code INSERT ... ON DUPLICATE KEY
 * UPDATE}, which both MySQL and MariaDB support.</p>
 */
public class MySQLDB extends AbstractSqlDB {

    /**
     * Creates a MySQL backend for the given server and credentials.
     * @param host The server host name or address.
     * @param port The server port, usually 3306.
     * @param database The database name.
     * @param username The database user.
     * @param password The database password.
     * @param verifyTls Whether to refuse a server without a valid certificate for the host.
     */
    public MySQLDB(String host, int port, String database, String username, String password,
                   boolean verifyTls) {
        super(4, "MCIdentityProfessions-MySQL", "com.mysql.cj.jdbc.Driver",
            MCLibsProvider.mysqlUrl(host, port, database, verifyTls));
        connections.setUsername(username);
        connections.setPassword(password);
    }

    /** {@inheritDoc} */
    @Override
    protected String[] schemaStatements() {
        return new String[] {
            "CREATE TABLE IF NOT EXISTS identity_professions (id INT PRIMARY KEY AUTO_INCREMENT, system_code VARCHAR(255) UNIQUE NOT NULL, display_name VARCHAR(255) NOT NULL, drop_on_death TINYINT NOT NULL DEFAULT 0)",
            "CREATE TABLE IF NOT EXISTS player_professions (player_uuid VARCHAR(36) PRIMARY KEY, active_profession VARCHAR(255) NOT NULL, equipped_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)",
            "CREATE TABLE IF NOT EXISTS player_profession_progress (player_uuid VARCHAR(36) NOT NULL, profession_code VARCHAR(255) NOT NULL, current_level INT DEFAULT 1, exp INT DEFAULT 0, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (player_uuid, profession_code))",
            "CREATE TABLE IF NOT EXISTS profession_wears (id INT PRIMARY KEY AUTO_INCREMENT, player_uuid VARCHAR(36) NOT NULL, profession_code VARCHAR(255) NOT NULL, worn_at BIGINT NOT NULL, worn_cause VARCHAR(16) NOT NULL, removed_at BIGINT, removed_cause VARCHAR(16), replaced_by VARCHAR(255), played_seconds BIGINT NOT NULL DEFAULT 0)"
        };
    }

    /** {@inheritDoc} */
    @Override
    InsertIgnoreStatements insertIgnoreStatements() {
        return InsertIgnoreStatements.MYSQL;
    }

    /** {@inheritDoc} */
    @Override
    protected String upsertActiveProfessionSql() {
        return "INSERT INTO player_professions (player_uuid, active_profession) VALUES (?, ?) "
            + "ON DUPLICATE KEY UPDATE active_profession = VALUES(active_profession), equipped_at = CURRENT_TIMESTAMP";
    }

    /** {@inheritDoc} */
    @Override
    protected String upsertProgressSql() {
        return "INSERT INTO player_profession_progress (player_uuid, profession_code, current_level, exp) VALUES (?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE current_level = VALUES(current_level), exp = VALUES(exp)";
    }
}
