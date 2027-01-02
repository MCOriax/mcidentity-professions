package io.github.mcoriax.mcidentityprofessions.api.model;

/**
 * Why a profession was put on or taken off.
 */
public enum WearCause {
    /** The player chose it. */
    SELF,
    /** An operator, a reward or an AI tool set it. */
    SET,
    /** It was found already worn when the player joined. */
    JOINED,
    /** The player died and the profession drops on death. */
    DEATH
}
