package io.github.mcoriax.mcidentityprofessions.common.model;

import io.github.mcoriax.mcidentityprofessions.api.model.Profession;

/**
 * A profession as the storage backends return it.
 *
 * @param systemCode The profession system code.
 * @param displayName The profession display name.
 */
public record ConfiguredProfession(String systemCode, String displayName) implements Profession {

    /** {@inheritDoc} */
    @Override
    public String getSystemCode() {
        return systemCode;
    }

    /** {@inheritDoc} */
    @Override
    public String getDisplayName() {
        return displayName;
    }
}
