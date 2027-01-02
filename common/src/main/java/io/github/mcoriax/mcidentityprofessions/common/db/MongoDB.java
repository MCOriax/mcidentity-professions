package io.github.mcoriax.mcidentityprofessions.common.db;

import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionWear;
import io.github.mcoriax.mcidentityprofessions.api.model.WearCause;
import io.github.mcoriax.mcidentityprofessions.api.model.WearTotal;
import io.github.mcoriax.mcidentity.common.db.DatabaseWorker;
import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.MongoWriteException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.UpdateOptions;
import io.github.mcoriax.mcidentityprofessions.api.db.IMCIdentityProfessionsDB;
import io.github.mcoriax.mcidentityprofessions.api.model.Profession;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionProgress;
import io.github.mcoriax.mcidentityprofessions.common.model.ConfiguredProfession;
import org.bson.Document;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static io.github.mcoriax.mcidentityprofessions.common.db.MongoDocuments.COLLECTION_ACTIVE;
import static io.github.mcoriax.mcidentityprofessions.common.db.MongoDocuments.COLLECTION_WEARS;
import static io.github.mcoriax.mcidentityprofessions.common.db.MongoDocuments.COLLECTION_PROFESSIONS;
import static io.github.mcoriax.mcidentityprofessions.common.db.MongoDocuments.COLLECTION_PROGRESS;
import static io.github.mcoriax.mcidentityprofessions.common.db.MongoDocuments.FIELD_ACTIVE_PROFESSION;
import static io.github.mcoriax.mcidentityprofessions.common.db.MongoDocuments.FIELD_DISPLAY_NAME;
import static io.github.mcoriax.mcidentityprofessions.common.db.MongoDocuments.FIELD_EXP;
import static io.github.mcoriax.mcidentityprofessions.common.db.MongoDocuments.FIELD_LEVEL;
import static io.github.mcoriax.mcidentityprofessions.common.db.MongoDocuments.FIELD_SYSTEM_CODE;

/**
 * MongoDB implementation of {@link IMCIdentityProfessionsDB}.
 *
 * <p>Each player has one document in {@code player_stats} and one in
 * {@code player_professions}, both keyed by the player UUID, and one document
 * per profession they have worn in {@code player_profession_progress}. The
 * profession registry lives in {@code identity_professions}. Every operation
 * runs asynchronously on a dedicated daemon executor.</p>
 *
 * <p>A failed call is logged and fails its future.</p>
 */
public class MongoDB implements IMCIdentityProfessionsDB {

    /**
     * Logger for read and write failures.
     */
    private static final Logger LOGGER = Logger.getLogger(MongoDB.class.getName());

    /** How long an answer may take, so a connection that died cannot hold a worker thread for ever. */
    private static final int ANSWER_SECONDS = 30;

    private static final int DUPLICATE_KEY = 11000;

    /**
     * The client this backend opened, or null when the database was handed in.
     */
    private final MongoClient mongoClient;

    /**
     * The database holding every collection.
     */
    private final MongoDatabase database;

    /**
     * Runs every operation off the game thread.
     */
    private final DatabaseWorker worker = new DatabaseWorker(4, "MCIdentityProfessions-MongoDB", LOGGER, RuntimeException.class);

    /**
     * Connects to a MongoDB deployment.
     * @param uri The connection string.
     * @param dbName The database name.
     */
    public MongoDB(String uri, String dbName) {
        this.mongoClient = MongoClients.create(MongoClientSettings.builder()
            // Below the connection string, so an address may still set its own time.
            .applyToSocketSettings(socket -> socket.readTimeout(ANSWER_SECONDS, TimeUnit.SECONDS))
            .applyConnectionString(new ConnectionString(uri)).build());
        this.database = this.mongoClient.getDatabase(dbName);
    }

