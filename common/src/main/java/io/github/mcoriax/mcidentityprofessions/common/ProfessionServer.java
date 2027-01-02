package io.github.mcoriax.mcidentityprofessions.common;


import java.util.Optional;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * What {@link MCIdentityProfessionsProvider} asks of the running server. The {@code bukkit}
 * module implements it, and every call is safe on any thread.
 */
public interface ProfessionServer {

    /**
     * Registers professions as they are written in the settings.
     * @param professions The content of each profession by its key.
     */
    void registerProfessions(Map<String, ?> professions);




    /**
     * Awards an online player the EXP their worn profession gives for an action.
     * @param playerUuid The player's UUID.
     * @param action The action key.
     */
    void awardExp(UUID playerUuid, String action);

    /**
     * Awards an online player the EXP their worn profession gives for an action on a target.
     * @param playerUuid The player's UUID.
     * @param action The action key.
     * @param targetType The target.
     */
    void awardExp(UUID playerUuid, String action, String targetType);

    /**
     * Adds EXP to the profession an online player wears.
     * @param playerUuid The player's UUID.
     * @param exp The EXP.
     */
    void awardExp(UUID playerUuid, int exp);

    /**
     * Shows a player the profession they now wear, and runs its effects.
     * @param playerUuid The player's UUID.
     */
    void professionChanged(UUID playerUuid);

    /**
     * Tells a player about new levels, and their effects when they wear the profession.
     * @param playerUuid The player's UUID.
     * @param professionCode The profession that gained them.
     * @param from The level before.
     * @param to The level now.
     */
    void levelChanged(UUID playerUuid, String professionCode, int from, int to);

    /**
     * Gives a player the stat points of new levels. MCIdentity owns the stats.
     * @param playerUuid The player's UUID.
     * @param points The points, above 0.
     * @return A future that completes once they are stored, and fails when they were not.
     */
    CompletableFuture<Void> giveStatPoints(UUID playerUuid, int points);

    /**
     * @param playerUuid The player's UUID.
     * @return A future with the identity key the player wears, or empty. Professions and levels belong to it.
     */
    CompletableFuture<Optional<UUID>> wornKey(UUID playerUuid);
}
