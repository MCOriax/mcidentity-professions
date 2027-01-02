package io.github.mcoriax.mcidentityprofessions.common.central;

import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.net.URLEncoder;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionWear;
import io.github.mcoriax.mcidentityprofessions.api.model.WearCause;
import io.github.mcoriax.mcidentityprofessions.api.model.WearTotal;
import io.github.mcoriax.mcidentity.common.central.CentralStorageClient;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.mcengine.mclibs.common.central.CentralServerException;
import io.github.mcengine.mclibs.common.http.RestClient;
import io.github.mcoriax.mcidentityprofessions.api.db.IMCIdentityProfessionsDB;
import io.github.mcoriax.mcidentityprofessions.api.model.Profession;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionProgress;
import io.github.mcoriax.mcidentityprofessions.common.model.ConfiguredProfession;
import io.github.mcoriax.mcidentityprofessions.common.model.ProfessionProgressRecord;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Central server implementation of {@link IMCIdentityProfessionsDB}.
 *
 * <p>Instead of opening a database connection, every operation is a JSON call
 * to the MCIdentity central REST server, which owns the data for the whole
 * network. One {@link CentralStorageClient} serves every request asynchronously,
 * so the game thread is never blocked. Every player
 * resource lives under {@code /v1/players/{playerUuid}}.</p>
 *
 * <p>A failed call fails its future.</p>
 */
public class ProfessionCentralServer implements IMCIdentityProfessionsDB {

    /**
     * Base path of every player resource.
     */
    private static final String PATH_PLAYERS = "/v1/players/";
    private static final String PATH_WEARS = "/v1/profession-wears";

    /**
     * The stats resource below a player.
     */
    private static final int NOT_FOUND = 404;
    private static final int CONFLICT = 409;

    /**
     * The pooled HTTP client carrying the API key.
     */
    private final CentralStorageClient http;

