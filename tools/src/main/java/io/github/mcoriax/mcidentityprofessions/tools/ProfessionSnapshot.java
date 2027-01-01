package io.github.mcoriax.mcidentityprofessions.tools;

/**
 * A read-only copy of a player's worn profession, as plain data.
 *
 * @param professionCode The worn profession's system code.
 * @param professionName The worn profession's display name.
 * @param baseProfession Whether the worn profession is the base {@code player} profession.
 * @param level The worn profession's level.
 * @param maxLevel The profession's level cap; {@link Integer#MAX_VALUE} means no cap.
 * @param exp The EXP gathered towards the next level.
 * @param expPerLevel The EXP one level costs.
 */
public record ProfessionSnapshot(
    String professionCode,
    String professionName,
    boolean baseProfession,
    int level,
    int maxLevel,
    int exp,
    int expPerLevel
) {
}
