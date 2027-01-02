package io.github.mcoriax.mcidentityprofessions.api.model;

import java.util.UUID;

/**
 * What an online player wears, from RAM. Stats and live values are MCIdentity's session.
 *
 * @param playerUuid The player's UUID.
 * @param keyUuid The identity key the player wears, which owns the profession and its level.
 * @param professionCode The worn profession's code.
 * @param progress How far the player has levelled it.
 */
public record ProfessionSession(UUID playerUuid, UUID keyUuid, String professionCode, ProfessionProgress progress) {

    /** {@return this session wearing another profession} */
    public ProfessionSession withProfession(String professionCode, ProfessionProgress progress) {
        return new ProfessionSession(playerUuid, keyUuid, professionCode, progress);
    }

    /** {@return this session with new progress} */
    public ProfessionSession withProgress(ProfessionProgress progress) {
        return new ProfessionSession(playerUuid, keyUuid, professionCode, progress);
    }
}
