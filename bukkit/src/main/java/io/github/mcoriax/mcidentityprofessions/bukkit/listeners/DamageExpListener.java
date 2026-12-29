package io.github.mcoriax.mcidentityprofessions.bukkit.listeners;

import io.github.mcoriax.mcidentity.bukkit.util.LiveValues;
import io.github.mcoriax.mcidentity.common.MCIdentityProvider;
import io.github.mcoriax.mcidentityprofessions.bukkit.util.ExpAction;
import io.github.mcoriax.mcidentityprofessions.bukkit.util.ExperienceManager;
import io.github.mcoriax.mcidentityprofessions.bukkit.util.FairFight;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;

/**
 * Rewards damage that was taken or survived. It runs before MCIdentity moves the damage
 * into its session, which changes what the event says afterwards.
 */
public class DamageExpListener implements Listener {

    private final MCIdentityProvider identity;
    private final ExperienceManager exp;

    public DamageExpListener(MCIdentityProvider identity, ExperienceManager exp) {
        this.identity = identity;
        this.exp = exp;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        identity.getSession(player.getUniqueId()).ifPresent(session -> {
            double damage = event.getFinalDamage();
            if (event instanceof EntityDamageByEntityEvent attack && FairFight.pays(FairFight.attacker(attack.getDamager()))) {
                exp.awardExp(player, ExpAction.RECEIVE_DAMAGE, damage);
            }
            if (LiveValues.healthOf(player, session) <= damage) {
                return;
            }
            switch (event.getCause()) {
                case FALL -> exp.awardExp(player, ExpAction.SURVIVE_FALL, damage);
                case BLOCK_EXPLOSION, ENTITY_EXPLOSION -> exp.awardExp(player, ExpAction.SURVIVE_EXPLOSION, damage);
                default -> { }
            }
        });
    }
}
