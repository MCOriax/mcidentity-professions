package io.github.mcoriax.mcidentityprofessions.bukkit.listeners;

import io.github.mcoriax.mcidentity.api.model.KeyCause;
import io.github.mcoriax.mcidentity.bukkit.event.MCIdentityKeyUnwearEvent;
import io.github.mcoriax.mcidentity.bukkit.event.MCIdentityKeyWearEvent;
import io.github.mcoriax.mcidentityprofessions.api.model.WearCause;
import io.github.mcoriax.mcidentityprofessions.bukkit.MCIdentityProfessionsLifecycle;
import io.github.mcoriax.mcidentityprofessions.bukkit.listeners.utils.OnPlayerJoin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.UUID;

/** A profession and its level belong to the identity key, so they come and go with it. */
public class IdentityKeyListener implements Listener {

    private final MCIdentityProfessionsLifecycle lifecycle;

    public IdentityKeyListener(MCIdentityProfessionsLifecycle lifecycle) {
        this.lifecycle = lifecycle;
    }

    @EventHandler
    public void onWear(MCIdentityKeyWearEvent event) {
        OnPlayerJoin.load(lifecycle, event.getPlayer(), WearCause.KEY);
    }

    @EventHandler
    public void onUnwear(MCIdentityKeyUnwearEvent event) {
        UUID playerUuid = event.getPlayer().getUniqueId();
        // Buffered EXP was earned with this key, so it is stored before the session goes.
        lifecycle.passiveExp().flush(playerUuid);
        lifecycle.wearClock().stop(playerUuid);
        lifecycle.provider().stopEffects(playerUuid);
        lifecycle.provider().recordWear(playerUuid, null,
            event.getCause() == KeyCause.DEATH ? WearCause.DEATH : WearCause.KEY);
        lifecycle.provider().removeSession(playerUuid);
        lifecycle.identity().refreshDisplay(playerUuid);
    }
}
