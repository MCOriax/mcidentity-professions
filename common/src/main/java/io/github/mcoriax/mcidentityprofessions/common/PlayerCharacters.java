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
        return server.wornKey(playerUuid).thenCompose(worn -> {
            UUID key = worn.orElseThrow(() -> new IllegalStateException("The player wears no identity key"));
            return database.inOneTurn(key, db -> db.setActiveProfession(key, code)
                    .thenCompose(v -> progressOrStarting(db, key, code))
                    .thenAccept(progress -> sessions.update(playerUuid, session -> session.keyUuid().equals(key)
                        ? session.withProfession(code, progress) : session)))
                .thenRun(() -> server.professionChanged(playerUuid));
        });
    }

    CompletableFuture<Optional<String>> loadActiveProfession(UUID playerUuid) {
        return server.wornKey(playerUuid).thenCompose(worn -> worn.isEmpty()
            ? CompletableFuture.completedFuture(Optional.empty())
            : database.getActiveProfession(worn.get()));
    }

    CompletableFuture<Optional<ProfessionProgress>> getProgress(UUID playerUuid, String professionCode) {
        String code = ProfessionDefinition.normalize(professionCode);
        return server.wornKey(playerUuid).thenCompose(worn -> worn.isEmpty()
            ? CompletableFuture.completedFuture(Optional.empty())
            : database.getProgress(worn.get(), code));
    }

    CompletableFuture<Void> updateProgress(UUID playerUuid, String professionCode, ProfessionProgress progress) {
        String code = ProfessionDefinition.normalize(professionCode);
        return server.wornKey(playerUuid).thenCompose(worn -> {
            UUID key = worn.orElseThrow(() -> new IllegalStateException("The player wears no identity key"));
            return database.inOneTurn(key, db -> db.updateProgress(key, code, progress)
                .thenRun(() -> sessions.update(playerUuid, session -> session.keyUuid().equals(key)
                    && session.professionCode().equals(code) ? session.withProgress(progress) : session)));
        });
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

    CompletableFuture<Optional<ProfessionSession>> loadSession(UUID playerUuid) {
        return server.wornKey(playerUuid).thenCompose(worn -> {
            if (worn.isEmpty()) {
                sessions.remove(playerUuid);
                return CompletableFuture.completedFuture(Optional.empty());
            }
            UUID key = worn.get();
            return database.inOneTurn(key, db -> db.getActiveProfession(key).thenCompose(stored -> {
                String code = ProfessionDefinition.normalize(stored.orElse(BaseProfession.CODE));
                return progressOrStarting(db, key, code)
                    .thenApply(progress -> new ProfessionSession(playerUuid, key, code, progress));
            })).thenCompose(session -> server.wornKey(playerUuid).thenApply(now -> {
                // Taken off while loading, so this key's profession must not stay with the player.
                if (!now.equals(Optional.of(key))) {
                    return Optional.empty();
                }
                sessions.put(session);
                server.professionChanged(playerUuid);
                return Optional.of(session);
            }));
        });
    }

    /** A profession the player never wore has no stored progress. */
    private static CompletableFuture<ProfessionProgress> progressOrStarting(IMCIdentityProfessionsDB db, UUID playerUuid,
                                                                            String professionCode) {
        return db.getProgress(playerUuid, professionCode)
            .thenApply(opt -> opt.orElseGet(ProfessionProgressRecord::starting));
    }
}
