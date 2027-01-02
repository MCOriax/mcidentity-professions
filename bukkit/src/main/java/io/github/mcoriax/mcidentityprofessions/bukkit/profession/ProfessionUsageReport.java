package io.github.mcoriax.mcidentityprofessions.bukkit.profession;

import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionWear;
import io.github.mcoriax.mcidentityprofessions.api.model.WearTotal;
import io.github.mcoriax.mcidentityprofessions.bukkit.MCIdentityProfessionsLifecycle;
import io.github.mcoriax.mcidentityprofessions.common.MCIdentityProfessionsProvider;
import org.bukkit.Bukkit;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The wear history as text, for {@code /profession usage}, {@code /profession wearers} and the AI tool.
 */
public final class ProfessionUsageReport {

    private static final int NEWEST = 10;

    private ProfessionUsageReport() {
    }

    /**
     * The professions worn most, of one player or of all players.
     * @param lifecycle The services of the running plugin.
     * @param playerName The player; null or empty for all players.
     * @return The text; a refusal starts with {@code Error:}.
     */
    public static CompletableFuture<String> usage(MCIdentityProfessionsLifecycle lifecycle, String playerName) {
        MCIdentityProfessionsProvider provider = lifecycle.provider();
        if (playerName == null || playerName.isBlank()) {
            return provider.getWearTotals(null).thenApply(totals -> totals("All players", totals, true));
        }
        CompletableFuture<UUID> id = new CompletableFuture<>();
        // Looking a name up can reach the web, so not on a game thread.
        lifecycle.scheduler().runAsync(() -> id.complete(Bukkit.getOfflinePlayer(playerName.trim()).getUniqueId()));
        return id.thenCompose(provider::getWearTotals)
            .thenApply(totals -> totals(playerName.trim(), totals, false));
    }

    /**
     * How many players have worn a profession, and who wore it last.
     * @param lifecycle The services of the running plugin.
     * @param requestedCode The profession's code.
     * @return The text; a refusal starts with {@code Error:}.
     */
    public static CompletableFuture<String> wearers(MCIdentityProfessionsLifecycle lifecycle, String requestedCode) {
        MCIdentityProfessionsProvider provider = lifecycle.provider();
        String code = requestedCode.trim().toLowerCase(java.util.Locale.ROOT);
        if (!provider.hasProfession(code)) {
            return CompletableFuture.completedFuture("Error: Profession '" + code + "' does not exist.");
        }
        return provider.getWearTotals(null).thenCompose(totals -> provider.getWears(code, NEWEST)
            .thenApply(wears -> wearers(code, totals, wears)));
    }

    static String totals(String who, List<WearTotal> totals, boolean withWearers) {
        if (totals.isEmpty()) {
            return who + ": no profession has been worn yet.";
        }
        StringBuilder out = new StringBuilder(who).append(", most played first:");
        for (WearTotal total : totals) {
            out.append("\n- ").append(total.professionCode()).append(": ").append(duration(total.playedSeconds()))
                .append(", worn ").append(total.times()).append(" times");
            if (withWearers) {
                out.append(" by ").append(total.wearers()).append(" players");
            }
        }
        return out.toString();
    }

    private static String wearers(String code, List<WearTotal> totals, List<ProfessionWear> wears) {
        WearTotal total = totals.stream().filter(t -> t.professionCode().equals(code)).findFirst()
            .orElse(new WearTotal(code, 0, 0, 0));
        StringBuilder out = new StringBuilder(code).append(": worn by ").append(total.wearers())
            .append(" players, ").append(total.times()).append(" times, ")
            .append(duration(total.playedSeconds())).append(" played.");
        for (ProfessionWear wear : wears) {
            String name = Bukkit.getOfflinePlayer(wear.playerUuid()).getName();
            out.append("\n- ").append(name == null ? wear.playerUuid() : name)
                .append(": on ").append(time(wear.wornAt())).append(" (").append(wear.wornCause()).append(')');
            if (wear.removedAt() != null) {
                out.append(", off ").append(time(wear.removedAt())).append(" (").append(wear.removedCause());
                if (wear.replacedBy() != null) {
                    out.append(", for ").append(wear.replacedBy());
                }
                out.append(')');
            }
            out.append(", ").append(duration(wear.playedSeconds())).append(" played");
        }
        return out.toString();
    }

    private static String time(long millis) {
        return Instant.ofEpochMilli(millis).truncatedTo(ChronoUnit.SECONDS).toString();
    }

    static String duration(long seconds) {
        return seconds / 3600 + "h " + seconds / 60 % 60 + "m";
    }
}
