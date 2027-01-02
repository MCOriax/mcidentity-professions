package io.github.mcoriax.mcidentityprofessions.common;

import java.util.List;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionWear;
import io.github.mcoriax.mcidentityprofessions.api.model.WearCause;
import io.github.mcoriax.mcidentityprofessions.api.model.WearTotal;
import io.github.mcoriax.mcidentityprofessions.api.db.IMCIdentityProfessionsDB;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionSession;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionDefinition;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionProgress;
import io.github.mcoriax.mcidentityprofessions.common.model.ProfessionProgressRecord;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.UnaryOperator;

/**
 * Keeps the stored character of a player and their RAM session in step.
 *
 * <p>Internal: {@link MCIdentityProfessionsProvider} owns the one instance and is the way in.</p>
 */
final class PlayerCharacters {

    private final OrderedPlayerDB database;
    private final SessionCache sessions;
    private final ProfessionServer server;

    PlayerCharacters(OrderedPlayerDB database, SessionCache sessions, ProfessionServer server) {
        this.database = database;
        this.sessions = sessions;
        this.server = server;
    }

    CompletableFuture<Void> setActiveProfession(UUID playerUuid, String professionCode) {
        String code = ProfessionDefinition.normalize(professionCode);
        return database.inOneTurn(playerUuid, db -> db.setActiveProfession(playerUuid, code)
                .thenCompose(v -> progressOrStarting(db, playerUuid, code))
                .thenAccept(progress -> sessions.update(playerUuid, session -> session.withProfession(code, progress))))
            .thenRun(() -> server.professionChanged(playerUuid));
    }

    CompletableFuture<Optional<ProfessionProgress>> getProgress(UUID playerUuid, String professionCode) {
        return database.getProgress(playerUuid, ProfessionDefinition.normalize(professionCode));
    }

    /** Every change reaches RAM only after storage accepted it, in the same turn, so RAM never holds an older value. */
    CompletableFuture<Void> updateProgress(UUID playerUuid, String professionCode, ProfessionProgress progress) {
        String code = ProfessionDefinition.normalize(professionCode);
        return database.inOneTurn(playerUuid, db -> db.updateProgress(playerUuid, code, progress)
            .thenRun(() -> sessions.update(playerUuid, session -> session.professionCode().equals(code)
                ? session.withProgress(progress) : session)));
    }






    CompletableFuture<Boolean> isDropOnDeath(String professionCode) {
        return database.isDropOnDeath(ProfessionDefinition.normalize(professionCode));
    }

    CompletableFuture<Boolean> setDropOnDeath(String professionCode, boolean dropOnDeath) {
        return database.setDropOnDeath(ProfessionDefinition.normalize(professionCode), dropOnDeath);
    }

    CompletableFuture<Boolean> recordWear(UUID playerUuid, String professionCode, WearCause cause) {
        String code = professionCode == null || BaseProfession.isBaseProfession(professionCode)
            ? null : ProfessionDefinition.normalize(professionCode);
        return database.recordWear(playerUuid, code, cause);
    }

    CompletableFuture<Void> addWornTime(UUID playerUuid, long seconds) {
        return database.addWornTime(playerUuid, seconds);
    }

    CompletableFuture<List<WearTotal>> getWearTotals(UUID playerUuid) {
        return database.getWearTotals(playerUuid);
    }

    CompletableFuture<List<ProfessionWear>> getWears(String professionCode, int limit) {
        return database.getWears(ProfessionDefinition.normalize(professionCode), limit);
    }

    /**
     * Puts a player online.
     * @param playerUuid The player's UUID.
     * @param liveValues Sets what the player has left of health, energy and food in a session where all are full.
     */
    CompletableFuture<ProfessionSession> loadSession(UUID playerUuid) {
        return database.inOneTurn(playerUuid, db -> db.getActiveProfession(playerUuid).thenCompose(stored -> {
            String code = ProfessionDefinition.normalize(stored.orElse(BaseProfession.CODE));
            return progressOrStarting(db, playerUuid, code).thenApply(progress -> {
                ProfessionSession session = new ProfessionSession(playerUuid, code, progress);
                sessions.put(session);
                return session;
            });
        })).thenApply(session -> {
            server.professionChanged(playerUuid);
            return session;
        });
    }


    /** A profession the player never wore has no stored progress. */
    private static CompletableFuture<ProfessionProgress> progressOrStarting(IMCIdentityProfessionsDB db, UUID playerUuid,
                                                                            String professionCode) {
        return db.getProgress(playerUuid, professionCode)
            .thenApply(opt -> opt.orElseGet(ProfessionProgressRecord::starting));
    }
}
