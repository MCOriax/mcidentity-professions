package io.github.mcoriax.mcidentityprofessions.common;

import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionDefinition;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionProgress;
import io.github.mcoriax.mcidentityprofessions.common.model.ProfessionProgressRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.eq;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Earned EXP over a storage that another server changes too, or that fails. */
class ExpLedgerTest extends ProviderTestSupport {

    private ProfessionProgress stored = new ProfessionProgressRecord(1, 90);
    private int points;

    @BeforeEach
    void join() {
        provider.registerProfession(ProfessionDefinition.builder("miner").levels(10, 100).build());
        loadSession("miner", stored);
        when(mockDatabase.getProgress(keyId, "miner"))
            .thenAnswer(call -> CompletableFuture.completedFuture(Optional.of(stored)));
        doAnswer(call -> {
            Optional<ProfessionProgress> expected = call.getArgument(2);
            boolean same = expected.isPresent() && expected.get().getLevel() == stored.getLevel()
                && expected.get().getExp() == stored.getExp();
            stored = same ? call.getArgument(3) : stored;
            return CompletableFuture.completedFuture(same);
        }).when(mockDatabase).replaceProgress(any(), any(), any(), any());
        doAnswer(call -> {
            points += call.<Integer>getArgument(1);
            return CompletableFuture.completedFuture(null);
        }).when(server).giveStatPoints(any(), anyInt());
    }

    private void assertProgress(ProfessionProgress progress, int level, int exp) {
        assertEquals(level + "/" + exp, progress.getLevel() + "/" + progress.getExp());
    }

    private ProfessionProgress shown() {
        return provider.getSession(playerId).orElseThrow().progress();
    }

    @Test
    @DisplayName("EXP is added to what another server stored, and a new level pays its points once")
    void addsToStorage() {
        stored = new ProfessionProgressRecord(3, 95);

        provider.addExp(playerId, "miner", 10).join();

        assertProgress(stored, 4, 5);
        assertProgress(shown(), 4, 5);
        assertEquals(BaseProfession.STAT_POINTS_PER_LEVEL, points);
        verify(server).levelChanged(playerId, "miner", 3, 4);
    }

    @Test
    @DisplayName("A change between read and write is read again instead of overwritten")
    void retriesAConflict() {
        when(mockDatabase.getProgress(keyId, "miner"))
            .thenReturn(CompletableFuture.completedFuture(Optional.of(new ProfessionProgressRecord(1, 0))))
            .thenAnswer(call -> CompletableFuture.completedFuture(Optional.of(stored)));

        provider.addExp(playerId, "miner", 5).join();

        assertProgress(stored, 1, 95);
        verify(mockDatabase, times(2)).replaceProgress(any(), any(), any(), any());
    }

    @Test
    @DisplayName("A failed read writes nothing, and the EXP is stored by the next try")
    void keepsExpThatWasNotStored() {
        CompletableFuture<Optional<ProfessionProgress>> down = CompletableFuture.failedFuture(new IllegalStateException("down"));
        when(mockDatabase.getProgress(keyId, "miner")).thenReturn(down)
            .thenAnswer(call -> CompletableFuture.completedFuture(Optional.of(stored)));

        assertTrue(provider.addExp(playerId, "miner", 4).isCompletedExceptionally());
        verify(mockDatabase, never()).replaceProgress(any(), any(), any(), any());
        assertProgress(shown(), 1, 94);

        provider.retryExp();
        assertProgress(stored, 1, 94);
        assertProgress(shown(), 1, 94);
        provider.retryExp();
        assertProgress(stored, 1, 94);
    }

    @Test
    @DisplayName("Points of a stored level that could not be paid are paid later, once")
    void keepsPointsThatWereNotPaid() {
        doReturn(CompletableFuture.failedFuture(new IllegalStateException("down"))).doAnswer(call -> {
            points += call.<Integer>getArgument(1);
            return CompletableFuture.completedFuture(null);
        }).when(server).giveStatPoints(any(), anyInt());

        provider.addExp(playerId, "miner", 10);
        provider.retryExp();
        provider.retryExp();

        assertProgress(stored, 2, 0);
        assertEquals(BaseProfession.STAT_POINTS_PER_LEVEL, points);
        verify(server, times(2)).giveStatPoints(any(), anyInt());
    }

    @Test
    @DisplayName("Gains made while a write waits are stored together")
    void gainsAreStoredTogether() {
        CompletableFuture<Void> slow = new CompletableFuture<>();
        when(mockDatabase.setActiveProfession(keyId, "miner")).thenReturn(slow);
        provider.setActiveProfession(playerId, "miner");

        for (int i = 0; i < 5; i++) {
            provider.addExp(playerId, "miner", 1);
        }
        assertProgress(shown(), 1, 95);
        slow.complete(null);

        assertProgress(stored, 1, 95);
        verify(mockDatabase).replaceProgress(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Stat points of a key that was taken off wait for that key")
    void pointsWaitForTheirKey() {
        CompletableFuture<Boolean> slow = new CompletableFuture<>();
        doAnswer(call -> slow).when(mockDatabase).replaceProgress(any(), any(), any(), any());
        provider.addExp(playerId, "miner", 10);
        provider.removeSession(playerId);
        slow.complete(true);

        verify(server, never()).giveStatPoints(any(), anyInt());

        loadSession("miner", stored);
        provider.retryExp();

        verify(server).giveStatPoints(eq(playerId), anyInt());
    }

    @Test
    @DisplayName("The level cap drops what is left")
    void theCap() {
        stored = new ProfessionProgressRecord(9, 0);
        provider.addExp(playerId, "miner", 1000).join();
        assertProgress(stored, 10, 0);
        provider.addExp(playerId, "miner", 1000).join();
        assertProgress(stored, 10, 0);
        verify(server).levelChanged(any(), any(), anyInt(), anyInt());
    }
}
