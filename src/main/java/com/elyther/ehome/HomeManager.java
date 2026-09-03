package com.elyther.ehome;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class HomeManager implements Listener {

    private final EHome plugin;
    private final HomeStorage storage;

    // Player UUID -> Home Slot -> Home
    private final Map<UUID, Map<Integer, Home>> homes = new HashMap<>();

    // Players currently waiting for teleport
    private final Map<UUID, BukkitRunnable> pendingTeleports = new HashMap<>();

    // Location where teleport countdown started
    private final Map<UUID, Location> teleportStartLocations = new HashMap<>();

    public HomeManager(EHome plugin, HomeStorage storage) {
        this.plugin = plugin;
        this.storage = storage;

        loadHomes();
    }

    /**
     * Load every home from SQLite when the plugin starts.
     */
    private void loadHomes() {

        // Homes are loaded when a player is needed.
        // This keeps the cache clean.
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
     * homes.default
     *
     * VIP:
     * homes.vip.amount
     *
     * Maximum possible slots: 5
     */
    public int getMaxHomes(Player player) {

        int normalLimit = plugin.getConfig()
                .getInt("homes.default", 2);

        int maxHomes = Math.min(normalLimit, 5);

        boolean vipEnabled = plugin.getConfig()
                .getBoolean("homes.vip.enabled", true);

        String vipPermission = plugin.getConfig()
                .getString(
                        "homes.vip.permission",
                        "ehome.vip"
                );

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
     * Checks whether this player currently has
     * a teleport countdown running.
     */
    public boolean isTeleporting(Player player) {
        return pendingTeleports.containsKey(player.getUniqueId());
    }

    /**
     * Teleports the player to a home after
     * the configured countdown.
     *
     * Moving cancels the teleport.
     */
    public void teleportToHome(Player player, int slot) {

        UUID uuid = player.getUniqueId();

        /*
         * Prevent multiple teleport countdowns
         * for the same player.
         */
        cancelTeleport(player, false);

        Home home = getHome(uuid, slot);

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

        /*
         * Save the location where the countdown started.
         */
        Location startLocation =
                player.getLocation().clone();

        teleportStartLocations.put(
                uuid,
                startLocation
        );

        int countdown = plugin.getConfig()
                .getInt(
                        "teleport.countdown",
                        3
                );

        if (countdown < 1) {
            countdown = 1;
        }

        final int finalCountdown = countdown;

        BukkitRunnable task = new BukkitRunnable() {

            int seconds = finalCountdown;

            @Override
            public void run() {

                /*
                 * Player left the server.
                 */
                if (!player.isOnline()) {

                    pendingTeleports.remove(uuid);
                    teleportStartLocations.remove(uuid);

                    cancel();
                    return;
                }

                /*
                 * Check movement every second.
                 *
                 * PlayerMoveEvent also checks movement instantly,
                 * but this is an additional safety check.
                 */
                if (hasPlayerMoved(player, startLocation)) {

                    cancelTeleport(player, true);

                    cancel();
                    return;
                }

                /*
                 * Countdown finished.
                 */
                if (seconds <= 0) {

                    pendingTeleports.remove(uuid);
                    teleportStartLocations.remove(uuid);

                    player.teleportAsync(target)
                            .thenAccept(success -> {

                                if (success) {

                                    String message =
                                            plugin.getConfig()
                                                    .getString(
                                                            "messages.teleported",
                                                            "&aTeleported!"
                                                    );

                                    sendActionBar(
                                            player,
                                            message
                                    );

                                    playSound(
                                            player,
                                            "teleport.teleport-sound",
                                            "ENTITY_ENDERMAN_TELEPORT"
                                    );

                                } else {

                                    sendMessage(
                                            player,
                                            "messages.teleport-failed"
                                    );
                                }
                            });

                    cancel();
                    return;
                }

                /*
                 * Countdown message.
                 */
                String message =
                        plugin.getConfig()
                                .getString(
                                        "teleport.countdown-message",
                                        "&bTeleporting in &f%seconds%&b..."
                                );

                message = message.replace(
                        "%seconds%",
                        String.valueOf(seconds)
                );

                sendActionBar(
                        player,
                        message
                );

                playSound(
                        player,
                        "teleport.countdown-sound",
                        "BLOCK_NOTE_BLOCK_PLING"
                );

                seconds--;
            }

        };

        pendingTeleports.put(
                uuid,
                task
        );

        /*
         * 20 ticks = 1 second.
         */
        task.runTaskTimer(
                plugin,
                0L,
                20L
        );
    }

    /**
     * Detects if the player changed position.
     *
     * Looking around does NOT cancel teleport.
     */
    private boolean hasPlayerMoved(
            Player player,
            Location start
    ) {

        Location current =
                player.getLocation();

        if (current.getWorld() == null
                || start.getWorld() == null) {

            return true;
        }

        if (!current.getWorld()
                .getUID()
                .equals(start.getWorld().getUID())) {

            return true;
        }

        double xDifference =
                current.getX() - start.getX();

        double yDifference =
                current.getY() - start.getY();

        double zDifference =
                current.getZ() - start.getZ();

        double distanceSquared =
                (xDifference * xDifference)
                        + (yDifference * yDifference)
                        + (zDifference * zDifference);

        /*
         * 0.01 = approximately 0.1 block movement.
         */
        return distanceSquared > 0.01;
    }

    /**
     * PlayerMoveEvent.
     *
     * Teleport is cancelled immediately when
     * the player actually moves.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerMove(PlayerMoveEvent event) {

        Player player = event.getPlayer();

        UUID uuid = player.getUniqueId();

        if (!pendingTeleports.containsKey(uuid)) {
            return;
        }

        Location from = event.getFrom();
        Location to = event.getTo();

        if (to == null) {
            return;
        }

        /*
         * Only position movement cancels.
         *
         * Looking around is allowed.
         */
        boolean moved =
                from.getX() != to.getX()
                        || from.getY() != to.getY()
                        || from.getZ() != to.getZ();

        if (!moved) {
            return;
        }

        cancelTeleport(player, true);
    }

    /**
     * Cancel teleport when player leaves the server.
     */
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {

        cancelTeleport(
                event.getPlayer(),
                false
        );
    }

    /**
     * Cancels a player's pending teleport.
     */
    public void cancelTeleport(
            Player player,
            boolean sendCancelMessage
    ) {

        UUID uuid = player.getUniqueId();

        BukkitRunnable task =
                pendingTeleports.remove(uuid);

        if (task != null) {
            task.cancel();
        }

        teleportStartLocations.remove(uuid);

        if (sendCancelMessage) {

            String message =
                    plugin.getConfig()
                            .getString(
                                    "messages.teleport-cancelled",
                                    "&cTeleport cancelled because you moved!"
                            );

            sendActionBar(
                    player,
                    message
            );

            playSound(
                    player,
                    "teleport.cancel-sound",
                    "ENTITY_VILLAGER_NO"
            );
        }
    }

    /**
     * Sends an ActionBar message.
     *
     * ActionBar appears above the XP bar.
     */
    public void sendActionBar(
            Player player,
            String message
    ) {

        String colored =
                plugin.color(message);

        Component component =
                LegacyComponentSerializer
                        .legacySection()
                        .deserialize(colored);

        player.sendActionBar(component);
    }

    /**
     * Sends a normal chat message.
     */
    public void sendMessage(
            Player player,
            String path
    ) {

        String message =
                plugin.getConfig()
                        .getString(path);

        if (message == null) {
            message = path;
        }

        player.sendMessage(
                plugin.color(message)
        );
    }

    /**
     * Plays a sound from config.
     */
    private void playSound(
            Player player,
            String configPath,
            String defaultSound
    ) {

        String soundName =
                plugin.getConfig()
                        .getString(
                                configPath,
                                defaultSound
                        );

        try {

            Sound sound =
                    Sound.valueOf(
                            soundName.toUpperCase()
                    );

            player.playSound(
                    player.getLocation(),
                    sound,
                    1.0f,
                    1.0f
            );

        } catch (IllegalArgumentException ignored) {
            // Invalid sound name in config.
        }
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
