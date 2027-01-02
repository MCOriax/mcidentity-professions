package io.github.mcoriax.mcidentityprofessions.bukkit.listeners.utils;

import io.github.mcoriax.mcidentityprofessions.bukkit.MCIdentityProfessionsLifecycle;
import io.github.mcoriax.mcidentityprofessions.api.model.WearCause;
import io.github.mcoriax.mcidentityprofessions.common.BaseProfession;
import io.github.mcoriax.mcidentityprofessions.common.MCIdentityProfessionsProvider;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.UUID;


/**
 * Loads a joining player's character: their stats, the profession they wear,
 * and its progress.
 */
public final class OnPlayerJoin {

    private static final String NOT_LOADED = ChatColor.RED + "Your profession data could not be loaded.";

    private OnPlayerJoin() {
    }

    /** Loads what the key the player joins with holds. A player without a key has no profession. */
    public static void execute(MCIdentityProfessionsLifecycle lifecycle, PlayerJoinEvent event) {
        Player player = event.getPlayer();
        MCIdentityProfessionsProvider provider = lifecycle.provider();

        UUID playerUuid = player.getUniqueId();
        // A load that ended after the last quit may have left an old session behind.
        provider.removeSession(playerUuid);

        load(lifecycle, player, WearCause.JOINED);
    }

    /** Loads the profession of the worn key, if any, and starts counting the time it is worn. */
    public static void load(MCIdentityProfessionsLifecycle lifecycle, Player player, WearCause cause) {
        MCIdentityProfessionsProvider provider = lifecycle.provider();
        UUID playerUuid = player.getUniqueId();
        provider.loadSession(playerUuid)
            .thenAccept(loaded -> lifecycle.scheduler().runForEntity(player, () -> loaded.ifPresent(session -> {
                String code = session.professionCode();
                provider.recordWear(playerUuid, code, cause);
                lifecycle.wearClock().start(playerUuid);
                player.sendMessage(BaseProfession.isBaseProfession(code)
                    ? ChatColor.GREEN + "You are playing as the base Player profession."
                    : ChatColor.GREEN + "You are wearing " + provider.getProfession(code).displayName() + ".");
            }), () -> {
                // Left before the load ended. Someone who is back again has their own load.
                if (Bukkit.getPlayer(playerUuid) == null) {
                    provider.removeSession(playerUuid);
                }
            }))
            .exceptionally(ex -> {
                lifecycle.plugin().getLogger().severe("Failed to load the profession data of " + player.getName() + ": " + ex.getMessage());
                lifecycle.scheduler().runForEntity(player, () -> player.sendMessage(NOT_LOADED));
                return null;
            });
    }
}
