package io.github.mcoriax.mcidentityprofessions.common.db;

import static org.junit.jupiter.api.Assertions.assertNull;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionWear;
import io.github.mcoriax.mcidentityprofessions.api.model.WearCause;
import io.github.mcoriax.mcidentityprofessions.api.model.WearTotal;
import io.github.mcoriax.mcidentityprofessions.api.model.Profession;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionProgress;
import io.github.mcoriax.mcidentityprofessions.common.model.ProfessionProgressRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end tests running {@link SQLiteDB} against a real database file
 * through the SQLite JDBC driver, covering schema creation and every data
 * flow the plugin uses.
 */
class SQLiteDBRoundTripTest {

    @TempDir
    Path tempDir;

    private Path file;
    private SQLiteDB db;
    private UUID playerId;

    @BeforeEach
    void openDatabase() {
        file = tempDir.resolve("test.db");
        db = new SQLiteDB(file.toString());
        db.initializeSchema().join();
        playerId = UUID.randomUUID();
    }

    @AfterEach
    void closeDatabase() {
        db.shutdown();
    }

    @Test
    @DisplayName("Schema initialization can run twice")
    void schemaIsIdempotent() {
        assertDoesNotThrow(() -> db.initializeSchema().join());
    }

    @Test
    @DisplayName("Professions are registered once and listed")
    void professions() {
        db.createProfession("miner", "Miner").join();
        db.createProfession("miner", "Miner again").join();

        Collection<Profession> professions = db.getProfessions().join();
        assertEquals(1, professions.stream().filter(p -> p.getSystemCode().equals("miner")).count());
    }

    @Test
    @DisplayName("The worn profession is empty until set, then replaced in place")
    void activeProfession() {
        assertTrue(db.getActiveProfession(playerId).join().isEmpty());

        db.setActiveProfession(playerId, "miner").join();
        assertEquals(Optional.of("miner"), db.getActiveProfession(playerId).join());

        db.setActiveProfession(playerId, "fighter").join();
        assertEquals(Optional.of("fighter"), db.getActiveProfession(playerId).join());
    }

    @Test
    @DisplayName("Progress is kept per profession")
    void progressPerProfession() {
        assertTrue(db.getProgress(playerId, "miner").join().isEmpty());

        db.updateProgress(playerId, "miner", new ProfessionProgressRecord(4, 30)).join();
        db.updateProgress(playerId, "fighter", new ProfessionProgressRecord(2, 5)).join();
        db.updateProgress(playerId, "miner", new ProfessionProgressRecord(5, 1)).join();

        ProfessionProgress miner = db.getProgress(playerId, "miner").join().orElseThrow();
        ProfessionProgress fighter = db.getProgress(playerId, "fighter").join().orElseThrow();
        assertEquals(5, miner.getLevel());
        assertEquals(1, miner.getExp());
        assertEquals(2, fighter.getLevel());
    }

    @Test
    @DisplayName("Progress is replaced only while it is what the caller read")
    void replaceProgress() {
        ProfessionProgress first = new ProfessionProgressRecord(1, 5);
        ProfessionProgress second = new ProfessionProgressRecord(2, 0);

        assertTrue(db.replaceProgress(playerId, "miner", Optional.empty(), first).join());
        assertFalse(db.replaceProgress(playerId, "miner", Optional.empty(), second).join());
        assertFalse(db.replaceProgress(playerId, "miner", Optional.of(second), second).join());
        assertTrue(db.replaceProgress(playerId, "miner", Optional.of(first), second).join());

        assertEquals(2, db.getProgress(playerId, "miner").join().orElseThrow().getLevel());
    }

    @Test
    @DisplayName("A read that fails does not look like an empty answer")
    void failedReadFails() throws Exception {
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + file)) {
            conn.createStatement().execute("DROP TABLE player_profession_progress");
        }
        assertThrows(java.util.concurrent.CompletionException.class, () -> db.getProgress(playerId, "miner").join());
    }

    @Test
    @DisplayName("drop_on_death is false until set")
    void dropOnDeath() {
        db.createProfession("miner", "Miner").join();
        assertFalse(db.isDropOnDeath("miner").join());
        assertTrue(db.setDropOnDeath("miner", true).join());
        db.createProfession("miner", "Miner").join();
        assertTrue(db.isDropOnDeath("miner").join());
        assertFalse(db.setDropOnDeath("nobody", true).join());
    }

    @Test
    @DisplayName("A wear is ended by the next one and counts only the time added to it")
    void wearHistory() {
        assertTrue(db.recordWear(playerId, "miner", WearCause.SELF).join());
        assertFalse(db.recordWear(playerId, "miner", WearCause.JOINED).join());
        db.addWornTime(playerId, 60).join();
        db.recordWear(playerId, "farmer", WearCause.SET).join();
        db.addWornTime(playerId, 30).join();
        db.recordWear(playerId, null, WearCause.SELF).join();
        db.addWornTime(playerId, 99).join();
        db.recordWear(UUID.randomUUID(), "miner", WearCause.SELF).join();

        assertEquals(List.of(new WearTotal("miner", 2, 2, 60), new WearTotal("farmer", 1, 1, 30)),
            db.getWearTotals(null).join());
        assertEquals(1, db.getWearTotals(playerId).join().get(0).wearers());
        ProfessionWear mine = db.getWears("miner", 10).join().stream()
            .filter(wear -> wear.playerUuid().equals(playerId)).findFirst().orElseThrow();
        assertEquals(WearCause.SET, mine.removedCause());
        assertEquals("farmer", mine.replacedBy());
        assertNull(db.getWears("farmer", 10).join().get(0).replacedBy());
    }
}
