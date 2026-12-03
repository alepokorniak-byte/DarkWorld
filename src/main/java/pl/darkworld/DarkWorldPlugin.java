package pl.darkworld;

import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class DarkWorldPlugin extends JavaPlugin {

    private PortalRegistry registry;
    private DarkWorld darkWorld;
    private NamespacedKey originKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        originKey = new NamespacedKey(this, "origin");

        registry = new PortalRegistry(this);
        registry.load();

        darkWorld = new DarkWorld(this);
        darkWorld.setup();

        getServer().getPluginManager().registerEvents(new DiamondListener(this), this);
        getServer().getPluginManager().registerEvents(new PortalListener(this), this);

        DarkWorldCommand command = new DarkWorldCommand(this);
        PluginCommand pc = Objects.requireNonNull(getCommand("darkworld"));
        pc.setExecutor(command);
        pc.setTabCompleter(command);
    }

    @Override
    public void onDisable() {
        if (registry != null) registry.save();
    }

    public PortalRegistry registry() { return registry; }
    public DarkWorld darkWorld() { return darkWorld; }
    public NamespacedKey originKey() { return originKey; }
}
