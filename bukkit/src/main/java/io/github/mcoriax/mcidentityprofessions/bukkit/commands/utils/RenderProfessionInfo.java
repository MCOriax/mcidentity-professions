package io.github.mcoriax.mcidentityprofessions.bukkit.commands.utils;

import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionSession;
import io.github.mcoriax.mcidentityprofessions.bukkit.MCIdentityProfessionsLifecycle;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

/**
 * Prints a player's worn profession, its progress, and the player's level.
 */
public final class RenderProfessionInfo {

    private RenderProfessionInfo() {
    }

    /**
     * Renders the session to the player's chat.
     * @param lifecycle The services of the running plugin.
     * @param player The player to display info to.
     * @param session The player's cached session.
     */
    public static void execute(MCIdentityProfessionsLifecycle lifecycle, Player player, ProfessionSession session) {
        player.sendMessage("" + ChatColor.GOLD + ChatColor.BOLD + "--- Profession Data ---");

        player.sendMessage(infoLine("Profession", lifecycle.provider().getProfession(session.professionCode()).displayName(), ChatColor.GREEN));
        player.sendMessage(infoLine("Level", String.valueOf(session.progress().getLevel()), ChatColor.YELLOW));
        player.sendMessage(infoLine("Exp", String.valueOf(session.progress().getExp()), ChatColor.YELLOW));
    }

    /**
     * Creates a formatted info line.
     * @param label The label text.
     * @param value The value text.
     * @param valueColor The color for the value text.
     * @return The formatted line.
     */
    private static String infoLine(String label, String value, ChatColor valueColor) {
        return ChatColor.GRAY + label + ": " + valueColor + value;
    }
}
