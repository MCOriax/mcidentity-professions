package io.github.mcoriax.mcidentityprofessions.bukkit.commands;

import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionSession;
import io.github.mcoriax.mcidentityprofessions.bukkit.MCIdentityProfessionsLifecycle;
import io.github.mcoriax.mcidentityprofessions.bukkit.commands.utils.OpenProfessionGui;
import io.github.mcoriax.mcidentityprofessions.bukkit.commands.utils.RenderProfessionInfo;
import io.github.mcoriax.mcidentityprofessions.bukkit.commands.utils.SendHelp;
import io.github.mcoriax.mcidentityprofessions.bukkit.permission.Permissions;
import io.github.mcoriax.mcidentityprofessions.bukkit.profession.DropOnDeathSetting;
import io.github.mcoriax.mcidentityprofessions.bukkit.profession.ProfessionUsageReport;
import io.github.mcoriax.mcidentityprofessions.bukkit.profession.ProfessionWearing;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Optional;

/**
 * The {@code /profession} command: the profession menu, help, check, wearing
 * or unwearing a profession, and setting the profession of a player.
 */
public class ProfessionCommand implements CommandExecutor {

    /**
     * The plugin instance.
     */
    private final MCIdentityProfessionsLifecycle lifecycle;

    /**
     * Creates a new ProfessionCommand.
     * @param lifecycle The services of the running plugin.
     */
    public ProfessionCommand(MCIdentityProfessionsLifecycle lifecycle) {
        this.lifecycle = lifecycle;
    }

    /**
     * Dispatches an {@code /profession} invocation to its sub-command handler.
     * @param sender The command sender.
     * @param command The command being run.
     * @param label The alias the sender typed.
     * @param args The sub-command and its arguments.
     * @return True when the invocation was handled, false to print the usage line.
     */
    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("set")) {
            handleSet(sender, args);
            return true;
        }

        if (args.length > 0 && (args[0].equalsIgnoreCase("usage") || args[0].equalsIgnoreCase("wearers"))) {
            handleHistory(sender, args);
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("dropondeath")) {
            handleDropOnDeath(sender, args);
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used by players.");
            return true;
        }

        if (args.length == 0) {
            if (permitted(player, Permissions.USE)) {
                OpenProfessionGui.execute(lifecycle, player);
            }
            return true;
        }

        String subCommand = args[0].toLowerCase(Locale.ROOT);
        String node = Permissions.SUB_COMMANDS.get(subCommand);
        if (node == null) {
            return false;
        }
        if (!permitted(player, node)) {
            return true;
        }

        return switch (subCommand) {
            case "help" -> handled(() -> SendHelp.execute(player));
            case "check" -> handled(() -> handleCheck(player));
            case "wear" -> handled(() -> handleWear(player, args));
            case "unwear" -> handled(() -> ProfessionWearing.unwear(lifecycle, player, false));
            default -> false;
        };
    }

    /**
     * Checks a node and tells the sender when it is missing.
     * @param sender Who issued the command.
     * @param node The node the command requires.
     * @return true when the sender may run the command.
     */
    private static boolean permitted(CommandSender sender, String node) {
        if (Permissions.grants(sender, node)) {
            return true;
        }
        sender.sendMessage(ChatColor.RED + "You do not have permission to use this command!");
        return false;
    }

    /**
     * Runs a sub-command that always counts as handled.
     * @param subCommand The sub-command body.
     * @return Always true, so the usage line is not printed.
     */
    private static boolean handled(Runnable subCommand) {
        subCommand.run();
        return true;
    }

    /**
     * Handles {@code /profession wear <profession>}.
     * @param player The player who issued the command.
     * @param args The command arguments.
     */
    private void handleWear(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Usage: /profession wear <profession>");
            return;
        }
        ProfessionWearing.wear(lifecycle, player, args[1], false);
    }

    /**
     * Handles {@code /profession set <player> <profession>}, which the console may run too.
     * @param sender Who issued the command.
     * @param args The command arguments.
     */
    private void handleSet(CommandSender sender, String[] args) {
        if (!permitted(sender, Permissions.SET)) {
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "Usage: /profession set <player> <profession>");
            return;
        }
        ProfessionWearing.set(lifecycle, args[1], args[2]).thenAccept(answer -> reply(sender, answer));
    }

    private void handleHistory(CommandSender sender, String[] args) {
        boolean usage = args[0].equalsIgnoreCase("usage");
        if (!permitted(sender, usage ? Permissions.USAGE : Permissions.WEARERS)) {
            return;
        }
        if (!usage && args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /profession wearers <profession>");
            return;
        }
        (usage ? ProfessionUsageReport.usage(lifecycle, args.length < 2 ? null : args[1])
                : ProfessionUsageReport.wearers(lifecycle, args[1]))
            .exceptionally(ex -> "Error: The wear history could not be read.")
            .thenAccept(answer -> reply(sender, answer));
    }

    private void handleDropOnDeath(CommandSender sender, String[] args) {
        if (!permitted(sender, Permissions.DROP_ON_DEATH)) {
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /profession dropondeath <profession> [true|false]");
            return;
        }
        DropOnDeathSetting.apply(lifecycle, args[1], args.length < 3 ? "" : args[2])
            .exceptionally(ex -> "Error: The setting could not be read or stored.")
            .thenAccept(answer -> reply(sender, answer));
    }

    private void reply(CommandSender sender, String answer) {
        String text = answer.startsWith("Error: ")
                ? ChatColor.RED + answer.substring(7) : ChatColor.GREEN + answer;
        if (sender instanceof Player player) {
            lifecycle.scheduler().runForEntity(player, () -> player.sendMessage(text));
        } else {
            sender.sendMessage(text);
        }
    }

    private void handleCheck(Player player) {
        Optional<ProfessionSession> session = lifecycle.provider().getSession(player.getUniqueId());
        if (session.isEmpty()) {
            player.sendMessage(ChatColor.RED + "Your profession data is not loaded yet!");
            return;
        }
        RenderProfessionInfo.execute(lifecycle, player, session.get());
    }
}
