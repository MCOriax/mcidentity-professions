package io.github.mcoriax.mcidentityprofessions.bukkit;

import java.util.Optional;
import io.github.mcoriax.mcidentityprofessions.bukkit.commands.utils.OpenProfessionGui;
import io.github.mcoriax.mcidentityprofessions.common.BaseProfession;
import io.github.mcoriax.mcidentityprofessions.common.ProfessionServer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/** What the provider asks of the running server, each on the player's thread. */
final class BukkitProfessionServer implements ProfessionServer {

    private final MCIdentityProfessionsLifecycle lifecycle;

    BukkitProfessionServer(MCIdentityProfessionsLifecycle lifecycle) {
        this.lifecycle = lifecycle;
    }

    @Override
    public void registerProfessions(Map<String, ?> professions) {
        new ProfessionConfigLoader(lifecycle.provider(), lifecycle.plugin().getLogger()).load(professions);
    }

    @Override
    public void awardExp(UUID playerUuid, String action) {
        onPlayer(playerUuid, player -> lifecycle.experience().awardExp(player, action));
    }

    @Override
    public void awardExp(UUID playerUuid, String action, String targetType) {
        onPlayer(playerUuid, player -> lifecycle.experience().awardExp(player, action, targetType));
    }

    @Override
    public void awardExp(UUID playerUuid, int exp) {
        onPlayer(playerUuid, player -> lifecycle.experience().awardExp(player, exp));
    }

    @Override
    public void professionChanged(UUID playerUuid) {
        onPlayer(playerUuid, player -> {
            lifecycle.identity().refreshDisplay(playerUuid);
            OpenProfessionGui.refresh(lifecycle, player);
            lifecycle.provider().startEffects(playerUuid);
        });
    }

    @Override
    public void levelChanged(UUID playerUuid, String professionCode, int from, int to) {
        onPlayer(playerUuid, player -> {
            for (int level = from + 1; level <= to; level++) {
                player.sendMessage(ChatColor.GREEN + (BaseProfession.isBaseProfession(professionCode)
                    ? "Your base Player profession is now level " + level + "!"
                    : "Level Up! You are now level " + level + "!"));
                lifecycle.provider().changeEffectLevel(playerUuid, professionCode, level);
            }
            lifecycle.identity().refreshDisplay(playerUuid);
        });
    }

    @Override
    public CompletableFuture<Void> giveStatPoints(UUID playerUuid, int points) {
        return lifecycle.identity().changeStats(playerUuid, Map.of("stat_points", points)).thenApply(stats -> null);
    }

    @Override
    public CompletableFuture<Optional<UUID>> wornKey(UUID playerUuid) {
        return lifecycle.identity().getWornKey(playerUuid);
    }

    private void onPlayer(UUID playerUuid, Consumer<Player> work) {
        Player player = Bukkit.getPlayer(playerUuid);
        // A disabled plugin cannot schedule.
        if (player == null || !lifecycle.plugin().isEnabled()) {
            return;
        }
        lifecycle.scheduler().runForEntity(player, () -> {
            // A player who quit since then gets no effect that nothing would stop.
            if (player.isOnline()) {
                work.accept(player);
            }
        });
    }
}
