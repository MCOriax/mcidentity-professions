package io.github.mcoriax.mcidentityprofessions.bukkit.listeners;

import io.github.mcoriax.mcidentityprofessions.bukkit.util.CooldownTracker;
import io.github.mcoriax.mcidentityprofessions.bukkit.util.ExpAction;
import io.github.mcoriax.mcidentityprofessions.bukkit.util.ExperienceManager;
import io.github.mcoriax.mcidentityprofessions.bukkit.util.FairFight;
import io.github.mcoriax.mcidentity.bukkit.event.MCIdentityDodgeEvent;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffectType;


/**
 * Handles combat and defense related EXP actions:
 * {@code deal_damage}, {@code deal_ranged_damage}, {@code critical_hit}, {@code kill_mob},
 * {@code shield_block} and {@code dodge_action}.
 *
 * <p>MCIdentity applies the strength and agility stats. It cancels a dodged attack before
 * any attacker reward, and fires the event the dodge is rewarded from.
 * {@link FairFight} decides which opponents give EXP.</p>
 */
public class CombatExpListener implements Listener {

    private final ExperienceManager exp;
    private final CooldownTracker shieldCooldown = new CooldownTracker(5_000L);

    /**
     * Creates the listener.
     * @param exp Where the EXP goes.
     */
    public CombatExpListener(ExperienceManager exp) {
        this.exp = exp;
    }

    /**
     * Rewards blocking an attack with a shield.
     * @param event The entity damage by entity event.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShieldBlock(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        boolean fair = FairFight.pays(FairFight.attacker(event.getDamager()));
        // Vanilla already took the damage off, we only reward it.
        double blocked = -event.getDamage(EntityDamageEvent.DamageModifier.BLOCKING);
        if (blocked > 0 && fair && shieldCooldown.tryAcquire(player.getUniqueId())) {
            exp.awardExp(player, ExpAction.SHIELD_BLOCK, blocked);
        }
    }

    /**
     * Awards EXP for an attack MCIdentity let the player dodge.
     * @param event The dodge event.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onDodge(MCIdentityDodgeEvent event) {
        if (FairFight.pays(FairFight.attacker(event.getDamager()))) {
            exp.awardExp(event.getPlayer(), ExpAction.DODGE_ACTION);
        }
    }

    /**
     * Awards EXP for the damage a player dealt.
     * @param event The entity damage by entity event.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDealDamage(EntityDamageByEntityEvent event) {
        if (!FairFight.pays(event.getEntity())) {
            return;
        }
        // Ranged damage: the damager is a projectile shot by a player.
        if (event.getDamager() instanceof Projectile projectile) {
            if (projectile.getShooter() instanceof Player shooter) {
                exp.awardExp(shooter, ExpAction.DEAL_RANGED_DAMAGE, event.getFinalDamage());
            }
            return;
        }

        if (!(event.getDamager() instanceof Player player)) {
            return;
        }
        exp.awardExp(player, ExpAction.DEAL_DAMAGE, event.getFinalDamage());
        if (isCriticalHit(player)) {
            exp.awardExp(player, ExpAction.CRITICAL_HIT, event.getFinalDamage());
        }
    }

    /**
     * Awards EXP for a kill, by the kind of mob.
     * @param event The entity death event.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer != null && FairFight.pays(event.getEntity())) {
            exp.awardExp(killer, ExpAction.KILL_MOB, event.getEntity().getType().name().toLowerCase());
        }
    }

    /**
     * Remembers mobs from spawners and spawn eggs, which give no combat EXP.
     * @param event The creature spawn event.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        switch (event.getSpawnReason()) {
            case SPAWNER, SPAWNER_EGG, DISPENSE_EGG -> FairFight.markFarmed(event.getEntity());
            default -> { }
        }
    }

    /**
     * Keeps the memory of a farmed mob when it turns into others, such as a slime that splits.
     * @param event The entity transform event.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTransform(EntityTransformEvent event) {
        if (FairFight.isFarmed(event.getEntity())) {
            event.getTransformedEntities().forEach(FairFight::markFarmed);
        }
    }

    /**
     * Clears tracked cooldown state when a player leaves the server.
     * @param event The player quit event.
     */
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        shieldCooldown.clear(event.getPlayer().getUniqueId());
    }

    /**
     * Approximates the vanilla critical-hit condition for a melee attack.
     * @param player The attacking player.
     * @return true if the hit qualifies as a critical hit.
     */
    private boolean isCriticalHit(Player player) {
        return player.getFallDistance() > 0.0F
                && !player.isOnGround()
                && !player.isSprinting()
                && player.getVehicle() == null
                && !player.hasPotionEffect(PotionEffectType.BLINDNESS);
    }
}
