package io.github.mcoriax.mcidentityprofessions.bukkit;

import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionProgress;
import io.github.mcengine.mclibs.api.agent.AgentAccess;
import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcoriax.mcidentityprofessions.api.db.IMCIdentityProfessionsDB;
import io.github.mcoriax.mcidentityprofessions.common.ProfessionServer;
import io.github.mcoriax.mcidentityprofessions.common.MCIdentityProfessionsProvider;
import io.github.mcoriax.mcidentityprofessions.common.model.ProfessionProgressRecord;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A real provider over a mocked database that keeps the progress of one player, and a way to put a player online.
 */
public final class TestIdentity {

    public final IMCIdentityProfessionsDB database = mock(IMCIdentityProfessionsDB.class);
    public final ProfessionServer server = mock(ProfessionServer.class);
    public final MCIdentityProfessionsProvider provider =
        new MCIdentityProfessionsProvider(database, server, Logger.getAnonymousLogger(),
            new AgentAccess(new AgentsSettings(null, null), Optional::empty));

    private ProfessionProgress progress;

    public TestIdentity() {
        when(database.getProgress(any(), anyString()))
            .thenAnswer(call -> CompletableFuture.completedFuture(Optional.ofNullable(progress)));
        when(database.replaceProgress(any(), anyString(), any(), any())).thenAnswer(call -> {
            progress = call.getArgument(3);
            return CompletableFuture.completedFuture(true);
        });
    }

    public void join(UUID playerUuid, String professionCode, int level, int exp) {
        UUID keyUuid = UUID.randomUUID();
        when(server.wornKey(playerUuid)).thenReturn(CompletableFuture.completedFuture(Optional.of(keyUuid)));
        when(database.getActiveProfession(keyUuid)).thenReturn(CompletableFuture.completedFuture(Optional.of(professionCode)));
        this.progress = new ProfessionProgressRecord(level, exp);
        provider.loadSession(playerUuid).join();
    }
}
