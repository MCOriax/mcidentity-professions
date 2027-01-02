package io.github.mcoriax.mcidentityprofessions.bukkit.commands.utils;

import io.github.mcoriax.mcidentityprofessions.bukkit.permission.Permissions;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

public class SendHelp {
    /**
     * Send the help message to a player, listing only the commands the
     * player's permissions open.
     * @param player The player to send help to.
     */
    public static void execute(Player player) {
        player.sendMessage("" + ChatColor.GOLD + ChatColor.BOLD + "--- Profession Help ---");
        sendIfPermitted(player, Permissions.USE, helpLine("/profession", "Open the profession menu."));
        sendIfPermitted(player, Permissions.HELP, helpLine("/profession help", "Show this help message."));
        sendIfPermitted(player, Permissions.CHECK, helpLine("/profession check", "Show your worn profession and its level."));
        sendIfPermitted(player, Permissions.WEAR, helpLine("/profession wear <profession>", "Wear a profession."));
        sendIfPermitted(player, Permissions.UNWEAR, helpLine("/profession unwear", "Take off your profession and return to the base Player profession."));
        sendIfPermitted(player, Permissions.SET, helpLine("/profession set <player> <profession>", "Set the profession of a player."));
        sendIfPermitted(player, Permissions.USAGE, helpLine("/profession usage [player]", "Professions worn most, with play time."));
        sendIfPermitted(player, Permissions.WEARERS, helpLine("/profession wearers <profession>", "Who has worn a profession."));
        sendIfPermitted(player, Permissions.DROP_ON_DEATH, helpLine("/profession dropondeath <profession> [true|false]", "Whether death takes a profession off."));
        sendIfPermitted(player, Permissions.VERSION, helpLine("/profession version check", "Check for a newer version."));
    }

    /**
     * Sends one help line when the player holds the node it documents.
     * @param player The player to send help to.
     * @param node The node the documented command requires.
     * @param line The formatted help line.
     */
    private static void sendIfPermitted(Player player, String node, String line) {
        if (Permissions.grants(player, node)) {
            player.sendMessage(line);
        }
    }

    /**
     * Creates a formatted help line.
     * @param command The command text.
     * @param description The description text.
     * @return The formatted line.
     */
    private static String helpLine(String command, String description) {
        return ChatColor.YELLOW + command + ChatColor.GRAY + " - " + description;
    }
}
