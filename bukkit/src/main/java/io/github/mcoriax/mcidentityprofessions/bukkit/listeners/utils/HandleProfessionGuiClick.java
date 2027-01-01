package io.github.mcoriax.mcidentityprofessions.bukkit.listeners.utils;

import io.github.mcoriax.mcidentityprofessions.bukkit.MCIdentityProfessionsLifecycle;
import io.github.mcoriax.mcidentityprofessions.bukkit.commands.utils.OpenProfessionGui;
import io.github.mcoriax.mcidentityprofessions.bukkit.permission.Permissions;
import io.github.mcoriax.mcidentityprofessions.bukkit.profession.ProfessionWearing;
import io.github.mcoriax.mcidentityprofessions.common.BaseProfession;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * Handles clicks in the profession list: a click wears the profession, or takes
 * off the one already worn.
 */
public final class HandleProfessionGuiClick {

    private HandleProfessionGuiClick() {
    }

    /**
     * Handles one click.
     * @param lifecycle The services of the running plugin.
     * @param event The inventory click event.
     */
    public static void execute(MCIdentityProfessionsLifecycle lifecycle, InventoryClickEvent event) {
        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();

        if (slot < 0 || slot >= event.getView().getTopInventory().getSize()) {
            return;
        }

        String code = professionOf(lifecycle, event.getCurrentItem());
        if (code == null) {
            return;
        }

        String worn = lifecycle.provider().getActiveProfession(player.getUniqueId()).orElse(null);
        if (code.equalsIgnoreCase(worn)) {
            if (!BaseProfession.isBaseProfession(code) && Permissions.grants(player, Permissions.UNWEAR)) {
                player.closeInventory();
                ProfessionWearing.unwear(lifecycle, player, true);
            }
            return;
        }
        if (!Permissions.grants(player, Permissions.WEAR)) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command!");
            return;
        }
        player.closeInventory();
        ProfessionWearing.wear(lifecycle, player, code, true);
    }

    /**
     * Reads the profession code stored on a list item.
     * @param lifecycle The services of the running plugin.
     * @param item The clicked item.
     * @return The code, or null for an empty slot or a control.
     */
    private static String professionOf(MCIdentityProfessionsLifecycle lifecycle, ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }
        ItemMeta meta = item.getItemMeta();
        return meta.getPersistentDataContainer().get(OpenProfessionGui.professionKey(lifecycle), PersistentDataType.STRING);
    }
}
