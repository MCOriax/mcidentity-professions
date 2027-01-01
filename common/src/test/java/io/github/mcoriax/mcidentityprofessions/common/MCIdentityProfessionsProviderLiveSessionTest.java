package io.github.mcoriax.mcidentityprofessions.common;

import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionSession;
import io.github.mcoriax.mcidentityprofessions.common.model.ProfessionProgressRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * Tests for caching and mutating the in-RAM {@link ProfessionSession} store.
 */
class MCIdentityProfessionsProviderLiveSessionTest extends ProviderTestSupport {

    @Test
    @DisplayName("A cached session is read back by player UUID and removed on quit")
    void testSessionCaching() {
        loadSession("miner", new ProfessionProgressRecord(3, 40));

        Optional<ProfessionSession> cached = provider.getSession(playerId);
        assertTrue(cached.isPresent());
        assertEquals("miner", cached.get().professionCode());
        assertEquals(Optional.of("miner"), provider.getActiveProfession(playerId));

        provider.removeSession(playerId);
        assertFalse(provider.getSession(playerId).isPresent());
        assertTrue(provider.getActiveProfession(playerId).isEmpty());
    }

    @Test
    @DisplayName("Progress updates only apply to the profession that is worn")
    void testProgressOnlyForWornProfession() {
        loadSession("miner", new ProfessionProgressRecord(3, 40));

        provider.updateProgress(playerId, "fighter", new ProfessionProgressRecord(9, 0));
        assertEquals(3, provider.getSession(playerId).get().progress().getLevel());

        provider.updateProgress(playerId, "miner", new ProfessionProgressRecord(4, 1));
        assertEquals(4, provider.getSession(playerId).get().progress().getLevel());
    }

    @Test
    @DisplayName("Changing profession swaps the code and progress and progress")
    void testUpdateProfession() {
        loadSession("miner", new ProfessionProgressRecord(3, 40));

        when(mockDatabase.setActiveProfession(playerId, "fighter")).thenReturn(CompletableFuture.completedFuture(null));
        when(mockDatabase.getProgress(playerId, "fighter"))
            .thenReturn(CompletableFuture.completedFuture(Optional.of(new ProfessionProgressRecord(7, 2))));
        provider.setActiveProfession(playerId, "fighter").join();

        ProfessionSession updated = provider.getSession(playerId).get();
        assertEquals("fighter", updated.professionCode());
        assertEquals(7, updated.progress().getLevel());
    }
}
