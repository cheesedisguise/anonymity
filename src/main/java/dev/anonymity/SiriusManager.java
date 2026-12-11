package dev.anonymity;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Owns the Sirius disguise: swapping the player's name and skin to Sirius,
 * hiding them from the tab list, faking the leave/join messages, and keeping
 * their own inventory safe (in memory and on disk) while they wear the
 * always-restocked Sirius kit.
 */
public final class SiriusManager {

    private final AnonymityPlugin plugin;
    private final CutsceneRunner cutscene;
    private final Particle auraParticle;       // enchantment table (idle aura)
    private final Particle dustParticle;       // coloured dust (cutscene)
    private final Particle explosionParticle;  // cutscene flash
    private final File stashFolder;

    private final Map<UUID, SiriusState> active = new HashMap<>();
    private final Map<UUID, BukkitTask> animating = new HashMap<>();
    private BukkitTask tickTask;

    SiriusManager(AnonymityPlugin plugin) {
        this.plugin = plugin;
        this.auraParticle = resolveParticle("ENCHANT", "ENCHANTMENT_TABLE");
        this.dustParticle = resolveParticle("DUST", "REDSTONE");
        this.explosionParticle = resolveParticle("EXPLOSION", "EXPLOSION_LARGE");
        this.cutscene = new CutsceneRunner(plugin, this);
        this.stashFolder = new File(plugin.getDataFolder(), "stash");
    }

    /** What we need to turn Sirius back into the real player. */
    private record SiriusState(String originalName, PlayerProfile originalProfile) {
    }

    // ---------------------------------------------------------------- access

    public boolean isSirius(Player player) {
        return active.containsKey(player.getUniqueId());
    }

    String siriusName() {
        return plugin.getConfig().getString("sirius.name", "Sirius");
    }

    /** Whether this player may use /sirius (checked against their real name). */
    boolean isAllowed(Player player) {
        SiriusState state = active.get(player.getUniqueId());
        String realName = state != null ? state.originalName() : player.getName();
        List<String> allowed = plugin.getConfig().getStringList("sirius.allowed-players");
        for (String name : allowed) {
            if (name.equalsIgnoreCase(realName)) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- toggle

    public void toggle(Player player) {
        UUID id = player.getUniqueId();
        if (animating.containsKey(id)) {
            player.sendMessage(Component.text("Hold still, you're mid-transformation...", NamedTextColor.GOLD));
            return;
        }
        if (isSirius(player)) {
            startTransform(player, false, () -> becomeSelf(player, true));
        } else {
            startTransform(player, true, () -> becomeSirius(player));
        }
    }

    /** Runs the change immediately, or wrapped in the cutscene if enabled. */
    private void startTransform(Player player, boolean incoming, Runnable change) {
        if (!plugin.getConfig().getBoolean("cutscene.enabled", true)) {
            change.run();
            return;
        }
        UUID id = player.getUniqueId();
        BukkitTask task = cutscene.play(player, incoming, change, () -> animating.remove(id));
        animating.put(id, task);
    }

    private void becomeSirius(Player player) {
        if (!player.isOnline() || isSirius(player)) {
            return;
        }
        String originalName = player.getName();
        PlayerProfile originalProfile = player.getPlayerProfile().clone();

        // Save the real inventory before anything touches it. Disk first, so a
        // crash while disguised can never lose the player's own items.
        if (!saveStash(player)) {
            player.sendMessage(Component.text("Couldn't save your inventory, so you stay yourself.",
                    NamedTextColor.RED));
            return;
        }
        active.put(player.getUniqueId(), new SiriusState(originalName, originalProfile));

        broadcastStatus(player, originalName, "multiplayer.player.left");

        restock(player);

        PlayerProfile sirius = Bukkit.createProfileExact(player.getUniqueId(), siriusName());
        String value = plugin.getConfig().getString("sirius.skin.value", "");
        String signature = plugin.getConfig().getString("sirius.skin.signature", "");
        if (!value.isEmpty() && !signature.isEmpty()) {
            sirius.setProperty(new ProfileProperty("textures", value, signature));
        }
        player.setPlayerProfile(sirius);
        player.displayName(Component.text(siriusName()));
        player.playerListName(Component.text(siriusName()));

        // setPlayerProfile re-sends the player to everyone, which lists them
        // again, so hide them from the tab list once that has gone out.
        Bukkit.getScheduler().runTaskLater(plugin, () -> hideFromTabList(player), 3L);
    }

    /**
     * Turns Sirius back into the real player.
     *
     * @param announce send the fake "joined the game" line (false on logout / shutdown)
     */
    private void becomeSelf(Player player, boolean announce) {
        SiriusState state = active.remove(player.getUniqueId());
        if (state == null) {
            return;
        }
        restoreStash(player);
        removeEffects(player);

        player.setPlayerProfile(state.originalProfile());
        player.displayName(null);
        player.playerListName(null);
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (!viewer.equals(player)) {
                viewer.listPlayer(player);
            }
        }
        if (announce) {
            broadcastStatus(player, state.originalName(), "multiplayer.player.joined");
        }
    }

    /** Full kit, full health, full hunger, no fire. Used on transform and respawn. */
    void restock(Player player) {
        SiriusKit.equip(player);
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        player.setHealth(maxHealth != null ? maxHealth.getValue() : 20.0);
        player.setFoodLevel(20);
        player.setSaturation(20f);
        player.setFireTicks(0);
        player.setFallDistance(0f);
        applyEffects(player);
    }

    /** A vanilla-identical (translated, yellow) join/leave line for everyone else. */
    private void broadcastStatus(Player player, String name, String translationKey) {
        Component message = Component.translatable(translationKey, NamedTextColor.YELLOW, Component.text(name));
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (!viewer.equals(player)) {
                viewer.sendMessage(message);
            }
        }
        Bukkit.getConsoleSender().sendMessage(message);
    }

