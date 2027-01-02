package io.github.mcoriax.mcidentityprofessions.bukkit.profession;

import io.github.mcoriax.mcidentityprofessions.api.model.WearCause;
import io.github.mcoriax.mcidentityprofessions.bukkit.MCIdentityProfessionsLifecycle;
import io.github.mcoriax.mcidentityprofessions.bukkit.commands.utils.OpenProfessionGui;
import io.github.mcoriax.mcidentityprofessions.bukkit.event.MCProfessionEquipEvent;
import io.github.mcoriax.mcidentityprofessions.bukkit.event.MCProfessionEvent;
import io.github.mcoriax.mcidentityprofessions.bukkit.event.MCProfessionUnequipEvent;
import io.github.mcoriax.mcidentityprofessions.bukkit.permission.Permissions;
import io.github.mcoriax.mcidentityprofessions.common.BaseProfession;
import io.github.mcoriax.mcidentityprofessions.common.MCIdentityProfessionsProvider;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;

import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Changes the profession a player wears.
 *
 * <p>The single entry point for {@code /profession wear}, {@code /profession unwear}
 * and the profession GUI. It checks the wearing permission, the swap cooldown
 * and any change already in flight, fires the cancellable
 * {@link MCProfessionEquipEvent} or {@link MCProfessionUnequipEvent}, stores the
 * change through {@link MCIdentityProfessionsProvider}, logs it, and then reopens the
 * menu. The player's inventory is never touched: a
 * profession is something worn, not a separate character.</p>
 *
 * <p>Call it on the thread that owns the player.</p>
 */
public final class ProfessionWearing {

    private static final String NOT_LOADED = ChatColor.RED + "Your profession data is not loaded yet!";

    private ProfessionWearing() {
    }

    /**
     * Puts on a profession.
     * @param lifecycle The services of the running plugin.
     * @param player The player wearing it.
     * @param requestedCode The profession's code as typed or clicked.
     * @param reopenGui Whether to reopen the profession GUI once done.
     */
    public static void wear(MCIdentityProfessionsLifecycle lifecycle, Player player, String requestedCode, boolean reopenGui) {
        String code = requestedCode.trim().toLowerCase(Locale.ROOT);
        UUID playerUuid = player.getUniqueId();

        if (!lifecycle.provider().hasProfession(code)) {
            player.sendMessage(ChatColor.RED + "Error: Profession '" + code + "' does not exist!");
            return;
        }
        if (!Permissions.canWear(player, code)) {
            player.sendMessage(ChatColor.RED + "You do not have permission to wear that profession!");
            return;
        }

        String previous = lifecycle.provider().getActiveProfession(playerUuid).orElse(null);
        if (previous == null) {
            player.sendMessage(NOT_LOADED);
            return;
        }
        if (previous.equalsIgnoreCase(code)) {
            player.sendMessage(ChatColor.YELLOW + "You are already wearing that profession.");
            return;
        }
        if (!readyToChange(lifecycle.provider(), player)) {
            return;
        }

        MCProfessionEquipEvent event = new MCProfessionEquipEvent(player, previous, code);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        String displayName = lifecycle.provider().getProfession(code).displayName();
        apply(lifecycle, player, code, WearCause.SELF,
                ChatColor.GREEN + "You are now wearing " + displayName + ".", reopenGui);
    }

    /**
     * Takes off the worn profession, returning the player to the base profession.
     * @param lifecycle The services of the running plugin.
     * @param player The player.
     * @param reopenGui Whether to reopen the profession GUI once done.
     */
    public static void unwear(MCIdentityProfessionsLifecycle lifecycle, Player player, boolean reopenGui) {
        String current = lifecycle.provider().getActiveProfession(player.getUniqueId()).orElse(null);
        if (current == null) {
            player.sendMessage(NOT_LOADED);
            return;
        }
        if (BaseProfession.isBaseProfession(current)) {
            player.sendMessage(ChatColor.RED + "You are not wearing a profession.");
            return;
        }
        if (!readyToChange(lifecycle.provider(), player)) {
            return;
        }

        MCProfessionUnequipEvent event = new MCProfessionUnequipEvent(player, current);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        apply(lifecycle, player, BaseProfession.CODE, WearCause.SELF,
                ChatColor.GREEN + "Profession removed. You are back to the base Player profession.", reopenGui);
    }

    /**
     * Takes the worn profession off a player who died, when it drops on death. The level and EXP stay.
     * A player who left before the answer came still loses it.
     * @param lifecycle The services of the running plugin.
     * @param player The player who died.
     */
    public static void dropOnDeath(MCIdentityProfessionsLifecycle lifecycle, Player player) {
        MCIdentityProfessionsProvider provider = lifecycle.provider();
        UUID playerUuid = player.getUniqueId();
        String worn = provider.getActiveProfession(playerUuid).orElse(null);
        if (worn == null || BaseProfession.isBaseProfession(worn)) {
            return;
        }
        provider.isDropOnDeath(worn).thenAccept(drops -> {
            if (!drops) {
                return;
            }
            lifecycle.scheduler().runForEntity(player, () -> {
                MCProfessionUnequipEvent event = new MCProfessionUnequipEvent(player, worn);
                Bukkit.getPluginManager().callEvent(event);
                if (!event.isCancelled()) {
                    apply(lifecycle, player, BaseProfession.CODE, WearCause.DEATH,
                        ChatColor.YELLOW + "You lost your profession when you died.", false);
                }
            }, () -> provider.clearActiveProfession(playerUuid)
                .thenCompose(done -> provider.recordWear(playerUuid, null, WearCause.DEATH)));
        }).exceptionally(ex -> {
            lifecycle.plugin().getLogger().warning("Failed to drop the profession of " + player.getName()
                + " on death: " + ex.getMessage());
            return null;
        });
    }