    /**
     * Uses an already opened database, for tests.
     * @param database The database.
     */
    protected MongoDB(MongoDatabase database) {
        this.mongoClient = null;
        this.database = database;
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Void> initializeSchema() {
        return worker.writeOrThrow(() -> MongoSchema.initialize(database), "Failed to initialize the MongoDB schema");
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Void> createProfession(String systemCode, String displayName) {
        return worker.write(() -> database.getCollection(COLLECTION_PROFESSIONS).updateOne(
            Filters.eq(FIELD_SYSTEM_CODE, systemCode),
            new Document("$set", MongoDocuments.professionEntry(systemCode, displayName)),
            new UpdateOptions().upsert(true)));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Collection<Profession>> getProfessions() {
        return worker.read(Collections.emptyList(), () -> {
            List<Profession> professions = new ArrayList<>();
            for (Document doc : database.getCollection(COLLECTION_PROFESSIONS).find()) {
                professions.add(new ConfiguredProfession(doc.getString(FIELD_SYSTEM_CODE), doc.getString(FIELD_DISPLAY_NAME)));
            }
            return professions;
        });
    }


    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Optional<ProfessionProgress>> getProgress(UUID playerUuid, String professionCode) {
        return worker.readOrThrow(() -> {
            Document doc = database.getCollection(COLLECTION_PROGRESS)
                .find(MongoDocuments.byProgress(playerUuid, professionCode)).first();
            return doc == null ? Optional.empty() : Optional.of(MongoDocuments.readProgress(doc));
        });
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Void> updateProgress(UUID playerUuid, String professionCode, ProfessionProgress progress) {
        return worker.write(() -> database.getCollection(COLLECTION_PROGRESS).updateOne(
            MongoDocuments.byProgress(playerUuid, professionCode),
            new Document("$set", MongoDocuments.toProgressDocument(progress)),
            new UpdateOptions().upsert(true)));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Boolean> replaceProgress(UUID playerUuid, String professionCode,
                                                      Optional<ProfessionProgress> expected, ProfessionProgress progress) {
        return worker.readOrThrow(() -> expected.isEmpty() ? insertProgress(playerUuid, professionCode, progress)
            : database.getCollection(COLLECTION_PROGRESS).updateOne(
                Filters.and(MongoDocuments.byProgress(playerUuid, professionCode),
                    Filters.eq(FIELD_LEVEL, expected.get().getLevel()), Filters.eq(FIELD_EXP, expected.get().getExp())),
                new Document("$set", MongoDocuments.toProgressDocument(progress))).getMatchedCount() == 1);
    }

    private boolean insertProgress(UUID playerUuid, String professionCode, ProfessionProgress progress) {
        try {
            return database.getCollection(COLLECTION_PROGRESS).updateOne(
                MongoDocuments.byProgress(playerUuid, professionCode),
                new Document("$setOnInsert", MongoDocuments.toProgressDocument(progress)),
                new UpdateOptions().upsert(true)).getUpsertedId() != null;
        } catch (MongoWriteException e) {
            if (e.getCode() == DUPLICATE_KEY) {
                return false;
            }
            throw e;
        }
    }




    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Optional<String>> getActiveProfession(UUID playerUuid) {
        return worker.readOrThrow(() -> {
            Document doc = database.getCollection(COLLECTION_ACTIVE).find(MongoDocuments.byPlayer(playerUuid)).first();
            return doc == null ? Optional.empty() : Optional.ofNullable(doc.getString(FIELD_ACTIVE_PROFESSION));
        });
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Void> setActiveProfession(UUID playerUuid, String professionCode) {
        return worker.write(() -> database.getCollection(COLLECTION_ACTIVE).updateOne(
            MongoDocuments.byPlayer(playerUuid),
            new Document("$set", MongoDocuments.activeProfession(professionCode)),
            new UpdateOptions().upsert(true)));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Boolean> isDropOnDeath(String professionCode) {
        return worker.read(false, () -> {
            Document found = database.getCollection(COLLECTION_PROFESSIONS)
                .find(Filters.eq(FIELD_SYSTEM_CODE, professionCode)).first();
            return found != null && found.getBoolean("drop_on_death", false);
        });
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Boolean> setDropOnDeath(String professionCode, boolean dropOnDeath) {
        return worker.read(false, () -> database.getCollection(COLLECTION_PROFESSIONS).updateOne(
            Filters.eq(FIELD_SYSTEM_CODE, professionCode),
            new Document("$set", new Document("drop_on_death", dropOnDeath))).getMatchedCount() > 0);
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Boolean> recordWear(UUID playerUuid, String professionCode, WearCause cause) {
        return worker.read(false, () -> wears().record(playerUuid, professionCode, cause, System.currentTimeMillis()));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Void> addWornTime(UUID playerUuid, long seconds) {
        return worker.write(() -> wears().addTime(playerUuid, seconds));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<List<WearTotal>> getWearTotals(UUID playerUuid) {
        return worker.read(List.of(), () -> wears().totals(playerUuid));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<List<ProfessionWear>> getWears(String professionCode, int limit) {
        return worker.read(List.of(), () -> wears().newest(professionCode, limit));
    }

    private MongoWears wears() {
        return new MongoWears(database.getCollection(COLLECTION_WEARS));
    }



    /** {@inheritDoc} */
    @Override
    public void shutdown() {
        worker.shutdown();
        if (mongoClient != null) {
            mongoClient.close();
        }
    }
}
