package io.github.mcoriax.mcidentityprofessions.common;

import java.util.concurrent.CompletionException;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionSession;
import io.github.mcoriax.mcidentityprofessions.common.model.ProfessionProgressRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Session loading tests for {@link MCIdentityProfessionsProvider}.
 */
class MCIdentityProfessionsProviderSessionTest extends ProviderTestSupport {

    @Test
    @DisplayName("loadSession caches the stored profession, and its progress")
    void testLoadSessionWithStoredProfession() {
        when(mockDatabase.getActiveProfession(keyId)).thenReturn(CompletableFuture.completedFuture(Optional.of("miner")));
        when(mockDatabase.getProgress(keyId, "miner"))
            .thenReturn(CompletableFuture.completedFuture(Optional.of(new ProfessionProgressRecord(6, 1))));

        ProfessionSession session = provider.loadSession(playerId).join().orElseThrow();

        assertEquals("miner", session.professionCode());
        assertEquals(6, session.progress().getLevel());
        assertEquals(Optional.of("miner"), provider.getActiveProfession(playerId));
    }

    @Test
    @DisplayName("loadSession wears the base profession when none is stored")
    void testLoadSessionDefaultsToBase() {
        when(mockDatabase.getActiveProfession(keyId)).thenReturn(CompletableFuture.completedFuture(Optional.empty()));
        when(mockDatabase.getProgress(any(), anyString())).thenReturn(CompletableFuture.completedFuture(Optional.empty()));

        ProfessionSession session = provider.loadSession(playerId).join().orElseThrow();

        assertEquals(BaseProfession.CODE, session.professionCode());
        assertEquals(1, session.progress().getLevel());
    }

    @Test
    @DisplayName("A player without an identity key has no profession")
    void testNoKeyNoSession() {
        wear(null);

        assertEquals(Optional.empty(), provider.loadSession(playerId).join());
        assertEquals(Optional.empty(), provider.getActiveProfession(playerId));
        assertThrows(CompletionException.class, () -> provider.setActiveProfession(playerId, "miner").join());
    }
}
