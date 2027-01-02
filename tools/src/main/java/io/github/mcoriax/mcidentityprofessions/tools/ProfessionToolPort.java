package io.github.mcoriax.mcidentityprofessions.tools;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * What the identity tools need from the running server, as plain data.
 *
 * <p>Implemented by the platform module, so this module stays free of every
 * Bukkit, Paper, and Folia type. Implementations must not block the calling
 * thread and must not touch a player entity off its owning thread.</p>
 */
public interface ProfessionToolPort {

    /**
     * Checks whether a player is online on this server.
     * @param playerUuid The player's UUID.
     * @return A future holding true when the player is online.
     */
    CompletableFuture<Boolean> isOnlinePlayer(UUID playerUuid);

    /**
     * Reads the player's character and worn profession.
     * @param playerUuid The player's UUID.
     * @return A future holding the snapshot, or empty when the player's data is not loaded.
     */
    CompletableFuture<Optional<ProfessionSnapshot>> activeIdentity(UUID playerUuid);

    /**
     * Sets the profession an online player wears.
     * @param playerName The player's name.
     * @param professionCode The profession's code.
     * @return The answer for whoever asked; a refusal starts with {@code Error:}.
     */
    /** Sets whether death takes the profession off; an empty value reads it. */
    CompletableFuture<String> dropOnDeath(String professionCode, String value);

    CompletableFuture<String> setProfession(String playerName, String professionCode);

    /** The wearers of the profession when one is given, else the professions worn most by the player or by all. */
    CompletableFuture<String> usage(String playerName, String professionCode);
}
