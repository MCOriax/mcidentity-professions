package io.github.mcoriax.mcidentityprofessions.bukkit;

import io.github.mcoriax.mcidentityprofessions.bukkit.listeners.IdentityKeyListener;
import io.github.mcengine.mclibs.api.agent.AgentAccess;
import io.github.mcengine.mclibs.api.agent.Modality;
import io.github.mcengine.mclibs.bukkit.agent.AgentCommands;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.bukkit.agent.AgentsConfig;
import io.github.mcengine.mclibs.bukkit.log.PluginLogs;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;
import io.github.mcengine.mclibs.bukkit.settings.PluginSettings;
import io.github.mcengine.mclibs.bukkit.version.PluginVersions;
import io.github.mcoriax.mcidentityprofessions.bukkit.bridge.mcagents.BukkitProfessionToolPort;
import io.github.mcoriax.mcidentityprofessions.bukkit.commands.ProfessionCommand;
import io.github.mcoriax.mcidentity.bukkit.config.DatabaseOptions;
import io.github.mcoriax.mcidentityprofessions.bukkit.listeners.ExpListeners;
import io.github.mcoriax.mcidentityprofessions.bukkit.listeners.ProfessionListener;
import io.github.mcoriax.mcidentityprofessions.bukkit.listeners.PlacedBlockListener;
import io.github.mcoriax.mcidentityprofessions.bukkit.listeners.PlayerLoginListener;
import io.github.mcoriax.mcidentityprofessions.bukkit.permission.Permissions;
import io.github.mcoriax.mcidentity.bukkit.storage.StorageRetry;
import io.github.mcoriax.mcidentityprofessions.bukkit.tabcompleter.ProfessionTabCompleter;
import io.github.mcoriax.mcidentityprofessions.bukkit.util.ExperienceManager;
import io.github.mcoriax.mcidentityprofessions.bukkit.util.PassiveExpService;
import io.github.mcoriax.mcidentityprofessions.bukkit.display.ProfessionDisplay;
import io.github.mcoriax.mcidentityprofessions.common.MCIdentityProfessionsProvider;
import io.github.mcoriax.mcidentityprofessions.tools.MyProfessionTool;
import io.github.mcoriax.mcidentityprofessions.tools.SetPlayerProfessionTool;
import io.github.mcoriax.mcidentityprofessions.tools.ProfessionUsageTool;
import io.github.mcoriax.mcidentityprofessions.bukkit.profession.WearClock;
import io.github.mcoriax.mcidentity.common.MCIdentityProvider;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

/**
 * The plugin on every server: it owns the start and stop order and holds the
 * services the commands and listeners use.
 */
public final class MCIdentityProfessionsLifecycle {

    private final JavaPlugin plugin;

    private PlatformScheduler scheduler;
    private MCIdentityProfessionsProvider provider;
    private StorageRetry storage;
    private ExperienceManager experience;
    private PassiveExpService passiveExp;
    private MCIdentityProvider identity;
    private ProfessionDisplay display;
    private WearClock wearClock;

