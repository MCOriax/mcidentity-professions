package io.github.mcoriax.mcidentityprofessions.common;

import io.github.mcoriax.mcidentityprofessions.api.db.IMCIdentityProfessionsDB;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionDefinition;

import java.util.concurrent.CompletableFuture;

/**
 * Prepares storage: the schema, then every registered profession, one after another.
 *
 * <p>Internal: {@link MCIdentityProfessionsProvider} owns the one instance and is the way in.</p>
 */
final class ProfessionStorage {

    private final IMCIdentityProfessionsDB database;
    private final ProfessionRegistry professions;

    ProfessionStorage(IMCIdentityProfessionsDB database, ProfessionRegistry professions) {
        this.database = database;
        this.professions = professions;
    }

    CompletableFuture<Void> initialize() {
        CompletableFuture<Void> chain = database.initializeSchema();
        for (ProfessionDefinition profession : professions.all()) {
            chain = chain.thenCompose(v -> database.createProfession(profession.code(), profession.displayName()));
        }
        return chain;
    }
}
