package dev.anonymity;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.Plugin;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Keeps the Sirius disguise airtight: no real quit message, no kit drops on
 * death, a fresh kit on respawn, hidden from the tab list and server list, and
 * {@code /sirius} granted only to the allowed players.
 */
final class SiriusListener implements Listener {

    static final String PERMISSION = "anonymity.sirius";

    private final Plugin plugin;
    private final SiriusManager manager;

    SiriusListener(Plugin plugin, SiriusManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    /** Grants the /sirius permission so the command shows up in tab-complete for them only. */
    void grantIfAllowed(Player player) {
        if (manager.isAllowed(player) && !player.hasPermission(PERMISSION)) {
            player.addAttachment(plugin, PERMISSION, true);
            player.updateCommands();
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        manager.handleJoin(player);
        grantIfAllowed(player);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (manager.isSirius(player)) {
            // The real player already "left"; Sirius leaves without a trace.
            event.quitMessage(null);
        }
        manager.handleQuit(player);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (!manager.isSirius(player)) {
            return;
        }
        // The kit is restocked on respawn, so nothing drops for others to loot.
        event.getDrops().clear();
        event.setDroppedExp(0);
        event.setKeepInventory(false);
    }

    /** Picking up the kit would announce netherite advancements; keep Sirius silent. */
    @EventHandler
    public void onAdvancement(PlayerAdvancementDoneEvent event) {
        if (manager.isSirius(event.getPlayer())) {
            event.message(null);
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (manager.isSirius(player)) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.isOnline() && manager.isSirius(player)) {
                    manager.restock(player);
                }
            });
        }
    }

    /** Server list: Sirius isn't counted or shown in the hover sample. */
    @EventHandler
    public void onPing(PaperServerListPingEvent event) {
        Set<UUID> hidden = new HashSet<>();
        manager.activeIds().forEach(hidden::add);
        if (hidden.isEmpty()) {
            return;
        }
        int removed = 0;
        for (UUID id : hidden) {
            if (Bukkit.getPlayer(id) != null) {
                removed++;
            }
        }
        event.setNumPlayers(Math.max(0, event.getNumPlayers() - removed));
        event.getListedPlayers().removeIf(info -> hidden.contains(info.id()));
    }
}
