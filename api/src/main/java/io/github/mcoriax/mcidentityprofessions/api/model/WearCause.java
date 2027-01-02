package io.github.mcoriax.mcidentityprofessions.api.model;

/**
 * Why a profession was put on or taken off. Death takes none off, so it is no cause.
 */
public enum WearCause {
    /** The player chose it. */
    SELF,
    /** An operator, a reward or an AI tool set it. */
    SET,
    /** It was found already worn when the player joined. */
    JOINED,

    /** An identity key that holds it was put on or taken off. */
    KEY,

    /** The identity key dropped when the player died. */
    DEATH
}