    /**
     * Creates the client for a central server.
     * @param baseUrl The server's base URL.
     * @param token The API key: an issued key, which signs every request, or the master key.
     * @param timeoutSeconds The request timeout.
     */
    public ProfessionCentralServer(String baseUrl, String token, int timeoutSeconds) {
        this.http = new CentralStorageClient(baseUrl, token, timeoutSeconds);
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Void> initializeSchema() {
        return http.checkHealth();
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Void> createProfession(String systemCode, String displayName) {
        JsonObject body = new JsonObject();
        body.addProperty("systemCode", systemCode);
        body.addProperty("displayName", displayName);
        return http.write("POST", "/v1/professions", body);
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Collection<Profession>> getProfessions() {
        return http.read("/v1/professions", Collections.emptyList(), json -> {
            List<Profession> professions = new ArrayList<>();
            for (JsonElement element : json.getAsJsonArray()) {
                JsonObject o = element.getAsJsonObject();
                professions.add(new ConfiguredProfession(o.get("systemCode").getAsString(), o.get("displayName").getAsString()));
            }
            return professions;
        });
    }


    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Optional<ProfessionProgress>> getProgress(UUID playerUuid, String professionCode) {
        return http.readOrThrow(progressPath(playerUuid, professionCode), Optional.empty(), json -> {
            JsonObject o = json.getAsJsonObject();
            return Optional.of(new ProfessionProgressRecord(o.get("level").getAsInt(), o.get("exp").getAsInt()));
        });
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Void> updateProgress(UUID playerUuid, String professionCode, ProfessionProgress progress) {
        return http.write("PUT", progressPath(playerUuid, professionCode), toProgressJson(progress));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Boolean> replaceProgress(UUID playerUuid, String professionCode,
                                                      Optional<ProfessionProgress> expected, ProfessionProgress progress) {
        JsonObject body = toProgressJson(progress);
        // shortcut: the server has no "only when absent", so two servers that store the first progress at the
        // same moment keep one of them; ask for such a flag when that matters.
        expected.ifPresent(read -> body.add("expected", toProgressJson(read)));
        return change("PUT", progressPath(playerUuid, professionCode), body).thenApply(Optional::isPresent);
    }


    /** Sends a conditional change: the answer, or empty when the server refused it (409) or has no such player (404). */
    private CompletableFuture<Optional<String>> change(String method, String path, JsonObject body) {
        return http.send(method, path, body).thenApply(response -> {
            if (response.statusCode() == CONFLICT || response.statusCode() == NOT_FOUND) {
                return Optional.empty();
            }
            if (response.statusCode() / 100 != 2) {
                throw new CentralServerException(method, path, response.statusCode());
            }
            return Optional.of(response.body());
        });
    }



    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Optional<String>> getActiveProfession(UUID playerUuid) {
        return http.readOrThrow(PATH_PLAYERS + playerUuid + "/profession", Optional.empty(),
            json -> Optional.of(json.getAsJsonObject().get("professionCode").getAsString()));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Void> setActiveProfession(UUID playerUuid, String professionCode) {
        JsonObject body = new JsonObject();
        body.addProperty("professionCode", professionCode);
        return http.write("PUT", PATH_PLAYERS + playerUuid + "/profession", body);
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Boolean> isDropOnDeath(String professionCode) {
        return http.readOrThrow(dropPath(professionCode), false,
            json -> json.getAsJsonObject().get("dropOnDeath").getAsBoolean());
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Boolean> setDropOnDeath(String professionCode, boolean dropOnDeath) {
        JsonObject body = new JsonObject();
        body.addProperty("dropOnDeath", dropOnDeath);
        return change("PUT", dropPath(professionCode), body).thenApply(Optional::isPresent);
    }

    private static String dropPath(String professionCode) {
        return "/v1/professions/" + URLEncoder.encode(professionCode, StandardCharsets.UTF_8) + "/drop-on-death";
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Boolean> recordWear(UUID playerUuid, String professionCode, WearCause cause) {
        JsonObject body = new JsonObject();
        body.addProperty("playerUuid", playerUuid.toString());
        body.addProperty("professionCode", professionCode);
        body.addProperty("cause", cause.name());
        return change("POST", PATH_WEARS, body).thenApply(answer -> answer.isPresent()
            && JsonParser.parseString(answer.get()).getAsJsonObject().get("changed").getAsBoolean());
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<Void> addWornTime(UUID playerUuid, long seconds) {
        JsonObject body = new JsonObject();
        body.addProperty("playerUuid", playerUuid.toString());
        body.addProperty("seconds", seconds);
        return http.write("POST", PATH_WEARS + "/time", body);
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<List<WearTotal>> getWearTotals(UUID playerUuid) {
        String query = playerUuid == null ? "" : "?player=" + playerUuid;
        return http.readOrThrow(PATH_WEARS + "/totals" + query, List.of(), json -> WearJson.totals(json));
    }

    /** {@inheritDoc} */
    @Override
    public CompletableFuture<List<ProfessionWear>> getWears(String professionCode, int limit) {
        String query = "?profession=" + URLEncoder.encode(professionCode, StandardCharsets.UTF_8) + "&limit=" + limit;
        return http.readOrThrow(PATH_WEARS + query, List.of(), json -> WearJson.wears(json));
    }



    /**
     * Pings the server's health endpoint, which also wakes a cold server.
     * @return A future with true when the server answers.
     */
    public CompletableFuture<Boolean> pingHealth() {
        return http.pingHealth();
    }

    /** {@inheritDoc} */
    @Override
    public void shutdown() {
        http.close();
    }

    // --- Internal helpers ---

    /**
     * Builds the path of one profession's progress.
     * @param playerUuid The player's UUID.
     * @param professionCode The profession's system code.
     * @return The path.
     */
    private static String progressPath(UUID playerUuid, String professionCode) {
        return PATH_PLAYERS + playerUuid + "/professions/"
            + RestClient.encode(professionCode) + "/progress";
    }

    private static JsonObject toProgressJson(ProfessionProgress progress) {
        JsonObject body = new JsonObject();
        body.addProperty("level", progress.getLevel());
        body.addProperty("exp", progress.getExp());
        return body;
    }


}