    /**
     * Sets the profession an online player wears, for an operator or a reward. It skips the wearing permission and
     * the swap cooldown, which limit what a player chooses for themselves. Call it from any thread.
     * @param lifecycle The services of the running plugin.
     * @param playerName The name of the online player.
     * @param requestedCode The profession's code.
     * @return The answer for whoever asked; a refusal starts with {@code Error:}.
     */
    public static CompletableFuture<String> set(MCIdentityProfessionsLifecycle lifecycle, String playerName,
                                                String requestedCode) {
        String code = requestedCode.trim().toLowerCase(Locale.ROOT);
        Player player = Bukkit.getPlayerExact(playerName.trim());
        if (player == null) {
            return CompletableFuture.completedFuture("Error: Player " + playerName + " is not online.");
        }
        if (!lifecycle.provider().hasProfession(code)) {
            return CompletableFuture.completedFuture("Error: Profession '" + code + "' does not exist.");
        }
        CompletableFuture<String> answer = new CompletableFuture<>();
        lifecycle.scheduler().runForEntity(player, () -> setNow(lifecycle, player, code, answer));
        return answer;
    }

    private static void setNow(MCIdentityProfessionsLifecycle lifecycle, Player player, String code,
                               CompletableFuture<String> answer) {
        MCIdentityProfessionsProvider provider = lifecycle.provider();
        String previous = provider.getActiveProfession(player.getUniqueId()).orElse(null);
        if (previous == null || provider.isEquipPending(player.getUniqueId())) {
            answer.complete("Error: The profession of " + player.getName() + " cannot be changed right now.");
            return;
        }
        if (previous.equalsIgnoreCase(code)) {
            answer.complete("Error: " + player.getName() + " already wears " + code + ".");
            return;
        }
        boolean takeOff = BaseProfession.isBaseProfession(code);
        MCProfessionEvent event = takeOff ? new MCProfessionUnequipEvent(player, previous)
                : new MCProfessionEquipEvent(player, previous, code);
        Bukkit.getPluginManager().callEvent(event);
        if (((Cancellable) event).isCancelled()) {
            answer.complete("Error: Another plugin refused the change.");
            return;
        }
        String displayName = provider.getProfession(code).displayName();
        apply(lifecycle, player, code, WearCause.SET,
                ChatColor.GREEN + "You are now wearing " + displayName + ".", false)
            .whenComplete((v, ex) -> answer.complete(ex == null
                    ? player.getName() + " now wears " + displayName + "."
                    : "Error: The profession could not be saved."));
    }

    /**
     * Checks the swap cooldown and any change already in flight.
     * @param provider The provider.
     * @param player The player.
     * @return true when the player may change profession now.
     */
    private static boolean readyToChange(MCIdentityProfessionsProvider provider, Player player) {
        UUID playerUuid = player.getUniqueId();
        if (provider.isEquipPending(playerUuid)) {
            player.sendMessage(ChatColor.RED + "A profession change is already in progress.");
            return false;
        }
        if (provider.isOnSwapCooldown(playerUuid)) {
            String remaining = provider.formatTime(provider.getRemainingSwapCooldownMillis(playerUuid));
            player.sendMessage(ChatColor.RED + "You must wait " + remaining + " before changing profession!");
            return false;
        }
        return true;
    }

    /**
     * Stores the change, logs it, and refreshes the player once it lands.
     * @param lifecycle The services of the running plugin.
     * @param player The player.
     * @param code The profession now worn.
     * @param cause Why, for the wear history.
     * @param message The message sent on success.
     * @param reopenGui Whether to reopen the profession GUI.
     * @return Completes when the change is stored.
     */
    private static CompletableFuture<Void> apply(MCIdentityProfessionsLifecycle lifecycle, Player player, String code, WearCause cause,
                              String message, boolean reopenGui) {
        UUID playerUuid = player.getUniqueId();
        MCIdentityProfessionsProvider provider = lifecycle.provider();
        provider.setEquipPending(playerUuid, true);
        return provider.setActiveProfession(playerUuid, code)
            // The change is stored: a history entry that fails, which storage reports itself, does not undo it.
            .thenCompose(v -> {
                // Queued before the history changes, so the time counts for what was worn until now.
                lifecycle.wearClock().flush(playerUuid);
                return provider.recordWear(playerUuid, code, cause).<Void>thenApply(changed -> null)
                    .exceptionally(ex -> null);
            })
            .whenComplete((v, ex) -> {
                // Kept outside the player's thread, so a player who left is not locked out.
                if (ex == null) {
                    provider.setSwapCooldown(playerUuid);
                } else {
                    lifecycle.plugin().getLogger().warning("Failed to change the profession of " + player.getName()
                        + ": " + ex.getMessage());
                }
                provider.setEquipPending(playerUuid, false);
                lifecycle.scheduler().runForEntity(player, () -> {
                    if (ex != null) {
                        player.sendMessage(ChatColor.RED + "Failed to change your profession. Please try again.");
                        return;
                    }
                    player.sendMessage(message);
                    if (reopenGui) {
                        OpenProfessionGui.execute(lifecycle, player);
                    }
                });
            });
    }
}
