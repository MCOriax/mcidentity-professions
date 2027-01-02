package io.github.mcoriax.mcidentityprofessions.bukkit.profession;

import io.github.mcoriax.mcidentityprofessions.bukkit.MCIdentityProfessionsLifecycle;
import io.github.mcoriax.mcidentityprofessions.common.MCIdentityProfessionsProvider;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * Reads and writes drop_on_death as text, for {@code /profession dropondeath} and the AI tool.
 */
public final class DropOnDeathSetting {

    private DropOnDeathSetting() {
    }

    /**
     * @param lifecycle The services of the running plugin.
     * @param requestedCode The profession's code.
     * @param value {@code true} or {@code false}; empty to read.
     * @return The answer; a refusal starts with {@code Error:}.
     */
    public static CompletableFuture<String> apply(MCIdentityProfessionsLifecycle lifecycle, String requestedCode,
                                                  String value) {
        MCIdentityProfessionsProvider provider = lifecycle.provider();
        String code = requestedCode.trim().toLowerCase(Locale.ROOT);
        if (!provider.hasProfession(code)) {
            return CompletableFuture.completedFuture("Error: Profession '" + code + "' does not exist.");
        }
        if (value.isBlank()) {
            return provider.isDropOnDeath(code).thenApply(drops -> code + " drop_on_death is " + drops + ".");
        }
        if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
            return CompletableFuture.completedFuture("Error: The value is true or false.");
        }
        boolean drops = Boolean.parseBoolean(value);
        return provider.setDropOnDeath(code, drops).thenApply(stored -> stored
            ? code + " drop_on_death is now " + drops + "."
            : "Error: Profession '" + code + "' is not stored.");
    }
}
