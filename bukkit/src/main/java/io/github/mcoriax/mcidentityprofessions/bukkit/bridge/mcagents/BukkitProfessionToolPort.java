package io.github.mcoriax.mcidentityprofessions.bukkit.bridge.mcagents;

import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionSession;
import io.github.mcoriax.mcidentityprofessions.bukkit.MCIdentityProfessionsLifecycle;
import io.github.mcoriax.mcidentityprofessions.bukkit.profession.DropOnDeathSetting;
import io.github.mcoriax.mcidentityprofessions.bukkit.profession.ProfessionUsageReport;
import io.github.mcoriax.mcidentityprofessions.bukkit.profession.ProfessionWearing;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionDefinition;
import io.github.mcoriax.mcidentityprofessions.common.BaseProfession;
import io.github.mcoriax.mcidentityprofessions.common.MCIdentityProfessionsProvider;
import io.github.mcoriax.mcidentityprofessions.tools.ProfessionSnapshot;
import io.github.mcoriax.mcidentityprofessions.tools.ProfessionToolPort;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Serves the profession tools from the RAM session cache.
 *
 * <p>Every read goes through {@link MCIdentityProfessionsProvider}, whose RAM sessions are
 * concurrent and safe to read from any thread, so a tool call never reaches the
 * database and never blocks. The only server call is the online lookup, which
 * resolves the player by UUID and reads nothing from the entity, so it is safe
 * off the entity's owning thread on Folia as well.</p>
 */
public final class BukkitProfessionToolPort implements ProfessionToolPort {

    private final MCIdentityProfessionsLifecycle lifecycle;

    /**
     * The owning plugin; the port answers nothing once it is disabled.
     */
    private final Plugin plugin;

    /**
     * The provider the sessions are read from.
     */
    private final MCIdentityProfessionsProvider provider;

    /**
     * Creates the port.
     * @param lifecycle The services of the running plugin.
     */
    public BukkitProfessionToolPort(MCIdentityProfessionsLifecycle lifecycle) {
        this.lifecycle = lifecycle;
        this.plugin = lifecycle.plugin();
        this.provider = lifecycle.provider();
    }

    @Override
    public CompletableFuture<String> setProfession(String playerName, String professionCode) {
        return plugin.isEnabled() ? ProfessionWearing.set(lifecycle, playerName, professionCode)
            : CompletableFuture.completedFuture("Error: MCIdentityProfessions is not running.");
    }

    @Override
    public CompletableFuture<String> usage(String playerName, String professionCode) {
        if (!plugin.isEnabled()) {
            return CompletableFuture.completedFuture("Error: MCIdentityProfessions is not running.");
        }
        return professionCode.isBlank() ? ProfessionUsageReport.usage(lifecycle, playerName)
            : ProfessionUsageReport.wearers(lifecycle, professionCode);
    }

    @Override
    public CompletableFuture<String> dropOnDeath(String professionCode, String value) {
        return plugin.isEnabled() ? DropOnDeathSetting.apply(lifecycle, professionCode, value)
            : CompletableFuture.completedFuture("Error: MCIdentityProfessions is not running.");
    }

    @Override
    public CompletableFuture<Boolean> isOnlinePlayer(UUID playerUuid) {
        if (playerUuid == null || !plugin.isEnabled()) {
            return CompletableFuture.completedFuture(false);
        }
        return CompletableFuture.completedFuture(Bukkit.getPlayer(playerUuid) != null);
    }

    @Override
    public CompletableFuture<Optional<ProfessionSnapshot>> activeIdentity(UUID playerUuid) {
        if (playerUuid == null || !plugin.isEnabled()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        return CompletableFuture.completedFuture(provider.getSession(playerUuid).map(this::snapshot));
    }

    /**
     * Copies a cached session into plain data.
     * @param session The cached session.
     * @return The snapshot.
     */
    private ProfessionSnapshot snapshot(ProfessionSession session) {
        String code = session.professionCode();
        ProfessionDefinition profession = provider.getProfession(code);
        return new ProfessionSnapshot(
            code,
            profession.displayName(),
            BaseProfession.isBaseProfession(code),
            session.progress().getLevel(),
            profession.maxLevel(),
            session.progress().getExp(),
            profession.expPerLevel());
    }
}
