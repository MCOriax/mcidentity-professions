package io.github.mcoriax.mcidentityprofessions.bukkit;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.bukkit.settings.EntryTools;
import io.github.mcoriax.mcidentityprofessions.common.MCIdentityProfessionsProvider;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

/** Lets the AI create, read, edit and delete the professions of the settings. A change counts at once. */
final class ProfessionEntries {

    private static final String PREFIX = "mcidentity";
    private static final String PERMISSION = "mcoriax.mcidentity.professions.tool";

    private static final List<EntryTools.Field> FIELDS = List.of(
        new EntryTools.Field("display_name", "string", "The name players read."),
        new EntryTools.Field("level", "object", "max is the highest level, exp_up the EXP of one level. Both whole numbers."),
        new EntryTools.Field("exp_actions", "object", "What gives EXP, by action, such as break_ore, chop_tree, harvest_crop, fish_caught, "
            + "kill_mob, deal_damage, craft_item, smelt_furnace, brew_potion, enchant_item, tame_animal and place_block. "
            + "The value is a number, a range such as 20~30, or an object with one value for each item or mob."),
        new EntryTools.Field("stats", "object", "The stats it adds as whole numbers: energy, health, food, strength, defense, wisdom, luck, agility, resilience."),
        new EntryTools.Field("effects", "array", "The effects while it is worn."),
        new EntryTools.Field("skins", "array", "The head textures it unlocks."));

    private final JavaPlugin plugin;
    private final MCIdentityProfessionsProvider provider;

    ProfessionEntries(JavaPlugin plugin, MCIdentityProfessionsProvider provider) {
        this.plugin = plugin;
        this.provider = provider;
    }

    List<AgentTool> tools() {
        EntryTools.Block block = new EntryTools.Block("professions", "profession", FIELDS, PREFIX, this::apply);
        List<AgentTool> tools = new ArrayList<>(EntryTools.of(plugin.getName(), block, PREFIX, PERMISSION));
        tools.add(EntryTools.reader(plugin.getName(), block, PREFIX, PERMISSION));
        return tools;
    }

    private void apply(String code) {
        ConfigurationSection profession = plugin.getConfig().getConfigurationSection("professions." + code);
        if (profession == null) {
            provider.removeProfession(code);
        } else {
            provider.saveProfession(ProfessionConfigLoader.read(code, profession)).join();
        }
    }
}
