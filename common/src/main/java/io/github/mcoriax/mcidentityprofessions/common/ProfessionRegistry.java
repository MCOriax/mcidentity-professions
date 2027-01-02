package io.github.mcoriax.mcidentityprofessions.common;

import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionDefinition;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The professions of this server, by code. It always holds the base profession,
 * and the first registration of a code wins.
 *
 * <p>Internal: {@link MCIdentityProfessionsProvider} owns the one instance and is the way in.</p>
 */
final class ProfessionRegistry {

    private static final ProfessionDefinition BASE = ProfessionDefinition.builder(BaseProfession.CODE)
        .displayName(BaseProfession.DISPLAY_NAME)
        .levels(BaseProfession.MAX_LEVEL, BaseProfession.EXP_PER_LEVEL)
        .build();

    private final Map<String, ProfessionDefinition> professions = new ConcurrentHashMap<>(Map.of(BASE.code(), BASE));

    /**
     * Registers a profession whose code is still free.
     * @param profession The profession.
     * @return false when the code is taken, and nothing changed.
     */
    boolean register(ProfessionDefinition profession) {
        return professions.putIfAbsent(profession.code(), profession) == null;
    }

    /**
     * Adds a profession or replaces the one with its code. The base profession stays as it is.
     * @param profession The profession.
     */
    void save(ProfessionDefinition profession) {
        professions.compute(profession.code(), (code, old) -> old == BASE ? BASE : profession);
    }

    /**
     * Removes a profession other than the base one.
     * @param code The code.
     */
    void remove(String code) {
        professions.computeIfPresent(ProfessionDefinition.normalize(code), (key, old) -> old == BASE ? BASE : null);
    }

    /**
     * Reports whether a profession exists.
     * @param code The code.
     * @return true when it is registered.
     */
    boolean contains(String code) {
        return professions.containsKey(ProfessionDefinition.normalize(code));
    }

    /**
     * Reads a profession. A player can still wear one whose file is gone, so an
     * unknown code gives a definition with the defaults.
     * @param code The code.
     * @return The profession.
     */
    ProfessionDefinition get(String code) {
        ProfessionDefinition profession = professions.get(ProfessionDefinition.normalize(code));
        return profession != null ? profession : ProfessionDefinition.builder(code).build();
    }

    /**
     * Lists every profession.
     * @return The base profession, then the others by code.
     */
    List<ProfessionDefinition> all() {
        return professions.values().stream()
            .sorted(Comparator.<ProfessionDefinition, Boolean>comparing(profession -> profession != BASE)
                .thenComparing(ProfessionDefinition::code))
            .toList();
    }
}
