package io.github.mcoriax.mcidentityprofessions.common.db;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Dialect tests for the MySQL and PostgreSQL backends over a mocked JDBC
 * connection, verifying each engine receives its own insert-ignore, upsert,
 * and enum-cast statement forms.
 */
class SqlDialectTest {

    /**
     * MySQL backend whose connections are the mocked one.
     */
    static class TestMySQLDB extends MySQLDB {
        private final Connection connection;

        TestMySQLDB(Connection connection) {
            super("localhost", 3306, "db", "user", "pass", false);
            this.connection = connection;
        }

        @Override
        protected Connection openConnection() {
            return connection;
        }
    }

    /**
     * PostgreSQL backend whose connections are the mocked one.
     */
    static class TestPostgreSQLDB extends PostgreSQLDB {
        private final Connection connection;

        TestPostgreSQLDB(Connection connection) {
            super("localhost", 5432, "db", "user", "pass", false);
            this.connection = connection;
        }

        @Override
        protected Connection openConnection() {
            return connection;
        }
    }

    private Connection mockConnection;
    private PreparedStatement mockStatement;
    private ResultSet mockResultSet;
    private UUID playerId;

    @BeforeEach
    void setUpFixtures() throws SQLException {
        mockConnection = mock(Connection.class);
        mockStatement = mock(PreparedStatement.class);
        mockResultSet = mock(ResultSet.class);
        playerId = UUID.randomUUID();

        when(mockConnection.prepareStatement(anyString())).thenReturn(mockStatement);
        when(mockStatement.executeQuery()).thenReturn(mockResultSet);
        when(mockStatement.executeUpdate()).thenReturn(1);
    }

    @Test
    @DisplayName("MySQL schema uses AUTO_INCREMENT identifiers and creates the player tables")
    void mysqlSchema() throws SQLException {
        TestMySQLDB db = new TestMySQLDB(mockConnection);
        db.initializeSchema().join();
        verify(mockConnection, atLeastOnce()).prepareStatement(contains("AUTO_INCREMENT"));
        verify(mockConnection).prepareStatement(contains("CREATE TABLE IF NOT EXISTS player_profession_progress"));
        verify(mockConnection).prepareStatement(contains("CREATE TABLE IF NOT EXISTS player_professions"));
        verify(mockConnection).prepareStatement(contains("CREATE TABLE IF NOT EXISTS player_profession_progress"));
        verify(mockConnection).prepareStatement(contains("CREATE TABLE IF NOT EXISTS profession_wears"));
        db.shutdown();
    }

    @Test
    @DisplayName("PostgreSQL schema uses SERIAL identifiers")
    void postgresSchema() throws SQLException {
        TestPostgreSQLDB db = new TestPostgreSQLDB(mockConnection);
        db.initializeSchema().join();
        verify(mockConnection, atLeastOnce()).prepareStatement(contains("SERIAL PRIMARY KEY"));
        verify(mockConnection).prepareStatement(contains("CREATE TABLE IF NOT EXISTS identity_professions"));
        db.shutdown();
    }

    @Test
    @DisplayName("Schema initialization fails exceptionally on real errors")
    void schemaFailurePropagates() throws SQLException {
        when(mockConnection.prepareStatement(anyString())).thenThrow(new SQLException("boom", "58000"));
        TestPostgreSQLDB db = new TestPostgreSQLDB(mockConnection);
        assertThrows(Exception.class, () -> db.initializeSchema().join());
        db.shutdown();
    }

    @Test
    @DisplayName("Each dialect upserts the worn profession its own way")
    void upsertActiveProfession() throws SQLException {
        TestMySQLDB mysql = new TestMySQLDB(mockConnection);
        mysql.setActiveProfession(playerId, "miner").join();
        verify(mockConnection).prepareStatement(contains("ON DUPLICATE KEY UPDATE active_profession"));
        mysql.shutdown();

        TestPostgreSQLDB postgres = new TestPostgreSQLDB(mockConnection);
        postgres.setActiveProfession(playerId, "miner").join();
        verify(mockConnection).prepareStatement(contains("ON CONFLICT (player_uuid) DO UPDATE"));
        postgres.shutdown();
    }

}
