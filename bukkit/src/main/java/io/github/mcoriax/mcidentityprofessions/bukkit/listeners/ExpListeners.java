package io.github.mcoriax.mcidentityprofessions.bukkit.listeners;

import io.github.mcoriax.mcidentityprofessions.bukkit.MCIdentityProfessionsLifecycle;
import io.github.mcoriax.mcidentityprofessions.bukkit.util.ExperienceManager;
import org.bukkit.event.Listener;

import java.util.List;

/**
 * The listeners that award profession EXP, one per group of actions.
 */
public final class ExpListeners {

    private ExpListeners() {
    }

    /**
     * Creates the listeners.
     * @param lifecycle The services of the running plugin.
     * @return The listeners, in registration order.
     */
    public static List<Listener> create(MCIdentityProfessionsLifecycle lifecycle) {
        ExperienceManager exp = lifecycle.experience();
        return List.of(
            new CombatExpListener(exp),
            new DamageExpListener(lifecycle.identity(), exp),
            new GatheringExpListener(exp),
            new CraftingExpListener(exp),
            new InteractionExpListener(lifecycle.provider(), exp),
            new MagicAndEconomyExpListener(exp),
            new BuildingAndSurvivalExpListener(exp),
            new AdvancedExplorationExpListener(exp),
            new SupportExpListener(exp),
            new FarmingAndRanchingExpListener(exp),
            new ExplorationAndTravelExpListener(exp),
            new InteractionAndArtExpListener(lifecycle),
            new UtilityAndCombatExpListener(exp),
            new EngineeringExpListener(exp),
            new DimensionsExpListener(exp),
            new SurvivalExpListener(exp),
            new SpecialEventsExpListener(exp),
            new SpecialtyFarmingExpListener(lifecycle.scheduler(), exp),
            new RanchingAndWildlifeExpListener(exp),
            new WorkstationExpListener(exp),
            new WorldInteractionExpListener(exp));
    }
}