    /**
     * @param plugin The plugin this starts and stops.
     */
    MCIdentityProfessionsLifecycle(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /** Starts the plugin. */
    void start() {
        PluginSettings.load(plugin, DefaultSettings.YAML);

        scheduler = PlatformSchedulers.create(plugin);
        logLicense(plugin.getConfig().getString("license", "free"));
        AgentAccess agents = AgentsConfig.access(plugin);
        plugin.getLogger().info("AI agent model: " + (agents.settings().globalModel(Modality.TEXT)
            ? "global (MCAgents)" : agents.settings().model(Modality.TEXT)));

        identity = loadIdentity();
        if (identity == null || !startStorage(agents)) {
            plugin.getServer().getPluginManager().disablePlugin(plugin);
            return;
        }
        provider.setSwapCooldownMinutes(plugin.getConfig().getInt("profession_swap_cooldown", 0));
        loadOwnProfessions();
        experience = new ExperienceManager(this);
        passiveExp = new PassiveExpService(this);
        passiveExp.start();
        wearClock = WearClock.of(this);
        wearClock.flushRegularly(this);
        registerCommand();
        registerListeners();
        BukkitProfessionToolPort port = new BukkitProfessionToolPort(this);
        AgentServices.register(plugin, List.of(new MyProfessionTool(port), new SetPlayerProfessionTool(port),
            new ProfessionUsageTool(port)));
        AgentServices.register(plugin, new ProfessionEntries(plugin, provider).tools());
        display = new ProfessionDisplay(provider);
        identity.registerDisplay(display);
        // Last, so an add-on that depends on this plugin finds it ready.
        plugin.getServer().getServicesManager().register(MCIdentityProfessionsProvider.class, provider, plugin, ServicePriority.Normal);

        plugin.getLogger().info("MCIdentityProfessionsPlugin has been enabled!");
    }

    /** Stops the plugin, also after a refused or failed start. */
    void stop() {
        plugin.getServer().getServicesManager().unregisterAll(plugin);
        if (storage != null) {
            storage.stop();
        }
        // The buffered EXP needs the storage that closes below.
        if (passiveExp != null) {
            passiveExp.stop();
        }
        // Quit events do not fire for the players still online.
        if (wearClock != null) {
            wearClock.flushAll();
        }
        if (display != null) {
            identity.unregisterDisplay(display);
        }
        if (provider != null) {
            provider.stopAllEffects();
            provider.shutdown();
        }
        plugin.getLogger().info("MCIdentityProfessionsPlugin has been disabled!");
    }

    /** Takes the provider of MCIdentity, which this plugin needs for stats and the display. */
    private MCIdentityProvider loadIdentity() {
        try {
            // Added in MCIdentity 10.0.0, the first version with identity keys.
            Class.forName("io.github.mcoriax.mcidentity.api.model.KeyCause");
        } catch (ClassNotFoundException e) {
            plugin.getLogger().severe("MCIdentity 10.0.0 or newer is needed. Disabling...");
            return null;
        }
        MCIdentityProvider loaded = plugin.getServer().getServicesManager().load(MCIdentityProvider.class);
        if (loaded == null) {
            plugin.getLogger().severe("MCIdentity did not start. Disabling...");
        }
        return loaded;
    }

    /**
     * Creates the provider over the backend named by {@code database.type}. The
     * professions are stored in it once it answers.
     * @param agents What the agent work of this plugin runs on.
     * @return False when the backend cannot be created from the configuration.
     */
    private boolean startStorage(AgentAccess agents) {
        String type = plugin.getConfig().getString("database.type", "sqlite");
        try {
            provider = MCIdentityProfessionsProvider.create(type,
                DatabaseOptions.read(plugin.getConfig(), plugin.getDataFolder(), type, "mcidentityprofessions.db"),
                new BukkitProfessionServer(this), plugin.getLogger(), agents, PluginLogs.of(plugin));
        } catch (IllegalArgumentException e) {
            plugin.getLogger().severe(e.getMessage() + " Disabling...");
            return false;
        }
        storage = new StorageRetry(scheduler, plugin.getLogger(), type, "registered professions",
            provider::initializeStorage);
        // A central server may still be starting: players wait until their data can be read.
        if (provider.isRemoteStorage()) {
            register(new PlayerLoginListener(plugin, provider, storage::isInitialized));
        }
        // The first tick runs after every plugin is enabled, so the add-ons' professions are stored too.
        scheduler.runGlobalLater(() -> {
            if (provider.getProfessions().size() == 1) {
                plugin.getLogger().warning("No professions are configured. Add them to the settings, or install "
                    + "an add-on such as MCIdentityProfessionExamples.");
            }
            storage.start();
        }, 1L);
        return true;
    }

    private void loadOwnProfessions() {
        ConfigurationSection professions = plugin.getConfig().getConfigurationSection("professions");
        if (professions != null) {
            provider.registerProfessions(professions.getValues(false));
        }
    }

    private void registerCommand() {
        PluginCommand command = plugin.getCommand("profession");
        command.setExecutor(new ProfessionCommand(this));
        command.setTabCompleter(new ProfessionTabCompleter(provider));
        PluginVersions.enable(plugin, "profession", Permissions.VERSION);
        AgentCommands.enable(plugin, "profession", "mcoriax.mcidentity.professions.command");
        PluginLogs.enable(plugin, "profession", "mcoriax.mcidentity.professions.command");
    }

    private void registerListeners() {
        register(new ProfessionListener(this));
        register(new IdentityKeyListener(this));
        register(new PlacedBlockListener());
        ExpListeners.create(this).forEach(this::register);
    }

    private void register(Listener listener) {
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    private void logLicense(String license) {
        if (license.equalsIgnoreCase("free")) {
            plugin.getLogger().info("Running with free license. Some features may be limited.");
        } else if (license.equalsIgnoreCase("premium")) {
            plugin.getLogger().info("Running with premium license. All features enabled!");
        } else {
            plugin.getLogger().warning("Unknown license type in the settings. Defaulting to free license.");
        }
    }

    /** {@return the plugin as the server knows it, for its logger, its keys and its listeners} */
    public JavaPlugin plugin() {
        return plugin;
    }

    /** {@return the scheduler that runs work on the right thread of this server} */
    public PlatformScheduler scheduler() {
        return scheduler;
    }

    /** {@return the provider of MCIdentity, for stats and the display} */
    public MCIdentityProvider identity() {
        return identity;
    }

    /** {@return the provider, for this plugin's own classes; other plugins take it from the services manager} */
    public MCIdentityProfessionsProvider provider() {
        return provider;
    }

    /** {@return the service that awards profession EXP} */
    public ExperienceManager experience() {
        return experience;
    }

    /** {@return the service that awards playtime EXP} */
    public WearClock wearClock() {
        return wearClock;
    }

    public PassiveExpService passiveExp() {
        return passiveExp;
    }
}
