package com.elyther.ehome;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class HomeManager implements Listener {

    private final EHome plugin;
    private final HomeStorage storage;

    private final Map<UUID, Map<Integer, Home>> homes =
            new HashMap<>();

    private final Map<UUID, BukkitRunnable> pendingTeleports =
            new HashMap<>();

    private final Map<UUID, Location> teleportStartLocations =
            new HashMap<>();

    public HomeManager(
            EHome plugin,
            HomeStorage storage
    ) {
        this.plugin = plugin;
        this.storage = storage;
    }

    // =========================================================
    // LOAD HOMES
    // =========================================================

    public void loadHomes(UUID uuid) {

        Map<Integer, Home> playerHomes =
                new HashMap<>();

        for (Home home : storage.getHomes(uuid)) {
            playerHomes.put(
                    home.slot(),
                    home
            );
        }

        homes.put(
                uuid,
                playerHomes
        );
    }

    // =========================================================
    // GET PLAYER HOMES
    // =========================================================

    private Map<Integer, Home> getPlayerHomes(UUID uuid) {

        if (!homes.containsKey(uuid)) {
            loadHomes(uuid);
        }

        return homes.get(uuid);
    }

    // =========================================================
    // SET HOME
    // =========================================================

    public boolean setHome(
            Player player,
            int slot
    ) {

        if (slot < 1 || slot > 5) {
            return false;
        }

        if (!canUseSlot(player, slot)) {
            return false;
        }

        Location location =
                player.getLocation();

        if (location.getWorld() == null) {
            return false;
        }

        Home home = new Home(
                player.getUniqueId(),
                slot,
                location.getWorld().getName(),
                location.getX(),
                location.getY(),
                location.getZ(),
                location.getYaw(),
                location.getPitch()
        );

        getPlayerHomes(
                player.getUniqueId()
        ).put(
                slot,
                home
        );

        storage.saveHome(home);

        return true;
    }

    // =========================================================
    // DELETE HOME
    // =========================================================

    public boolean deleteHome(
            UUID uuid,
            int slot
    ) {

        if (slot < 1 || slot > 5) {
            return false;
        }

        Map<Integer, Home> playerHomes =
                getPlayerHomes(uuid);

        if (!playerHomes.containsKey(slot)) {
            return false;
        }

        playerHomes.remove(slot);

        storage.deleteHome(
                uuid,
                slot
        );

        return true;
    }

    // =========================================================
    // GET HOME
    // =========================================================

    public Home getHome(
            UUID uuid,
            int slot
    ) {

        return getPlayerHomes(uuid)
                .get(slot);
    }

    // =========================================================
    // HAS HOME
    // =========================================================

    public boolean hasHome(
            UUID uuid,
            int slot
    ) {

        return getPlayerHomes(uuid)
                .containsKey(slot);
    }

    // =========================================================
    // USED HOMES
    // =========================================================

    public int getUsedHomes(UUID uuid) {

        return getPlayerHomes(uuid)
                .size();
    }

    // =========================================================
    // MAX HOMES
    //
    // Normal = 2
    // VIP    = 3
    // VIP+   = 5
    // =========================================================

    public int getMaxHomes(Player player) {

        int maxHomes =
                plugin.getConfig().getInt(
                        "homes.default",
                        2
                );

        // -----------------------------------------------------
        // VIP
        // -----------------------------------------------------

        boolean vipEnabled =
                plugin.getConfig().getBoolean(
                        "homes.vip.enabled",
                        true
                );

        String vipPermission =
                plugin.getConfig().getString(
                        "homes.vip.permission",
                        "ehome.vip"
                );

        if (vipEnabled &&
                player.hasPermission(vipPermission)) {

            int vipAmount =
                    plugin.getConfig().getInt(
                            "homes.vip.amount",
                            3
                    );

            maxHomes =
                    Math.max(
                            maxHomes,
                            vipAmount
                    );
        }

        // -----------------------------------------------------
        // VIP+
        // -----------------------------------------------------

        boolean vipPlusEnabled =
                plugin.getConfig().getBoolean(
                        "homes.vipplus.enabled",
                        true
                );

        String vipPlusPermission =
                plugin.getConfig().getString(
                        "homes.vipplus.permission",
                        "ehome.vipplus"
                );

        if (vipPlusEnabled &&
                player.hasPermission(vipPlusPermission)) {

            int vipPlusAmount =
                    plugin.getConfig().getInt(
                            "homes.vipplus.amount",
                            5
                    );

            maxHomes =
                    Math.max(
                            maxHomes,
                            vipPlusAmount
                    );
        }

        return Math.min(
                maxHomes,
                5
        );
    }

    // =========================================================
    // CAN USE SLOT
    // =========================================================

    public boolean canUseSlot(
            Player player,
            int slot
    ) {

        if (slot < 1 || slot > 5) {
            return false;
        }

        return slot <= getMaxHomes(player);
    }

    // =========================================================
    // TELEPORT TO OWN HOME
    // =========================================================

    public void teleportToHome(
            Player player,
            int slot
    ) {

        Home home =
                getHome(
                        player.getUniqueId(),
                        slot
                );

        if (home == null) {

            sendMessage(
                    player,
                    "messages.home-not-set"
            );

            return;
        }

        teleportToLocation(
                player,
                home
        );
    }

    // =========================================================
    // TELEPORT TO ANOTHER PLAYER HOME
    // ADMIN
    // =========================================================

    public void teleportToPlayerHome(
            Player admin,
            UUID targetUUID,
            int slot
    ) {

        if (!admin.hasPermission("ehome.admin")) {

            sendMessage(
                    admin,
                    "messages.no-permission"
            );

            return;
        }

        Home home =
                getHome(
                        targetUUID,
                        slot
                );

        if (home == null) {

            sendMessage(
                    admin,
                    "messages.target-home-not-set"
            );

            return;
        }

        teleportToLocation(
                admin,
                home
        );
    }

    // =========================================================
    // TELEPORT TO LOCATION
    // =========================================================

    public void teleportToLocation(
            Player player,
            Home home
    ) {

        if (home == null) {

            sendMessage(
                    player,
                    "messages.home-not-set"
            );

            return;
        }

        World world =
                Bukkit.getWorld(
                        home.world()
                );

        if (world == null) {

            sendMessage(
                    player,
                    "messages.world-not-found"
            );

            return;
        }

        Location target =
                new Location(
                        world,
                        home.x(),
                        home.y(),
                        home.z(),
                        home.yaw(),
                        home.pitch()
                );

        // Cancel previous teleport
        cancelTeleport(player);

        teleportStartLocations.put(
                player.getUniqueId(),
                player.getLocation().clone()
        );

        int countdown =
                plugin.getConfig().getInt(
                        "teleport.countdown",
                        3
                );

        if (countdown < 1) {
            countdown = 1;
        }

        final int finalCountdown =
                countdown;

        BukkitRunnable task =
                new BukkitRunnable() {

                    int seconds =
                            finalCountdown;

                    @Override
                    public void run() {

                        if (!player.isOnline()) {

                            cancelTeleport(player);
                            cancel();

                            return;
                        }

                        // =========================================
                        // COUNTDOWN
                        // =========================================

                        if (seconds > 0) {

                            String message =
                                    plugin.getConfig()
                                            .getString(
                                                    "teleport.countdown-message",
                                                    "&bTeleporting in &f%seconds%&b..."
                                            );

                            message =
                                    message.replace(
                                            "%seconds%",
                                            String.valueOf(seconds)
                                    );

                            sendActionBar(
                                    player,
                                    message
                            );

                            playSoundFromConfig(
                                    player,
                                    "teleport.countdown-sound"
                            );

                            seconds--;

                            return;
                        }

                        // =========================================
                        // TELEPORT
                        // =========================================

                        teleportStartLocations.remove(
                                player.getUniqueId()
                        );

                        pendingTeleports.remove(
                                player.getUniqueId()
                        );

                        player.teleportAsync(
                                target
                        ).thenAccept(success -> {

                            if (success) {

                                sendMessage(
                                        player,
                                        "messages.teleported"
                                );

                                playSoundFromConfig(
                                        player,
                                        "teleport.teleport-sound"
                                );

                            } else {

                                sendMessage(
                                        player,
                                        "messages.teleport-failed"
                                );
                            }
                        });

                        cancel();
                    }
                };

        pendingTeleports.put(
                player.getUniqueId(),
                task
        );

        task.runTaskTimer(
                plugin,
                0L,
                20L
        );
    }

    // =========================================================
    // PLAYER MOVE
    // =========================================================

    @EventHandler
    public void onPlayerMove(
            PlayerMoveEvent event
    ) {

        Player player =
                event.getPlayer();

        if (!isTeleporting(player)) {
            return;
        }

        Location from =
                event.getFrom();

        Location to =
                event.getTo();

        if (to == null) {
            return;
        }

        boolean cancelOnMove =
                plugin.getConfig().getBoolean(
                        "teleport.cancel-on-move",
                        true
                );

        boolean cancelOnRotate =
                plugin.getConfig().getBoolean(
                        "teleport.cancel-on-rotate",
                        false
                );

        // =====================================================
        // CHECK POSITION
        // =====================================================

        boolean positionChanged =
                from.getX() != to.getX()
                        || from.getY() != to.getY()
                        || from.getZ() != to.getZ();

        // =====================================================
        // CHECK ROTATION
        // =====================================================

        boolean rotationChanged =
                from.getYaw() != to.getYaw()
                        || from.getPitch() != to.getPitch();

        // =====================================================
        // CANCEL ON MOVE
        // =====================================================

        if (cancelOnMove && positionChanged) {

            cancelTeleport(player);

            sendMessage(
                    player,
                    "messages.teleport-cancelled"
            );

            playSoundFromConfig(
                    player,
                    "teleport.cancel-sound"
            );

            return;
        }

        // =====================================================
        // CANCEL ON ROTATE
        // =====================================================

        if (cancelOnRotate && rotationChanged) {

            cancelTeleport(player);

            sendMessage(
                    player,
                    "messages.teleport-cancelled"
            );

            playSoundFromConfig(
                    player,
                    "teleport.cancel-sound"
            );
        }
    }

    // =========================================================
    // PLAYER QUIT
    // =========================================================

    @EventHandler
    public void onPlayerQuit(
            PlayerQuitEvent event
    ) {

        Player player =
                event.getPlayer();

        cancelTeleport(player);

        homes.remove(
                player.getUniqueId()
        );
    }

    // =========================================================
    // IS TELEPORTING
    // =========================================================

    public boolean isTeleporting(
            Player player
    ) {

        return pendingTeleports.containsKey(
                player.getUniqueId()
        );
    }

    // =========================================================
    // CANCEL TELEPORT
    // =========================================================

    public void cancelTeleport(
            Player player
    ) {

        UUID uuid =
                player.getUniqueId();

        BukkitRunnable task =
                pendingTeleports.remove(uuid);

        if (task != null) {
            task.cancel();
        }

        teleportStartLocations.remove(
                uuid
        );
    }

    // =========================================================
    // ACTION BAR
    // =========================================================

    private void sendActionBar(
            Player player,
            String message
    ) {

        if (message == null) {
            return;
        }

        player.sendActionBar(
                Component.text(
                        plugin.color(message)
                )
        );
    }

    // =========================================================
    // PLAY SOUND FROM CONFIG
    // =========================================================

    private void playSoundFromConfig(
            Player player,
            String path
    ) {

        String soundName =
                plugin.getConfig().getString(
                        path
                );

        if (soundName == null ||
                soundName.isBlank()) {
            return;
        }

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

        } catch (IllegalArgumentException e) {

            plugin.getLogger().warning(
                    "Invalid sound in config: "
                            + soundName
            );
        }
    }

    // =========================================================
    // SEND MESSAGE
    // =========================================================

    private void sendMessage(
            Player player,
            String path
    ) {

        String message =
                plugin.getConfig().getString(
                        path,
                        path
                );

        player.sendMessage(
                plugin.color(message)
        );
    }

    // =========================================================
    // HOME RECORD
    // =========================================================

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