    // ------------------------------------------------------------ tab list

    private void hideFromTabList(Player sirius) {
        if (!sirius.isOnline() || !isSirius(sirius)) {
            return;
        }
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (!viewer.equals(sirius)) {
                viewer.unlistPlayer(sirius);
            }
        }
    }

    /** A player just joined: hide every active Sirius from their tab list. */
    void hideSiriusFrom(Player viewer) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!viewer.isOnline()) {
                return;
            }
            for (UUID id : active.keySet()) {
                Player sirius = Bukkit.getPlayer(id);
                if (sirius != null && !sirius.equals(viewer)) {
                    viewer.unlistPlayer(sirius);
                }
            }
        }, 3L);
    }

    Iterable<UUID> activeIds() {
        return active.keySet();
    }

    // ------------------------------------------------------------ lifecycle

    /** Logout while disguised: give the real items back so they are what gets saved. */
    void handleQuit(Player player) {
        BukkitTask task = animating.remove(player.getUniqueId());
        if (task != null) {
            task.cancel();
        }
        SiriusState state = active.remove(player.getUniqueId());
        if (state != null) {
            restoreStash(player);
            removeEffects(player);
        }
    }

    /** Join: recover a stash left behind by a crash, so items are never lost. */
    void handleJoin(Player player) {
        if (!isSirius(player) && stashFile(player.getUniqueId()).exists()) {
            restoreStash(player);
            plugin.getLogger().info("Restored " + player.getName() + "'s saved inventory from a previous Sirius session.");
        }
        hideSiriusFrom(player);
    }

    /** Reverts every Sirius quietly; used on plugin disable. */
    public void restoreAll() {
        if (tickTask != null) {
            tickTask.cancel();
            tickTask = null;
        }
        for (BukkitTask task : Map.copyOf(animating).values()) {
            task.cancel();
        }
        animating.clear();
        for (UUID id : Map.copyOf(active).keySet()) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                becomeSelf(player, false);
            } else {
                active.remove(id);
            }
        }
    }

    // ------------------------------------------------------------ stash

    private File stashFile(UUID id) {
        return new File(stashFolder, id + ".yml");
    }

    private boolean saveStash(Player player) {
        YamlConfiguration yaml = new YamlConfiguration();
        ItemStack[] contents = player.getInventory().getContents();
        yaml.set("items", Base64.getEncoder().encodeToString(ItemStack.serializeItemsAsBytes(contents)));
        yaml.set("level", player.getLevel());
        yaml.set("exp", (double) player.getExp());
        try {
            if (!stashFolder.exists() && !stashFolder.mkdirs()) {
                throw new IOException("could not create " + stashFolder);
            }
            yaml.save(stashFile(player.getUniqueId()));
            return true;
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().severe("Could not save inventory for " + player.getName() + ": " + e.getMessage());
            return false;
        }
    }

    private void restoreStash(Player player) {
        File file = stashFile(player.getUniqueId());
        if (!file.exists()) {
            return;
        }
        try {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            ItemStack[] contents = ItemStack.deserializeItemsFromBytes(
                    Base64.getDecoder().decode(yaml.getString("items", "")));
            player.getInventory().clear();
            player.getInventory().setContents(contents);
            player.setLevel(yaml.getInt("level", 0));
            player.setExp((float) yaml.getDouble("exp", 0.0));
            player.updateInventory();
            if (!file.delete()) {
                plugin.getLogger().warning("Could not delete " + file + "; it will be re-applied on next join.");
            }
        } catch (RuntimeException e) {
            // Keep the file so nothing is lost; an admin can retry by rejoining.
            plugin.getLogger().severe("Could not restore inventory for " + player.getName()
                    + " (kept " + file.getName() + "): " + e.getMessage());
        }
    }

    // ------------------------------------------------------------ effects

    private void applyEffects(Player player) {
        if (!plugin.getConfig().getBoolean("effects.enabled", true)) {
            return;
        }
        int strength = plugin.getConfig().getInt("effects.strength-amplifier", 1);
        int speed = plugin.getConfig().getInt("effects.speed-amplifier", 1);
        // ambient=false, particles=false (hidden), icon=false.
        player.addPotionEffect(new PotionEffect(
                PotionEffectType.STRENGTH, PotionEffect.INFINITE_DURATION, strength, false, false, false));
        player.addPotionEffect(new PotionEffect(
                PotionEffectType.SPEED, PotionEffect.INFINITE_DURATION, speed, false, false, false));
    }

    private void removeEffects(Player player) {
        for (PotionEffect effect : player.getActivePotionEffects()) {
            if (effect.getDuration() == PotionEffect.INFINITE_DURATION
                    && (effect.getType().equals(PotionEffectType.STRENGTH)
                    || effect.getType().equals(PotionEffectType.SPEED))) {
                player.removePotionEffect(effect.getType());
            }
        }
    }

    // ----------------------------------------------------- particle helpers

    Particle dustParticle() {
        return dustParticle;
    }

    Particle explosionParticle() {
        return explosionParticle;
    }

    /** Configured dust colour/size for the cutscene. */
    Particle.DustOptions dustOptions() {
        int r = clampColor(plugin.getConfig().getInt("particles.color.red", 245));
        int g = clampColor(plugin.getConfig().getInt("particles.color.green", 182));
        int b = clampColor(plugin.getConfig().getInt("particles.color.blue", 122));
        float size = (float) plugin.getConfig().getDouble("particles.size", 1.5);
        return new Particle.DustOptions(Color.fromRGB(r, g, b), size);
    }

    private static int clampColor(int v) {
        return Math.max(0, Math.min(255, v));
    }

    // --------------------------------------------------------------- aura

    void startTickTask() {
        long interval = Math.max(1L, plugin.getConfig().getLong("particles.interval-ticks", 4L));
        int count = Math.max(1, plugin.getConfig().getInt("particles.count", 10));
        double radius = plugin.getConfig().getDouble("particles.radius", 0.6);
        boolean particles = plugin.getConfig().getBoolean("particles.enabled", true) && auraParticle != null;

        tickTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (UUID id : active.keySet()) {
                Player player = Bukkit.getPlayer(id);
                if (player == null || !player.isOnline() || player.isDead()) {
                    continue;
                }
                applyEffects(player); // keep the infinite buffs topped up (e.g. after milk)
                if (particles) {
                    World world = player.getWorld();
                    Location center = player.getLocation().add(0, 1.0, 0);
                    world.spawnParticle(auraParticle, center, count, radius, radius, radius, 0.0);
                }
            }
        }, interval, interval);
    }

    /** Resolves the first particle name that exists on this server version. */
    private Particle resolveParticle(String... names) {
        for (String name : names) {
            try {
                return Particle.valueOf(name);
            } catch (IllegalArgumentException ignored) {
                // Try the next spelling.
            }
        }
        plugin.getLogger().warning("None of these particles exist on this version: " + String.join(", ", names));
        return null;
    }
}
