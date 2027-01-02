package io.github.mcoriax.mcidentityprofessions.api.db;

import io.github.mcoriax.mcidentityprofessions.api.model.Profession;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionProgress;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionWear;
import io.github.mcoriax.mcidentityprofessions.api.model.WearCause;
import io.github.mcoriax.mcidentityprofessions.api.model.WearTotal;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The storage contract every MCIdentity backend implements.
 *
 * <p>Everything a player owns is keyed by the player's own UUID: the profession
 * they wear, their stats and unspent stat points, and, together with a
 * profession code, the level and experience of each profession they have worn.
 * Professions live in a shared registry keyed by system code.</p>
 *
 * <p>A call that failed fails its future, so an outage is never mistaken for
 * "nothing stored". Only {@link #getProfessions()} answers an empty collection.</p>
 *
 * <p>Several servers may share one storage. Relative changes
 * ({@link #changeStats}, {@link #addStat}) and {@link #replaceProgress} are atomic;
 * {@link #updateStats} and {@link #updateProgress} overwrite whatever is stored.</p>
 */
public interface IMCIdentityProfessionsDB {

    /**
     * Creates the schema when it is missing and migrates a 4.x schema, where a
     * player's primary identity already used their player UUID, into the
     * player keyed tables.
     * @return A future that completes once the schema is ready.
     */
    CompletableFuture<Void> initializeSchema();

    /**
     * Registers a profession when it is not stored yet.
     * @param systemCode The unique system code.
     * @param displayName The display name.
     * @return A future that completes once the profession is stored.
     */
    CompletableFuture<Void> createProfession(String systemCode, String displayName);

    /**
     * Retrieves every registered profession.
     * @return A future with the professions.
     */
    CompletableFuture<Collection<Profession>> getProfessions();


    /**
     * Retrieves how far a player has levelled one profession.
     * @param playerUuid The player's UUID.
     * @param professionCode The profession's system code.
     * @return A future with the progress, or empty when the player never wore it.
     */
    CompletableFuture<Optional<ProfessionProgress>> getProgress(UUID playerUuid, String professionCode);

    /**
     * Stores how far a player has levelled one profession, inserting the row
     * the first time.
     * @param playerUuid The player's UUID.
     * @param professionCode The profession's system code.
     * @param progress The new progress.
     * @return A future that completes once the write finishes.
     */
    CompletableFuture<Void> updateProgress(UUID playerUuid, String professionCode, ProfessionProgress progress);

    /**
     * Stores progress only when the stored one is still what the caller read.
     * @param playerUuid The player's UUID.
     * @param professionCode The profession's system code.
     * @param expected What the caller read, or empty when nothing was stored.
     * @param progress The new progress.
     * @return A future with false when something else is stored by now, and nothing changed.
     */
    CompletableFuture<Boolean> replaceProgress(UUID playerUuid, String professionCode,
                                               Optional<ProfessionProgress> expected, ProfessionProgress progress);



    /**
     * Reads the profession a player wears.
     * @param playerUuid The player's UUID.
     * @return A future with the profession code, or empty when none is stored.
     */
    CompletableFuture<Optional<String>> getActiveProfession(UUID playerUuid);

    /**
     * Stores the profession a player wears, replacing the previous one.
     * @param playerUuid The player's UUID.
     * @param professionCode The profession's system code.
     * @return A future that completes once the write finishes.
     */
    CompletableFuture<Void> setActiveProfession(UUID playerUuid, String professionCode);

    /**
     * Whether a player who dies loses this profession. False until an operator sets it.
     * @param professionCode The profession.
     * @return A future with the stored value; false for an unknown profession.
     */
    CompletableFuture<Boolean> isDropOnDeath(String professionCode);

    /**
     * Sets whether a player who dies loses this profession.
     * @param professionCode The profession.
     * @param dropOnDeath The new value.
     * @return A future with false when no such profession is stored.
     */
    CompletableFuture<Boolean> setDropOnDeath(String professionCode, boolean dropOnDeath);

    /**
     * Records what a player wears now: the open wear of another profession is ended and one of this
     * profession is started. Nothing changes when it is already the open one.
     * @param playerUuid The player's UUID.
     * @param professionCode The profession now worn; null for none.
     * @param cause Why.
     * @return A future with true when something changed.
     */
    CompletableFuture<Boolean> recordWear(UUID playerUuid, String professionCode, WearCause cause);

    /**
     * Adds online time to what the player wears; nothing when they wear none.
     * @param playerUuid The player's UUID.
     * @param seconds The time to add.
     * @return A future that completes once it is stored.
     */
    CompletableFuture<Void> addWornTime(UUID playerUuid, long seconds);

    /**
     * Totals per profession, the most played first.
     * @param playerUuid Only this player's wears; null for all players.
     * @return The totals.
     */
    CompletableFuture<List<WearTotal>> getWearTotals(UUID playerUuid);

    /**
     * The newest wears of a profession.
     * @param professionCode The profession.
     * @param limit The most to return.
     * @return The wears, newest first.
     */
    CompletableFuture<List<ProfessionWear>> getWears(String professionCode, int limit);




    /**
     * Releases the backend's threads and connections.
     */
    void shutdown();
}
