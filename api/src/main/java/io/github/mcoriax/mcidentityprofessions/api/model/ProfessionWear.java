package io.github.mcoriax.mcidentityprofessions.api.model;

import java.util.UUID;

/**
 * One time a player wore a profession.
 *
 * @param playerUuid     Who wore it.
 * @param professionCode The profession.
 * @param wornAt         When it was put on, in epoch milliseconds.
 * @param wornCause      Why it was put on.
 * @param removedAt      When it was taken off; null while it is worn.
 * @param removedCause   Why it was taken off; null while it is worn.
 * @param replacedBy     The profession put on instead; null when none was.
 * @param playedSeconds  How long the player was online while wearing it.
 */
public record ProfessionWear(UUID playerUuid, String professionCode, long wornAt, WearCause wornCause,
                             Long removedAt, WearCause removedCause, String replacedBy, long playedSeconds) {
}
