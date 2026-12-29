package io.github.mcoriax.mcidentityprofessions.common;

import static org.junit.jupiter.api.Assertions.assertTrue;
import io.github.mcoriax.mcidentityprofessions.api.model.ActionType;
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
 * Write-path tests for {@link MCIdentityProfessionsProvider}: delegation, key lower-casing
 * and keeping the in-RAM session in sync after a successful database write.
 */
class MCIdentityProfessionsProviderMutationTest extends ProviderTestSupport {

    private void cacheSession(String code) {
        loadSession(code, new ProfessionProgressRecord(1, 0));
    }

    @Test
    @DisplayName("logAction normalizes the profession code and delegates")
    void testLogActionDelegates() {
        when(mockDatabase.logAction(any(), any(), any())).thenReturn(CompletableFuture.completedFuture(null));

        provider.logAction(playerId, " Miner ", ActionType.EQUIP).join();

        verify(mockDatabase).logAction(playerId, "miner", ActionType.EQUIP);
    }

    @Test
    @DisplayName("setActiveProfession stores the code and swaps the cached profession and progress")
    void testSetActiveProfession() {
        cacheSession("player");
        when(mockDatabase.setActiveProfession(any(), anyString())).thenReturn(CompletableFuture.completedFuture(null));
        when(mockDatabase.getProgress(playerId, "miner"))
            .thenReturn(CompletableFuture.completedFuture(Optional.of(new ProfessionProgressRecord(5, 10))));

        provider.setActiveProfession(playerId, "Miner").join();

        verify(mockDatabase).setActiveProfession(playerId, "miner");
        ProfessionSession session = provider.getSession(playerId).orElseThrow();
        assertEquals("miner", session.professionCode());
        assertEquals(5, session.progress().getLevel());
        // Once when the player joined, once for the change.
        verify(server, times(2)).professionChanged(playerId);
    }

    @Test
    @DisplayName("A profession never worn before starts at level 1")
    void testSetActiveProfessionStartsFresh() {
        cacheSession("player");
        when(mockDatabase.setActiveProfession(any(), anyString())).thenReturn(CompletableFuture.completedFuture(null));
        when(mockDatabase.getProgress(any(), anyString())).thenReturn(CompletableFuture.completedFuture(Optional.empty()));

        provider.setActiveProfession(playerId, "fighter").join();

        ProfessionSession session = provider.getSession(playerId).orElseThrow();
        assertEquals(ProfessionProgressRecord.starting().getLevel(), session.progress().getLevel());
        assertEquals(0, session.progress().getExp());
    }

    @Test
    @DisplayName("clearActiveProfession wears the base profession")
    void testClearActiveProfession() {
        when(mockDatabase.setActiveProfession(any(), anyString())).thenReturn(CompletableFuture.completedFuture(null));
        when(mockDatabase.getProgress(any(), anyString())).thenReturn(CompletableFuture.completedFuture(Optional.empty()));

        provider.clearActiveProfession(playerId).join();

        verify(mockDatabase).setActiveProfession(playerId, BaseProfession.CODE);
    }

    @Test
    @DisplayName("updateProgress delegates and syncs the cached session")
    void testUpdateProgressUpdatesRam() {
        cacheSession("miner");
        ProfessionProgressRecord progress = new ProfessionProgressRecord(8, 3);
        when(mockDatabase.updateProgress(any(), anyString(), any())).thenReturn(CompletableFuture.completedFuture(null));

        provider.updateProgress(playerId, "miner", progress).join();

        verify(mockDatabase).updateProgress(playerId, "miner", progress);
        assertEquals(8, provider.getSession(playerId).orElseThrow().progress().getLevel());
    }

    @Test
    @DisplayName("A write that storage refuses fails the future and leaves the session as stored")
    void testFailedUpdateKeepsRam() {
        cacheSession("miner");
        when(mockDatabase.updateProgress(any(), anyString(), any()))
            .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("down")));

        assertTrue(provider.updateProgress(playerId, "miner", new ProfessionProgressRecord(2, 0)).isCompletedExceptionally());

        assertEquals(1, provider.getSession(playerId).orElseThrow().progress().getLevel());
    }

}
