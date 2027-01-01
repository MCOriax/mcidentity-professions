package io.github.mcoriax.mcidentityprofessions.bukkit.listeners.utils;

import io.github.mcoriax.mcidentityprofessions.bukkit.MCIdentityProfessionsLifecycle;
import io.github.mcoriax.mcidentityprofessions.bukkit.commands.utils.OpenProfessionGui;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.InventoryView;

/**
 * Routes inventory clicks to the plugin's own GUIs. No item moves while one is open.
 */
public final class OnInventoryClick {

    private OnInventoryClick() {
    }

    /**
     * Handles the inventory click event.
     * @param lifecycle The services of the running plugin.
     * @param event The inventory click event.
     */
    public static void execute(MCIdentityProfessionsLifecycle lifecycle, InventoryClickEvent event) {
        if (!isOwn(event.getView())) {
            return;
        }
        event.setCancelled(true);
        HandleProfessionGuiClick.execute(lifecycle, event);
    }

    /**
     * Checks whether a view shows one of the plugin's own GUIs.
     * @param view The open view.
     * @return True for the identity GUI and the profession list.
     */
    public static boolean isOwn(InventoryView view) {
        return OpenProfessionGui.TITLE.equals(view.getTitle());
    }
}
