package io.github.mcoriax.mcidentityprofessions.common;

import java.util.List;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionWear;
import io.github.mcoriax.mcidentityprofessions.api.model.WearCause;
import io.github.mcoriax.mcidentityprofessions.api.model.WearTotal;
import io.github.mcoriax.mcidentityprofessions.api.db.IMCIdentityProfessionsDB;
import io.github.mcoriax.mcidentityprofessions.api.model.Profession;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionProgress;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * Puts the calls of each player to a storage backend in order, so a read sees
 * every write made before it and the newest value is the one that stays.
 */
final class OrderedPlayerDB implements IMCIdentityProfessionsDB {

    private static final long STOP_WAIT_SECONDS = 10L;

    private final IMCIdentityProfessionsDB database;
    private final PlayerQueue queue = new PlayerQueue();

    OrderedPlayerDB(IMCIdentityProfessionsDB database) {
        this.database = database;
    }

    /**
     * Runs several calls for one player as one turn, so no other call comes between them.
     * @param playerUuid The player's UUID.
     * @param work Gets the storage to call. It must not use this object, which would wait for itself.
     * @param <T> The result type.
     * @return The outcome of the work.
     */
    <T> CompletableFuture<T> inOneTurn(UUID playerUuid, Function<IMCIdentityProfessionsDB, CompletableFuture<T>> work) {
        return queue.run(playerUuid, () -> work.apply(database));
    }

    @Override
    public CompletableFuture<Void> updateProgress(UUID playerUuid, String professionCode, ProfessionProgress progress) {
        return queue.run(playerUuid, () -> database.updateProgress(playerUuid, professionCode, progress));
    }

    @Override
    public CompletableFuture<Boolean> replaceProgress(UUID playerUuid, String professionCode,
                                                      Optional<ProfessionProgress> expected, ProfessionProgress progress) {
        return queue.run(playerUuid, () -> database.replaceProgress(playerUuid, professionCode, expected, progress));
    }



    @Override
    public CompletableFuture<Optional<ProfessionProgress>> getProgress(UUID playerUuid, String professionCode) {
        return queue.run(playerUuid, () -> database.getProgress(playerUuid, professionCode));
    }



    @Override
    public CompletableFuture<Optional<String>> getActiveProfession(UUID playerUuid) {
        return queue.run(playerUuid, () -> database.getActiveProfession(playerUuid));
    }

    @Override
    public CompletableFuture<Void> setActiveProfession(UUID playerUuid, String professionCode) {
        return queue.run(playerUuid, () -> database.setActiveProfession(playerUuid, professionCode));
    }

    @Override
    public CompletableFuture<Boolean> isDropOnDeath(String professionCode) {
        return database.isDropOnDeath(professionCode);
    }

    @Override
    public CompletableFuture<Boolean> setDropOnDeath(String professionCode, boolean dropOnDeath) {
        return database.setDropOnDeath(professionCode, dropOnDeath);
    }

    @Override
    public CompletableFuture<Boolean> recordWear(UUID playerUuid, String professionCode, WearCause cause) {
        return queue.run(playerUuid, () -> database.recordWear(playerUuid, professionCode, cause));
    }

    @Override
    public CompletableFuture<Void> addWornTime(UUID playerUuid, long seconds) {
        return queue.run(playerUuid, () -> database.addWornTime(playerUuid, seconds));
    }

    @Override
    public CompletableFuture<List<WearTotal>> getWearTotals(UUID playerUuid) {
        return database.getWearTotals(playerUuid);
    }

    @Override
    public CompletableFuture<List<ProfessionWear>> getWears(String professionCode, int limit) {
        return database.getWears(professionCode, limit);
    }



    @Override
    public CompletableFuture<Void> initializeSchema() {
        return database.initializeSchema();
    }

    @Override
    public CompletableFuture<Void> createProfession(String systemCode, String displayName) {
        return database.createProfession(systemCode, displayName);
    }

    @Override
    public CompletableFuture<Collection<Profession>> getProfessions() {
        return database.getProfessions();
    }

    /** Waits for the queued calls first: the backend accepts none once it closes. */
    @Override
    public void shutdown() {
        queue.drained().completeOnTimeout(null, STOP_WAIT_SECONDS, TimeUnit.SECONDS).join();
        database.shutdown();
    }
}
