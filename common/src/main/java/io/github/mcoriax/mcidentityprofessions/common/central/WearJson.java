package io.github.mcoriax.mcidentityprofessions.common.central;

import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionWear;
import io.github.mcoriax.mcidentityprofessions.api.model.WearCause;
import io.github.mcoriax.mcidentityprofessions.api.model.WearTotal;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Reads the wear answers of the central server.
 */
final class WearJson {

    private WearJson() {
    }

    static List<WearTotal> totals(JsonElement json) {
        List<WearTotal> totals = new ArrayList<>();
        for (JsonElement element : json.getAsJsonArray()) {
            JsonObject row = element.getAsJsonObject();
            totals.add(new WearTotal(row.get("professionCode").getAsString(), row.get("wearers").getAsLong(),
                row.get("times").getAsLong(), row.get("playedSeconds").getAsLong()));
        }
        return totals;
    }

    static List<ProfessionWear> wears(JsonElement json) {
        List<ProfessionWear> wears = new ArrayList<>();
        for (JsonElement element : json.getAsJsonArray()) {
            JsonObject row = element.getAsJsonObject();
            String removedCause = text(row, "removedCause");
            wears.add(new ProfessionWear(UUID.fromString(row.get("playerUuid").getAsString()),
                row.get("professionCode").getAsString(), row.get("wornAt").getAsLong(),
                WearCause.valueOf(row.get("wornCause").getAsString()),
                present(row, "removedAt") ? row.get("removedAt").getAsLong() : null,
                removedCause == null ? null : WearCause.valueOf(removedCause), text(row, "replacedBy"),
                row.get("playedSeconds").getAsLong()));
        }
        return wears;
    }

    private static boolean present(JsonObject row, String name) {
        return row.has(name) && !row.get(name).isJsonNull();
    }

    private static String text(JsonObject row, String name) {
        return present(row, name) ? row.get(name).getAsString() : null;
    }
}
