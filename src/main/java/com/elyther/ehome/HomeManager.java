package com.elyther.ehome;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class HomeManager {

    private final EHome plugin;
    private final HomeStorage storage;

    // Player UUID -> Home Slot -> Home
    private final Map<UUID, Map<Integer, Home>> homes = new HashMap<>();

    public HomeManager(EHome plugin, HomeStorage storage) {
        this.plugin = plugin;
        this.storage = storage;

        loadHomes();
    }

    /**
     * Load every home from SQLite when the plugin starts.
     */
    private void loadHomes() {

        // We load homes when players are needed.
        // This method intentionally keeps the cache clean.
    }

    /**
     * Loads a player's homes into memory.
     */
    public void loadPlayerHomes(UUID uuid) {

        if (homes.containsKey(uuid)) {
            return;
        }

        Map<Integer, Home> playerHomes = new HashMap<>();

        List<Home> savedHomes = storage.getHomes(uuid);

        for (Home home : savedHomes) {
            playerHomes.put(home.slot(), home);
        }

        homes.put(uuid, playerHomes);
    }

    /**
     * Gets a player's home.
     */
    public Home getHome(UUID uuid, int slot) {

        loadPlayerHomes(uuid);

        Map<Integer, Home> playerHomes = homes.get(uuid);

        if (playerHomes == null) {
            return null;
        }

        return playerHomes.get(slot);
    }

    /**
     * Checks whether a player has a home in a slot.
     */
    public boolean hasHome(UUID uuid, int slot) {
        return getHome(uuid, slot) != null;
    }

    /**
     * Set or replace a home.
     */
    public void setHome(Player player, int slot) {

        UUID uuid = player.getUniqueId();

        loadPlayerHomes(uuid);

        Location location = player.getLocation();

        if (location.getWorld() == null) {
            return;
        }

        Home home = new Home(
                uuid,
                slot,
                location.getWorld().getName(),
                location.getX(),
                location.getY(),
                location.getZ(),
                location.getYaw(),
                location.getPitch()
        );

        homes.computeIfAbsent(uuid, key -> new HashMap<>())
                .put(slot, home);

        storage.saveHome(home);
    }

    /**
     * Delete a home.
     */
    public void deleteHome(UUID uuid, int slot) {

        loadPlayerHomes(uuid);

        Map<Integer, Home> playerHomes = homes.get(uuid);

        if (playerHomes != null) {
            playerHomes.remove(slot);
        }

        storage.deleteHome(uuid, slot);
    }

    /**
     * Returns how many homes the player currently has.
     */
    public int getUsedHomes(UUID uuid) {

        loadPlayerHomes(uuid);

        Map<Integer, Home> playerHomes = homes.get(uuid);

        if (playerHomes == null) {
            return 0;
        }

        return playerHomes.size();
    }

    /**
     * Returns the maximum number of homes a player can use.
     *
     * Normal players:
     * config -> homes.default
     *
     * VIP:
     * config -> homes.vip.amount
     *
     * Maximum possible slots are always 5.
     */
    public int getMaxHomes(Player player) {

        int normalLimit = plugin.getConfig()
                .getInt("homes.default", 2);

        int maxHomes = Math.min(normalLimit, 5);

        boolean vipEnabled = plugin.getConfig()
                .getBoolean("homes.vip.enabled", true);

        String vipPermission = plugin.getConfig()
                .getString("homes.vip.permission", "ehome.vip");

        int vipAmount = plugin.getConfig()
                .getInt("homes.vip.amount", 5);

        if (vipEnabled
                && vipPermission != null
                && !vipPermission.isEmpty()
                && player.hasPermission(vipPermission)) {

            maxHomes = Math.min(vipAmount, 5);
        }

        return Math.max(maxHomes, 0);
    }

    /**
     * Checks if the player is allowed to use this home slot.
     */
    public boolean canUseSlot(Player player, int slot) {

        if (slot < 1 || slot > 5) {
            return false;
        }

        return slot <= getMaxHomes(player);
    }

    /**
     * Teleports the player to a home after the configured countdown.
     */
    public void teleportToHome(Player player, int slot) {

        Home home = getHome(player.getUniqueId(), slot);

        if (home == null) {
            sendMessage(player, "messages.home-not-set");
            return;
        }

        World world = Bukkit.getWorld(home.world());

        if (world == null) {
            sendMessage(player, "messages.world-not-found");
            return;
        }

        Location target = new Location(
                world,
                home.x(),
                home.y(),
                home.z(),
                home.yaw(),
                home.pitch()
        );

        int countdown = plugin.getConfig()
                .getInt("teleport.countdown", 3);

        if (countdown < 1) {
            countdown = 1;
        }

        final int finalCountdown = countdown;

        new BukkitRunnable() {

            int seconds = finalCountdown;

            @Override
            public void run() {

                if (!player.isOnline()) {
                    cancel();
                    return;
                }

                if (seconds > 0) {

                    String message = plugin.getConfig()
                            .getString(
                                    "teleport.countdown-message",
                                    "&bTeleporting in &f%seconds%&b..."
                            );

                    message = message.replace(
                            "%seconds%",
                            String.valueOf(seconds)
                    );

                    sendActionBar(player, message);

                    playCountdownSound(player);

                    seconds--;
                    return;
                }

                player.teleportAsync(target).thenAccept(success -> {

                    if (success) {

                        String message = plugin.getConfig()
                                .getString(
                                        "messages.teleported",
                                        "&aData synchronized successfully."
                                );

                        sendActionBar(player, message);

                        playTeleportSound(player);

                    } else {

                        sendMessage(
                                player,
                                "messages.teleport-failed"
                        );
                    }
                });

                cancel();
            }

        }.runTaskTimer(plugin, 0L, 20L);
    }

    /**
     * Plays countdown sound.
     */
    private void playCountdownSound(Player player) {

        String soundName = plugin.getConfig()
                .getString(
                        "teleport.countdown-sound",
                        "BLOCK_NOTE_BLOCK_PLING"
                );

        try {

            org.bukkit.Sound sound =
                    org.bukkit.Sound.valueOf(soundName.toUpperCase());

            player.playSound(
                    player.getLocation(),
                    sound,
                    1.0f,
                    1.0f
            );

        } catch (IllegalArgumentException ignored) {
            // Invalid sound in config.
        }
    }

    /**
     * Plays teleport sound.
     */
    private void playTeleportSound(Player player) {

        String soundName = plugin.getConfig()
                .getString(
                        "teleport.teleport-sound",
                        "ENTITY_ENDERMAN_TELEPORT"
                );

        try {

            org.bukkit.Sound sound =
                    org.bukkit.Sound.valueOf(soundName.toUpperCase());

            player.playSound(
                    player.getLocation(),
                    sound,
                    1.0f,
                    1.0f
            );

        } catch (IllegalArgumentException ignored) {
            // Invalid sound in config.
        }
    }

    /**
     * Sends an ActionBar message.
     *
     * This appears just above the XP bar.
     */
    public void sendActionBar(Player player, String message) {

        String colored = plugin.color(message);

        Component component =
                LegacyComponentSerializer.legacySection()
                        .deserialize(colored);

        player.sendActionBar(component);
    }

    /**
     * Sends a normal chat message from lang.yml.
     */
    public void sendMessage(Player player, String path) {

        String message = plugin.getConfig()
                .getString(path);

        if (message == null) {
            message = path;
        }

        player.sendMessage(plugin.color(message));
    }

    /**
     * Home data.
     */
    public record Home(
            UUID uuid,
            int slot,
            String world,
            double x,
            double y,
            double z,
            float yaw,
            float pitch
    ) {
    }
}
