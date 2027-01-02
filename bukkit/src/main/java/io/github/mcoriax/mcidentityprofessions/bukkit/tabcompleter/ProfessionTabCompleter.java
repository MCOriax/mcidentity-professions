package io.github.mcoriax.mcidentityprofessions.bukkit.tabcompleter;

import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionDefinition;
import io.github.mcoriax.mcidentityprofessions.bukkit.permission.Permissions;
import io.github.mcoriax.mcidentityprofessions.common.MCIdentityProfessionsProvider;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Tab completion for {@code /identity}.
 */
public class ProfessionTabCompleter implements TabCompleter {

    /**
     * The {@code stats} sub-command.
     */
    private final MCIdentityProfessionsProvider provider;

    /**
     * Creates the tab completion.
     * @param provider The provider.
     */
    public ProfessionTabCompleter(MCIdentityProfessionsProvider provider) {
        this.provider = provider;
    }

    /**
     * Provides tab completion for the /identity command.
     * @param sender The command sender.
     * @param command The command instance.
     * @param alias The command alias.
     * @param args The command arguments.
     * @return A list of completion suggestions.
     */
    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length > 1 && !mayRun(sender, args[0])) {
            return new ArrayList<>();
        }
        if (args.length == 1) {
            return completeSubCommand(sender, args);
        }
        if (args.length > 1 && args[0].equalsIgnoreCase("set")) {
            if (args.length == 2) {
                return startingWith(sender.getServer().getOnlinePlayers().stream().map(Player::getName)
                        .collect(Collectors.toList()), args[1]);
            }
            return args.length == 3 ? startingWith(provider.getProfessions().stream()
                    .map(ProfessionDefinition::code).sorted().collect(Collectors.toList()), args[2]) : new ArrayList<>();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("usage")) {
            return startingWith(sender.getServer().getOnlinePlayers().stream().map(Player::getName)
                    .collect(Collectors.toList()), args[1]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("wearers")) {
            return startingWith(provider.getProfessions().stream().map(ProfessionDefinition::code).sorted()
                    .collect(Collectors.toList()), args[1]);
        }
        if (args[0].equalsIgnoreCase("dropondeath")) {
            if (args.length == 2) {
                return startingWith(provider.getProfessions().stream().map(ProfessionDefinition::code).sorted()
                        .collect(Collectors.toList()), args[1]);
            }
            return args.length == 3 ? startingWith(List.of("true", "false"), args[2]) : new ArrayList<>();
        }
        return args.length == 2 && args[0].equalsIgnoreCase("wear")
            ? startingWith(wearableProfessions(sender), args[1]) : new ArrayList<>();
    }

    private static List<String> completeSubCommand(CommandSender sender, String[] args) {
        // Only the sub-commands the sender may run are offered; the command
        // re-checks the same node, so completion is a hint and never the guard.
        List<String> subCommands = Permissions.SUB_COMMANDS.entrySet().stream()
                .filter(entry -> Permissions.grants(sender, entry.getValue()))
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
        return startingWith(subCommands, args[0]);
    }

    /**
     * Reports whether the sender may run the sub-command an argument list starts with.
     * @param sender The command sender.
     * @param subCommand The typed sub-command.
     * @return true when the sub-command exists and its node is granted.
     */
    private static boolean mayRun(CommandSender sender, String subCommand) {
        String node = Permissions.SUB_COMMANDS.get(subCommand.toLowerCase(Locale.ROOT));
        return node != null && Permissions.grants(sender, node);
    }

    private List<String> wearableProfessions(CommandSender sender) {
        return provider.getProfessions().stream()
                .map(ProfessionDefinition::code)
                .filter(code -> Permissions.canWear(sender, code))
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * Keeps the options the player has already started typing.
     * @param options The candidate suggestions.
     * @param typed What the player typed so far.
     * @return The matching options.
     */
    private static List<String> startingWith(Collection<String> options, String typed) {
        String prefix = typed.toLowerCase(Locale.ROOT);
        return options.stream()
                .filter(s -> s.toLowerCase(Locale.ROOT).startsWith(prefix))
                .collect(Collectors.toList());
    }
}