package dev.anonymity;

import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** Entry point: wires up the {@code /sirius} command, the listener and the aura task. */
public final class AnonymityPlugin extends JavaPlugin {

    private SiriusManager manager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.manager = new SiriusManager(this);
        SiriusListener listener = new SiriusListener(this, manager);

        getCommand("sirius").setExecutor(new SiriusCommand(manager));
        getServer().getPluginManager().registerEvents(listener, this);

        // Covers /reload: players already online still get their permission
        // and any stash left over from a crash.
        for (Player player : getServer().getOnlinePlayers()) {
            manager.handleJoin(player);
            listener.grantIfAllowed(player);
        }

        manager.startTickTask();
        getLogger().info("Sirius enabled.");
    }

    @Override
    public void onDisable() {
        if (manager != null) {
            // Turn everyone back so nobody is left disguised without their items.
            manager.restoreAll();
        }
        getLogger().info("Sirius disabled.");
    }

    public SiriusManager getManager() {
        return manager;
    }
}
