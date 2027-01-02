package io.github.mcoriax.mcidentityprofessions.bukkit.listeners.utils;

import io.github.mcoriax.mcidentityprofessions.bukkit.MCIdentityProfessionsLifecycle;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

/**
 * Handles a player leaving.
 */
public final class OnPlayerQuit {

    private OnPlayerQuit() {
    }

    /**
     * Handles the player quit event. The player's buffered passive EXP is
     * flushed to the database, and what they have left of health, energy and
     * food is kept with the player, before their session leaves RAM.
     * @param lifecycle The services of the running plugin.
     * @param event The player quit event.
     */
    public static void execute(MCIdentityProfessionsLifecycle lifecycle, PlayerQuitEvent event) {
        UUID playerUuid = event.getPlayer().getUniqueId();
        lifecycle.passiveExp().flush(playerUuid);
        lifecycle.wearClock().stop(playerUuid);
        lifecycle.provider().stopEffects(playerUuid);
        lifecycle.provider().removeSession(playerUuid);
    }
}
