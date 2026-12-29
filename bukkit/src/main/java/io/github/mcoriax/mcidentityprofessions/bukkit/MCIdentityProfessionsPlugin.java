package io.github.mcoriax.mcidentityprofessions.bukkit;

import org.bukkit.plugin.java.JavaPlugin;

/**
 * The class the server loads. It only hands the server's calls to {@link MCIdentityProfessionsLifecycle};
 * the API of the plugin is {@code MCIdentityProfessionsProvider}.
 */
public final class MCIdentityProfessionsPlugin extends JavaPlugin {

    private MCIdentityProfessionsLifecycle lifecycle;

    @Override
    public void onEnable() {
        lifecycle = new MCIdentityProfessionsLifecycle(this);
        lifecycle.start();
    }

    @Override
    public void onDisable() {
        lifecycle.stop();
    }
}
