package io.github.mcoriax.mcidentityprofessions.bukkit.listeners;

import io.github.mcoriax.mcidentity.api.model.IdentitySession;
import io.github.mcoriax.mcidentity.api.model.PlayerStats;
import io.github.mcoriax.mcidentity.common.MCIdentityProvider;
import io.github.mcoriax.mcidentityprofessions.bukkit.util.ExpAction;
import io.github.mcoriax.mcidentityprofessions.bukkit.util.ExperienceManager;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Surviving is decided by the health MCIdentity keeps, not by the health bar. */
class DamageExpListenerTest {

    private final UUID playerUuid = UUID.randomUUID();
    private final Player player = mock(Player.class);
    private final MCIdentityProvider identity = mock(MCIdentityProvider.class);
    private final ExperienceManager exp = mock(ExperienceManager.class);

    private void fall(double damage) {
        PlayerStats stats = mock(PlayerStats.class);
        when(stats.getHealth()).thenReturn(100);
        when(player.getUniqueId()).thenReturn(playerUuid);
        when(identity.getSession(playerUuid))
            .thenReturn(Optional.of(new IdentitySession(playerUuid, UUID.randomUUID(), stats, 30, 100, 20)));
        EntityDamageEvent event = mock(EntityDamageEvent.class);
        when(event.getEntity()).thenReturn(player);
        when(event.getCause()).thenReturn(EntityDamageEvent.DamageCause.FALL);
        when(event.getFinalDamage()).thenReturn(damage);
        new DamageExpListener(identity, exp).onEntityDamage(event);
    }

    @Test
    void aSurvivedFallIsRewarded() {
        fall(25);
        verify(exp).awardExp(player, ExpAction.SURVIVE_FALL, 25.0);
    }

    @Test
    void aFatalFallIsNot() {
        fall(30);
        verify(exp, never()).awardExp(player, ExpAction.SURVIVE_FALL, 30.0);
    }
}
