package com.elyther.ehome;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TeleportManager {

    private final EHome plugin;

    private final Map<UUID, BukkitRunnable> pendingTeleports = new HashMap<>();
    private final Map<UUID, Location> startLocations = new HashMap<>();

    public TeleportManager(EHome plugin) {
        this.plugin = plugin;
    }

    public boolean isTeleporting(Player player) {
        return pendingTeleports.containsKey(player.getUniqueId());
    }

    public void startTeleport(Player player, HomeManager.Home home) {

        cancelTeleport(player, false);

        World world = plugin.getServer().getWorld(home.world());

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

        Location start = player.getLocation().clone();

        startLocations.put(player.getUniqueId(), start);

        int seconds = plugin.getConfig().getInt(
                "teleport.countdown",
                3
        );

        if (seconds < 1) {
            seconds = 1;
        }

        final int finalSeconds = seconds;

        BukkitRunnable task = new BukkitRunnable() {

            int remaining = finalSeconds;

            @Override
            public void run() {

                if (!player.isOnline()) {
                    cancelTeleport(player, false);
                    return;
                }

                if (hasMoved(player, start)) {
                    cancelTeleport(player, true);
                    return;
                }

                if (remaining <= 0) {

                    pendingTeleports.remove(player.getUniqueId());
                    startLocations.remove(player.getUniqueId());

                    player.teleportAsync(target).thenAccept(success -> {

                        if (success) {
                            sendActionBar(
                                    player,
                                    plugin.getConfig().getString(
                                            "messages.teleported",
                                            "&aTeleported!"
                                    )
                            );

                            playSound(
                                    player,
                                    plugin.getConfig().getString(
                                            "teleport.teleport-sound",
                                            "ENTITY_ENDERMAN_TELEPORT"
                                    )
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

                String message = plugin.getConfig().getString(
                        "teleport.countdown-message",
                        "&bTeleporting in &f%seconds%&b..."
                );

                message = message.replace(
                        "%seconds%",
                        String.valueOf(remaining)
                );

                sendActionBar(player, message);

                playSound(
                        player,
                        plugin.getConfig().getString(
                                "teleport.countdown-sound",
                                "BLOCK_NOTE_BLOCK_PLING"
                        )
                );

                remaining--;
            }

        };

        pendingTeleports.put(player.getUniqueId(), task);

        task.runTaskTimer(
                plugin,
                0L,
                20L
        );
    }

    private boolean hasMoved(Player player, Location start) {

        Location current = player.getLocation();

        if (!current.getWorld().equals(start.getWorld())) {
            return true;
        }

        double distanceSquared =
                current.distanceSquared(start);

        boolean positionChanged =
                distanceSquared > 0.01;

        boolean rotationChanged =
                Math.abs(current.getYaw() - start.getYaw()) > 0.1f
                        || Math.abs(current.getPitch() - start.getPitch()) > 0.1f;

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

        if (cancelOnMove && positionChanged) {
            return true;
        }

        if (cancelOnRotate && rotationChanged) {
            return true;
        }

        return false;
    }

    public void cancelTeleport(
            Player player,
            boolean sendMessage
    ) {

        UUID uuid = player.getUniqueId();

        BukkitRunnable task =
                pendingTeleports.remove(uuid);

        if (task != null) {
            task.cancel();
        }

        startLocations.remove(uuid);

        if (sendMessage) {

            String message = plugin.getConfig().getString(
                    "messages.teleport-cancelled",
                    "&cTeleport cancelled because you moved!"
            );

            sendActionBar(player, message);

            playSound(
                    player,
                    plugin.getConfig().getString(
                            "teleport.cancel-sound",
                            "ENTITY_VILLAGER_NO"
                    )
            );
        }
    }

    private void sendActionBar(
            Player player,
            String message
    ) {

        String colored = plugin.color(message);

        Component component =
                LegacyComponentSerializer
                        .legacySection()
                        .deserialize(colored);

        player.sendActionBar(component);
    }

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

    private void playSound(
            Player player,
            String soundName
    ) {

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
        }
    }
}
