package io.github.mcoriax.mcidentityprofessions.common;

import io.github.mcengine.mclibs.api.agent.AgentAccess;
import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcoriax.mcidentityprofessions.api.db.IMCIdentityProfessionsDB;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionProgress;
import org.junit.jupiter.api.BeforeEach;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Shared fixtures for {@link MCIdentityProfessionsProvider} tests.
 * <p>
 * The provider suite is split across focused subclasses (session, query,
 * mutation, state-proxy) to keep each file small; they all
 * share this mocked database and clean RAM state.
 * </p>
 */
abstract class ProviderTestSupport {

    protected IMCIdentityProfessionsDB mockDatabase;
    protected final ProfessionServer server = mock(ProfessionServer.class);
    protected MCIdentityProfessionsProvider provider;
    protected UUID playerId;

    @BeforeEach
    void setUpProvider() {
        mockDatabase = mock(IMCIdentityProfessionsDB.class);
        provider = new MCIdentityProfessionsProvider(mockDatabase, server, Logger.getAnonymousLogger(),
            new AgentAccess(new AgentsSettings(null, null), Optional::empty));
        playerId = UUID.randomUUID();
    }

    /** Puts a player online the way a join does. */
    protected void loadSession(String code, ProfessionProgress progress) {
        when(mockDatabase.getActiveProfession(playerId)).thenReturn(CompletableFuture.completedFuture(Optional.of(code)));
        when(mockDatabase.getProgress(playerId, code)).thenReturn(CompletableFuture.completedFuture(Optional.of(progress)));
        when(mockDatabase.updateProgress(any(), any(), any())).thenReturn(CompletableFuture.completedFuture(null));
        provider.loadSession(playerId).join();
    }
}
