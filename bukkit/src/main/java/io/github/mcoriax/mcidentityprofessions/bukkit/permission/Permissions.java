package io.github.mcoriax.mcidentityprofessions.bukkit.permission;

import io.github.mcoriax.mcidentityprofessions.common.BaseProfession;
import org.bukkit.permissions.Permissible;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every permission node MCIdentityProfessions declares, in one place.
 *
 * <p>The nodes are namespaced under {@code mcoriax.mcidentity} so all of the
 * MCIdentity plugins sit under one prefix a server owner can grant or revoke as
 * a group. Each subcommand has its own node, each profession has its own
 * wearing node, and {@code .*} grants everything.</p>
 *
 * <p>Every node a player needs defaults to {@code true} in {@code plugin.yml}, so a server
 * that never touches permissions lets every player use every command and wear
 * every profession.</p>
 *
 * <p>Declared here rather than as string literals at each call site: a typo in a
 * literal fails open or closed silently, whereas a typo in a constant does not
 * compile.</p>
 */
public final class Permissions {

    /** The root of this plugin's command nodes. */
    public static final String ROOT = "mcoriax.mcidentity.professions";

    /** Every node of this plugin. */
    public static final String ALL = ROOT + ".*";

    /** Open the profession menu. */
    public static final String USE = ROOT + ".command.use";

    /** Show the help. */
    public static final String HELP = ROOT + ".command.help";

    /** Show the worn profession. */
    public static final String CHECK = ROOT + ".command.check";

    /** Wear a profession. */
    public static final String WEAR = ROOT + ".command.wear";

    /** Take it off. */
    public static final String UNWEAR = ROOT + ".command.unwear";

    /** Set the profession of a player. */
    public static final String SET = ROOT + ".command.set";

    /** Check for a newer version. */
    public static final String USAGE = ROOT + ".command.usage";

    public static final String WEARERS = ROOT + ".command.wearers";

    public static final String DROP_ON_DEATH = ROOT + ".command.dropondeath";

    public static final String VERSION = ROOT + ".command.version";

    // The wear nodes keep the names they had while professions were part of MCIdentity.
    private static final String PROFESSION_PREFIX = "mcoriax.mcidentity.profession.";

    /** Wear every profession. */
    public static final String PROFESSION_ALL = PROFESSION_PREFIX + "*";

    /** The sub-commands and the node each needs. */
    public static final Map<String, String> SUB_COMMANDS = subCommands();

    private Permissions() {
    }

    private static Map<String, String> subCommands() {
        Map<String, String> nodes = new LinkedHashMap<>();
        nodes.put("help", HELP);
        nodes.put("check", CHECK);
        nodes.put("wear", WEAR);
        nodes.put("unwear", UNWEAR);
        nodes.put("set", SET);
        nodes.put("usage", USAGE);
        nodes.put("wearers", WEARERS);
        nodes.put("dropondeath", DROP_ON_DEATH);
        return Collections.unmodifiableMap(nodes);
    }

    /**
     * Reports whether a sender may use the command a node guards.
     * @param subject The sender being checked.
     * @param node The node the command requires.
     * @return true when the sender holds the node.
     */
    public static boolean grants(Permissible subject, String node) {
        return subject.hasPermission(node);
    }

    /**
     * Reports whether a player may wear a profession.
     *
     * <p>The base profession is always allowed, since it is what a player wears
     * when they wear nothing. Any other profession needs
     * {@link #PROFESSION_ALL} or its own node,
     * {@code mcoriax.mcidentity.profession.<code>}.</p>
     * @param subject The player being checked.
     * @param professionCode The normalized profession code.
     * @return true when the player may wear it.
     */
    public static boolean canWear(Permissible subject, String professionCode) {
        if (BaseProfession.isBaseProfession(professionCode)) {
            return true;
        }
        return subject.hasPermission(PROFESSION_ALL)
                || subject.hasPermission(PROFESSION_PREFIX + professionCode);
    }
}
