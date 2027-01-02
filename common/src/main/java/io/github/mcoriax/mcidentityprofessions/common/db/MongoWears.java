package io.github.mcoriax.mcidentityprofessions.common.db;

import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionWear;
import io.github.mcoriax.mcidentityprofessions.api.model.WearCause;
import io.github.mcoriax.mcidentityprofessions.api.model.WearTotal;

import com.mongodb.client.MongoCollection;
import org.bson.Document;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * The collection {@code profession_wears}.
 */
final class MongoWears {

    private final MongoCollection<Document> collection;

    MongoWears(MongoCollection<Document> collection) {
        this.collection = collection;
    }

    boolean record(UUID player, String code, WearCause cause, long now) {
        Document open = collection.find(open(player)).first();
        String worn = open == null ? null : open.getString("profession_code");
        if (Objects.equals(worn, code)) {
            return false;
        }
        if (worn != null) {
            collection.updateMany(open(player), new Document("$set", new Document("removed_at", now)
                .append("removed_cause", cause.name()).append("replaced_by", code)));
        }
        if (code != null) {
            collection.insertOne(new Document("player_uuid", player.toString()).append("profession_code", code)
                .append("worn_at", now).append("worn_cause", cause.name()).append("removed_at", null)
                .append("played_seconds", 0L));
        }
        return true;
    }

    void addTime(UUID player, long seconds) {
        collection.updateMany(open(player), new Document("$inc", new Document("played_seconds", seconds)));
    }

    // shortcut: adds up in memory, move to an aggregation when a server holds very many wears.
    List<WearTotal> totals(UUID player) {
        Map<String, long[]> sums = new LinkedHashMap<>();
        Map<String, Set<String>> wearers = new LinkedHashMap<>();
        Document filter = player == null ? new Document() : new Document("player_uuid", player.toString());
        for (Document wear : collection.find(filter)) {
            String code = wear.getString("profession_code");
            long[] sum = sums.computeIfAbsent(code, key -> new long[2]);
            sum[0]++;
            sum[1] += wear.get("played_seconds", Number.class).longValue();
            wearers.computeIfAbsent(code, key -> new HashSet<>()).add(wear.getString("player_uuid"));
        }
        return sums.entrySet().stream()
            .map(e -> new WearTotal(e.getKey(), wearers.get(e.getKey()).size(), e.getValue()[0], e.getValue()[1]))
            .sorted(Comparator.comparingLong(WearTotal::playedSeconds).thenComparingLong(WearTotal::times)
                .reversed())
            .toList();
    }

    List<ProfessionWear> newest(String code, int limit) {
        List<ProfessionWear> wears = new ArrayList<>();
        for (Document wear : collection.find(new Document("profession_code", code))
                .sort(new Document("worn_at", -1)).limit(limit)) {
            Number removedAt = wear.get("removed_at", Number.class);
            String removedCause = wear.getString("removed_cause");
            wears.add(new ProfessionWear(UUID.fromString(wear.getString("player_uuid")), code,
                wear.get("worn_at", Number.class).longValue(), WearCause.valueOf(wear.getString("worn_cause")),
                removedAt == null ? null : removedAt.longValue(),
                removedCause == null ? null : WearCause.valueOf(removedCause), wear.getString("replaced_by"),
                wear.get("played_seconds", Number.class).longValue()));
        }
        return wears;
    }

    private static Document open(UUID player) {
        return new Document("player_uuid", player.toString()).append("removed_at", null);
    }
}
